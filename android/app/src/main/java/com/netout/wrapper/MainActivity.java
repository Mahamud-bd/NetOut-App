package com.netout.wrapper;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.graphics.Bitmap;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.text.InputType;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.webkit.CookieManager;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Fullscreen bilingual (Bangla / English) NetOut Movie App.
 * Automatically delivers live website updates, syncs remote mirror updates,
 * checks GitHub Releases for newer APK versions, and provides app shortcuts,
 * deep links, adaptive icons, draggable floating menu, fullscreen video,
 * popup/redirect guard, and strict SSL handling.
 */
public class MainActivity extends Activity {
    private static final int CURRENT_VERSION_CODE = 5;
    private static final String CURRENT_VERSION_NAME = "1.2.1";
    private static final String REMOTE_CONFIG_URL = "https://mahamud-bd.github.io/NetOut-App/config.json";
    private static final String LATEST_RELEASE_API = "https://api.github.com/repos/Mahamud-bd/NetOut-App/releases/latest";
    private static final long AUTO_SYNC_INTERVAL_MS = 10L * 60L * 1000L;
    private static final long CONFIG_SYNC_INTERVAL_MS = 60L * 60L * 1000L;
    private static final long UPDATE_CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L;
    private static final String DESKTOP_UA =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36";

    private PrefsManager prefs;
    private String mobileUserAgent;

    private LinearLayout toolbar;
    private View toolbarDivider;
    private ImageButton btnShowToolbar;
    private TextView tvHost;
    private ProgressBar progressBar;
    private WebView webView;
    private LinearLayout errorOverlay;
    private TextView tvErrorTitle;
    private TextView tvErrorDesc;
    private Button btnRetry;
    private Button btnErrorMirror;
    private FrameLayout fullscreenContainer;
    private View splashOverlay;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean splashDismissed = false;
    private boolean pageHadError = false;
    private long lastBackPressMs = 0L;
    private long lastPausedMs = 0L;
    private View customVideoView;
    private WebChromeClient.CustomViewCallback customViewCallback;
    private OnBackInvokedCallback backInvokedCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = new PrefsManager(this);

        toolbar = findViewById(R.id.toolbar);
        toolbarDivider = findViewById(R.id.toolbar_divider);
        btnShowToolbar = findViewById(R.id.btn_show_toolbar);
        tvHost = findViewById(R.id.tv_host);
        progressBar = findViewById(R.id.progress_bar);
        webView = findViewById(R.id.webview);
        errorOverlay = findViewById(R.id.error_overlay);
        tvErrorTitle = findViewById(R.id.tv_error_title);
        tvErrorDesc = findViewById(R.id.tv_error_desc);
        btnRetry = findViewById(R.id.btn_retry);
        btnErrorMirror = findViewById(R.id.btn_error_mirror);
        fullscreenContainer = findViewById(R.id.fullscreen_container);
        splashOverlay = findViewById(R.id.splash_overlay);

        ImageButton btnBack = findViewById(R.id.btn_back);
        ImageButton btnHome = findViewById(R.id.btn_home);
        LinearLayout urlPill = findViewById(R.id.url_pill);
        ImageButton btnRefresh = findViewById(R.id.btn_refresh);
        ImageButton btnMenu = findViewById(R.id.btn_menu);

        btnBack.setOnClickListener(v -> handleBackNavigation());
        btnHome.setOnClickListener(v -> loadUrl(prefs.getActiveUrl()));
        urlPill.setOnClickListener(v -> showMirrorDialog());
        btnRefresh.setOnClickListener(v -> reloadCurrent());
        btnMenu.setOnClickListener(v -> showSettingsMenu());
        setupDraggableMenuButton();
        btnRetry.setOnClickListener(v -> reloadCurrent());
        btnErrorMirror.setOnClickListener(v -> showMirrorDialog());

        setupWebView();
        // Clear stale HTTP cache once after an APK upgrade (preserves My List & cookies)
        if (prefs.getLastVersionCode() < CURRENT_VERSION_CODE) {
            webView.clearCache(true);
            prefs.setLastVersionCode(CURRENT_VERSION_CODE);
        }

        applyToolbarVisibility();
        applyLocalizedTexts();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            backInvokedCallback = this::handleBackNavigation;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                    backInvokedCallback
            );
        }

        String launchUrl = resolveLaunchUrl(getIntent());
        if (savedInstanceState != null && launchUrl == null) {
            webView.restoreState(savedInstanceState);
            hideSplash(true);
        } else {
            loadUrl(launchUrl != null ? launchUrl : prefs.getActiveUrl());
            mainHandler.postDelayed(() -> hideSplash(false), 2600L);
        }

        // Background auto-sync for remote mirror list & app release updates
        syncRemoteConfig(false);
        checkAppUpdate(false);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String launchUrl = resolveLaunchUrl(intent);
        if (launchUrl != null) {
            loadUrl(launchUrl);
        }
    }

    private String resolveLaunchUrl(Intent intent) {
        if (intent == null) return null;
        String shortcutPath = intent.getStringExtra("shortcut_path");
        if (shortcutPath != null && shortcutPath.startsWith("/")) {
            return prefs.getActiveUrl() + shortcutPath;
        }
        Uri data = intent.getData();
        if (data != null && "https".equalsIgnoreCase(data.getScheme()) && data.getHost() != null) {
            if (isTrustedHost(data.getHost())) {
                return data.toString();
            }
        }
        return null;
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupDraggableMenuButton() {
        btnShowToolbar.post(() -> {
            if (prefs.hasFabPosition()) {
                View parent = (View) btnShowToolbar.getParent();
                float maxX = Math.max(0f, parent.getWidth() - btnShowToolbar.getWidth());
                float maxY = Math.max(0f, parent.getHeight() - btnShowToolbar.getHeight());
                btnShowToolbar.setX(Math.max(0f, Math.min(maxX, prefs.getFabX())));
                btnShowToolbar.setY(Math.max(0f, Math.min(maxY, prefs.getFabY())));
            }
        });

        final float[] dX = new float[1];
        final float[] dY = new float[1];
        final float[] downX = new float[1];
        final float[] downY = new float[1];
        final boolean[] moved = new boolean[1];
        final float touchSlop = 10f * getResources().getDisplayMetrics().density;

        btnShowToolbar.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    dX[0] = v.getX() - event.getRawX();
                    dY[0] = v.getY() - event.getRawY();
                    downX[0] = event.getRawX();
                    downY[0] = event.getRawY();
                    moved[0] = false;
                    v.setAlpha(0.95f);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (Math.abs(event.getRawX() - downX[0]) > touchSlop
                            || Math.abs(event.getRawY() - downY[0]) > touchSlop) {
                        moved[0] = true;
                    }
                    if (moved[0]) {
                        View parent = (View) v.getParent();
                        float maxX = Math.max(0f, parent.getWidth() - v.getWidth());
                        float maxY = Math.max(0f, parent.getHeight() - v.getHeight());
                        float newX = Math.max(0f, Math.min(maxX, event.getRawX() + dX[0]));
                        float newY = Math.max(0f, Math.min(maxY, event.getRawY() + dY[0]));
                        v.setX(newX);
                        v.setY(newY);
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    v.setAlpha(0.5f);
                    if (moved[0]) {
                        prefs.setFabPosition(v.getX(), v.getY());
                    } else {
                        v.performClick();
                        showSettingsMenu();
                    }
                    return true;
                default:
                    v.setAlpha(0.5f);
                    return false;
            }
        });
    }

    private void hideSplash(boolean immediate) {
        if (splashDismissed || splashOverlay == null) return;
        splashDismissed = true;
        if (immediate) {
            splashOverlay.setVisibility(View.GONE);
            return;
        }
        splashOverlay.animate()
                .alpha(0f)
                .setDuration(280L)
                .withEndAction(() -> splashOverlay.setVisibility(View.GONE))
                .start();
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupWebView() {
        webView.setVerticalScrollBarEnabled(false);
        webView.setHorizontalScrollBarEnabled(false);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);

        WebSettings settings = webView.getSettings();
        mobileUserAgent = buildStandardMobileUa(settings.getUserAgentString());

        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setSupportZoom(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setSupportMultipleWindows(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        // Security hardening
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);

        applyUserAgent();

        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (uri == null) return true;
                String scheme = uri.getScheme();
                if (!"https".equalsIgnoreCase(scheme)) {
                    if ("http".equalsIgnoreCase(scheme)) {
                        toast(t("শুধুমাত্র HTTPS লিংক সমর্থিত", "Only HTTPS links are allowed inside the app"));
                    }
                    return true;
                }

                if (request.isForMainFrame() && prefs.isPopupGuardEnabled()) {
                    String targetHost = uri.getHost();
                    if (targetHost != null && !isTrustedHost(targetHost)) {
                        promptExternalNavigation(uri.toString(), targetHost);
                        return true;
                    }
                }
                return false;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                pageHadError = false;
                updateHostLabel(url);
                progressBar.setVisibility(View.VISIBLE);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                progressBar.setVisibility(View.GONE);
                updateHostLabel(url);
                if (!pageHadError) {
                    errorOverlay.setVisibility(View.GONE);
                    webView.setVisibility(View.VISIBLE);
                }
                hideSplash(false);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    pageHadError = true;
                    hideSplash(true);
                    showErrorScreen(error.getDescription() != null
                            ? error.getDescription().toString()
                            : "");
                }
            }

            @Override
            public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
                // Strictly cancel untrusted SSL connections — never bypass certificate errors.
                handler.cancel();
                pageHadError = true;
                hideSplash(true);
                showErrorScreen(t(
                        "নিরাপদ SSL সংযোগ যাচাই করা যায়নি।",
                        "Could not verify a secure SSL connection."
                ));
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (newProgress >= 100) {
                    progressBar.setVisibility(View.GONE);
                } else {
                    progressBar.setVisibility(View.VISIBLE);
                    progressBar.setProgress(newProgress);
                }
            }

            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, Message resultMsg) {
                if (prefs.isPopupGuardEnabled()) {
                    toast(t("অবাঞ্ছিত পপআপ ব্লক করা হয়েছে", "Unwanted popup blocked"));
                    return false;
                }
                WebView.HitTestResult result = view.getHitTestResult();
                String extra = result != null ? result.getExtra() : null;
                if (extra != null && extra.startsWith("https://")) {
                    loadUrl(extra);
                }
                return false;
            }

            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (customVideoView != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                customVideoView = view;
                customViewCallback = callback;
                fullscreenContainer.addView(
                        view,
                        new FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                        )
                );
                fullscreenContainer.setVisibility(View.VISIBLE);
                webView.setVisibility(View.GONE);
                toolbar.setVisibility(View.GONE);
                toolbarDivider.setVisibility(View.GONE);
                btnShowToolbar.setVisibility(View.GONE);
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
                setSystemBarsHidden(true);
            }

            @Override
            public void onHideCustomView() {
                exitFullscreenVideo();
            }
        });

        webView.setDownloadListener((url, userAgent, contentDisposition, mimetype, contentLength) -> {
            if (url == null || !url.startsWith("https://")) return;
            new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle(t("ডাউনলোড নিশ্চিত করুন", "External Download"))
                    .setMessage(t(
                            "এই ফাইলটি ব্রাউজারে খুলতে চান?\n" + url,
                            "Open this download link in your browser?\n" + url
                    ))
                    .setPositiveButton(t("খুলুন", "Open"), (d, w) -> openExternal(url))
                    .setNegativeButton(t("বাতিল", "Cancel"), null)
                    .show();
        });
    }

    private void syncRemoteConfig(boolean manual) {
        long now = System.currentTimeMillis();
        if (!manual && now - prefs.getLastConfigSyncMs() < CONFIG_SYNC_INTERVAL_MS) return;

        new Thread(() -> {
            try {
                String body = httpGet(REMOTE_CONFIG_URL);
                if (body == null) return;
                JSONObject json = new JSONObject(body);
                JSONArray arr = json.optJSONArray("mirrors");
                List<PrefsManager.Mirror> remote = new ArrayList<>();
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject item = arr.optJSONObject(i);
                        if (item == null) continue;
                        String url = PrefsManager.normalizeHttpsUrl(item.optString("url", ""));
                        if (url != null) {
                            String name = item.optString("name", PrefsManager.extractHost(url));
                            remote.add(new PrefsManager.Mirror(name, url, true));
                        }
                    }
                }
                if (!remote.isEmpty()) {
                    boolean changed = prefs.mergeRemoteMirrors(remote);
                    prefs.setLastConfigSyncMs(System.currentTimeMillis());
                    if (manual || changed) {
                        mainHandler.post(() -> toast(t(
                                "সর্বশেষ মিরর তালিকা সিঙ্ক হয়েছে",
                                "Latest mirror list synced"
                        )));
                    }
                }
            } catch (Exception ignored) {
                if (manual) {
                    mainHandler.post(() -> toast(t(
                            "মিরর সিঙ্ক করা যায়নি",
                            "Could not sync mirrors"
                    )));
                }
            }
        }).start();
    }

    private void checkAppUpdate(boolean manual) {
        long now = System.currentTimeMillis();
        if (!manual && now - prefs.getLastUpdateCheckMs() < UPDATE_CHECK_INTERVAL_MS) return;

        new Thread(() -> {
            try {
                String body = httpGet(LATEST_RELEASE_API);
                if (body == null) {
                    if (manual) {
                        mainHandler.post(() -> toast(t(
                                "আপডেট চেক করা যায়নি",
                                "Could not check for updates"
                        )));
                    }
                    return;
                }
                prefs.setLastUpdateCheckMs(System.currentTimeMillis());
                JSONObject json = new JSONObject(body);
                String tag = json.optString("tag_name", "").trim();
                String latestClean = tag.replaceFirst("^[vV]", "");
                if (!isNewerVersion(latestClean, CURRENT_VERSION_NAME)) {
                    if (manual) {
                        mainHandler.post(() -> toast(t(
                                "আপনি সর্বশেষ ভার্সন ব্যবহার করছেন (v" + CURRENT_VERSION_NAME + ")",
                                "You are on the latest version (v" + CURRENT_VERSION_NAME + ")"
                        )));
                    }
                    return;
                }

                String downloadUrl = json.optString(
                        "html_url",
                        "https://github.com/Mahamud-bd/NetOut-App/releases/latest"
                );
                JSONArray assets = json.optJSONArray("assets");
                if (assets != null) {
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject asset = assets.optJSONObject(i);
                        if (asset == null) continue;
                        String name = asset.optString("name", "");
                        String browserUrl = asset.optString("browser_download_url", "");
                        if (name.endsWith(".apk") && browserUrl.startsWith("https://")) {
                            downloadUrl = browserUrl;
                            break;
                        }
                    }
                }
                final String finalUrl = downloadUrl;
                final String finalNotes = json.optString("body", "").trim();
                mainHandler.post(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    String msg = t(
                            "নতুন ভার্সন পাওয়া গেছে: " + tag + "\n(আপনার বর্তমান: v" + CURRENT_VERSION_NAME + ")",
                            "A new version is available: " + tag + "\n(Current: v" + CURRENT_VERSION_NAME + ")"
                    );
                    if (!finalNotes.isEmpty() && finalNotes.length() <= 240) {
                        msg += "\n\n" + finalNotes;
                    }
                    new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                            .setTitle(t("অ্যাপ আপডেট", "App Update Available"))
                            .setMessage(msg)
                            .setPositiveButton(t("এখনই আপডেট করুন", "Update Now"), (d, w) -> openExternal(finalUrl))
                            .setNegativeButton(t("পরে", "Later"), null)
                            .show();
                });
            } catch (Exception ignored) {
                if (manual) {
                    mainHandler.post(() -> toast(t(
                            "আপডেট চেক করা যায়নি",
                            "Could not check for updates"
                    )));
                }
            }
        }).start();
    }

    private String httpGet(String urlStr) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(6000);
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("User-Agent", "NetOut-App/" + CURRENT_VERSION_NAME);
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) return null;
            BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
            }
            br.close();
            return sb.toString();
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static boolean isNewerVersion(String remote, String local) {
        if (remote == null || remote.isEmpty()) return false;
        String[] rParts = remote.split("\\.");
        String[] lParts = local.split("\\.");
        int max = Math.max(rParts.length, lParts.length);
        for (int i = 0; i < max; i++) {
            int r = i < rParts.length ? parseIntSafe(rParts[i]) : 0;
            int l = i < lParts.length ? parseIntSafe(lParts[i]) : 0;
            if (r > l) return true;
            if (r < l) return false;
        }
        return false;
    }

    private static int parseIntSafe(String s) {
        try {
            return Integer.parseInt(s.replaceAll("[^0-9]", ""));
        } catch (Exception e) {
            return 0;
        }
    }

    private boolean isTrustedHost(String candidateHost) {
        String lower = candidateHost.toLowerCase();
        List<PrefsManager.Mirror> mirrors = prefs.getMirrors();
        for (PrefsManager.Mirror m : mirrors) {
            String host = PrefsManager.extractHost(m.url).toLowerCase();
            if (lower.equals(host) || lower.endsWith("." + host)) {
                return true;
            }
        }
        return false;
    }

    private void promptExternalNavigation(String url, String host) {
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(t("বাইরের লিংক সতর্কতা", "External Link Guard"))
                .setMessage(t(
                        "পপআপ গার্ড একটি বাইরের ডোমেইন আটকেছে:\n" + host + "\n\nআপনি কি ব্রাউজারে খুলতে চান?",
                        "Popup Guard paused navigation to an external site:\n" + host + "\n\nOpen it in your browser?"
                ))
                .setPositiveButton(t("ব্রাউজারে খুলুন", "Open Browser"), (d, w) -> openExternal(url))
                .setNegativeButton(t("থাকুন", "Stay Here"), null)
                .show();
    }

    private void exitFullscreenVideo() {
        if (customVideoView == null) return;
        fullscreenContainer.removeView(customVideoView);
        fullscreenContainer.setVisibility(View.GONE);
        customVideoView = null;
        if (customViewCallback != null) {
            customViewCallback.onCustomViewHidden();
            customViewCallback = null;
        }
        webView.setVisibility(pageHadError ? View.GONE : View.VISIBLE);
        applyToolbarVisibility();
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        setSystemBarsHidden(false);
    }

    private void setSystemBarsHidden(boolean hide) {
        Window window = getWindow();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                if (hide) {
                    controller.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                    controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                } else {
                    controller.show(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                }
            }
        } else {
            View decor = window.getDecorView();
            if (hide) {
                decor.setSystemUiVisibility(
                        View.SYSTEM_UI_FLAG_FULLSCREEN
                                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                );
            } else {
                decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
            }
        }
    }

    private void applyToolbarVisibility() {
        boolean visible = prefs.isToolbarVisible();
        toolbar.setVisibility(visible ? View.VISIBLE : View.GONE);
        toolbarDivider.setVisibility(visible ? View.VISIBLE : View.GONE);
        btnShowToolbar.setVisibility(visible ? View.GONE : View.VISIBLE);
        btnShowToolbar.setAlpha(0.5f);
    }

    private void applyUserAgent() {
        WebSettings settings = webView.getSettings();
        settings.setUserAgentString(prefs.isDesktopMode() ? DESKTOP_UA : mobileUserAgent);
    }

    /**
     * Removes WebView-only tokens ("; wv" and "Version/X.X") from the device's real
     * User-Agent string so sites do not show "embedded browser / open in Chrome" banners.
     */
    static String buildStandardMobileUa(String rawUa) {
        if (rawUa == null || rawUa.isEmpty()) return rawUa;
        return rawUa
                .replaceAll(";\\s*wv\\b", "")
                .replaceAll("\\s*Version/\\d+(?:\\.\\d+)*", "")
                .replaceAll("\\s{2,}", " ")
                .trim();
    }

    private void applyLocalizedTexts() {
        updateHostLabel(webView.getUrl() != null ? webView.getUrl() : prefs.getActiveUrl());
        tvErrorTitle.setText(t("পেজটি লোড হয়নি", "Unable to load page"));
        tvErrorDesc.setText(t(
                "ইন্টারনেট সংযোগ পরীক্ষা করুন অথবা অন্য একটি মিরর নির্বাচন করুন।",
                "Check your internet connection or try switching to another mirror."
        ));
        btnRetry.setText(t("আবার চেষ্টা করুন", "Retry"));
        btnErrorMirror.setText(t("মিরর পরিবর্তন", "Switch Mirror"));
    }

    private void updateHostLabel(String url) {
        tvHost.setText(PrefsManager.extractHost(url != null ? url : prefs.getActiveUrl()));
    }

    private void loadUrl(String url) {
        pageHadError = false;
        errorOverlay.setVisibility(View.GONE);
        webView.setVisibility(View.VISIBLE);
        updateHostLabel(url);
        Map<String, String> headers = new HashMap<>();
        headers.put("Cache-Control", "no-cache");
        webView.loadUrl(url, headers);
    }

    private void reloadCurrent() {
        pageHadError = false;
        errorOverlay.setVisibility(View.GONE);
        webView.setVisibility(View.VISIBLE);
        String current = webView.getUrl();
        if (current == null || current.isEmpty() || "about:blank".equals(current)) {
            loadUrl(prefs.getActiveUrl());
        } else {
            webView.clearCache(false);
            webView.reload();
        }
    }

    private void showErrorScreen(String detail) {
        webView.setVisibility(View.GONE);
        progressBar.setVisibility(View.GONE);
        errorOverlay.setVisibility(View.VISIBLE);
        if (detail != null && !detail.isEmpty()) {
            tvErrorDesc.setText(t(
                    "সংযোগ সমস্যা: " + detail + "\nঅন্য মিরর চেষ্টা করতে পারেন।",
                    "Connection issue: " + detail + "\nYou can try another mirror."
            ));
        }
    }

    private void showSettingsMenu() {
        String[] items = new String[]{
                t("হোম / লাইভ রিফ্রেশ", "Home / Live Reload"),
                t("রিফ্রেশ (সর্বশেষ আপডেট)", "Refresh (Latest Updates)"),
                (prefs.isAutoSyncEnabled() ? "✓ " : "○ ") + t("অটো-সিঙ্ক ওয়েবসাইট আপডেট", "Auto-Sync Website Updates"),
                t("অ্যাপ ও মিরর আপডেট চেক করুন (v" + CURRENT_VERSION_NAME + ")", "Check App & Mirror Updates (v" + CURRENT_VERSION_NAME + ")"),
                t("মিরর ও কাস্টম URL", "Mirrors & Custom URL"),
                t("দ্রুত সেকশন (Movies / Search / My List)", "Quick Sections (Movies / Search / My List)"),
                t("ভাষা: বাংলা → English", "Language: English → বাংলা"),
                (prefs.isPopupGuardEnabled() ? "✓ " : "○ ") + t("পপআপ ও রিডাইরেক্ট গার্ড", "Popup & Redirect Guard"),
                (prefs.isDesktopMode() ? "✓ " : "○ ") + t("ডেস্কটপ মোড", "Desktop Mode"),
                prefs.isToolbarVisible()
                        ? t("ব্রাউজার বার লুকান (অ্যাপ মোড)", "Hide Browser Bar (App Mode)")
                        : t("ব্রাউজার বার দেখান (ঐচ্ছিক)", "Show Browser Bar (Optional)"),
                t("এক্সটার্নাল ব্রাউজারে খুলুন", "Open in External Browser"),
                t("লিংক শেয়ার করুন", "Share Current Link"),
                t("ক্যাশ ও কুকিজ পরিষ্কার করুন", "Clear Cache & Cookies"),
                t("মিরর মুছে ফেলুন", "Remove Saved Mirror")
        };

        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("NetOut  •  " + PrefsManager.extractHost(prefs.getActiveUrl()))
                .setItems(items, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            loadUrl(prefs.getActiveUrl());
                            break;
                        case 1:
                            reloadCurrent();
                            break;
                        case 2:
                            boolean nextSync = !prefs.isAutoSyncEnabled();
                            prefs.setAutoSyncEnabled(nextSync);
                            toast(nextSync
                                    ? t("অটো-সিঙ্ক চালু হয়েছে", "Auto-sync enabled")
                                    : t("অটো-সিঙ্ক বন্ধ হয়েছে", "Auto-sync disabled"));
                            break;
                        case 3:
                            syncRemoteConfig(true);
                            checkAppUpdate(true);
                            break;
                        case 4:
                            showMirrorDialog();
                            break;
                        case 5:
                            showQuickSectionsDialog();
                            break;
                        case 6:
                            prefs.setLang(prefs.isBangla() ? "en" : "bn");
                            applyLocalizedTexts();
                            toast(t("ভাষা পরিবর্তন হয়েছে: বাংলা", "Language switched to English"));
                            break;
                        case 7:
                            boolean nextGuard = !prefs.isPopupGuardEnabled();
                            prefs.setPopupGuardEnabled(nextGuard);
                            toast(nextGuard
                                    ? t("পপআপ গার্ড চালু হয়েছে", "Popup Guard enabled")
                                    : t("পপআপ গার্ড বন্ধ হয়েছে", "Popup Guard disabled"));
                            break;
                        case 8:
                            prefs.setDesktopMode(!prefs.isDesktopMode());
                            applyUserAgent();
                            reloadCurrent();
                            break;
                        case 9:
                            prefs.setToolbarVisible(!prefs.isToolbarVisible());
                            applyToolbarVisibility();
                            break;
                        case 10:
                            openExternal(getCurrentUrlOrActive());
                            break;
                        case 11:
                            shareLink(getCurrentUrlOrActive());
                            break;
                        case 12:
                            webView.clearCache(true);
                            CookieManager.getInstance().removeAllCookies(null);
                            CookieManager.getInstance().flush();
                            toast(t("ক্যাশ পরিষ্কার হয়েছে", "Cache and cookies cleared"));
                            reloadCurrent();
                            break;
                        case 13:
                            showRemoveMirrorDialog();
                            break;
                    }
                })
                .show();
    }

    private void showRemoveMirrorDialog() {
        final List<PrefsManager.Mirror> mirrors = prefs.getMirrors();
        if (mirrors.size() <= 1) {
            toast(t("অন্তত একটি মিরর থাকতে হবে", "At least one mirror must remain"));
            return;
        }
        String[] labels = new String[mirrors.size()];
        for (int i = 0; i < mirrors.size(); i++) {
            labels[i] = mirrors.get(i).name + "\n" + mirrors.get(i).url;
        }
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(t("কোন মিরর মুছবেন?", "Remove which mirror?"))
                .setItems(labels, (d, idx) -> {
                    prefs.removeMirrorAt(idx);
                    loadUrl(prefs.getActiveUrl());
                    toast(t("মিরর মুছে ফেলা হয়েছে", "Mirror removed"));
                })
                .setNegativeButton(t("বাতিল", "Cancel"), null)
                .show();
    }

    private void showQuickSectionsDialog() {
        final String base = prefs.getActiveUrl();
        final String[] labels = new String[]{
                t("হোম ( / )", "Home ( / )"),
                t("মুভিজ ( /movies )", "Movies ( /movies )"),
                t("ব্রাউজ ( /browse )", "Browse ( /browse )"),
                t("খুঁজুন ( /search )", "Search ( /search )"),
                t("মাই লিস্ট ( /my-list )", "My List ( /my-list )")
        };
        final String[] paths = new String[]{"", "/movies", "/browse", "/search", "/my-list"};

        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(t("দ্রুত সেকশন", "Quick Sections"))
                .setItems(labels, (d, i) -> loadUrl(base + paths[i]))
                .show();
    }

    private void showMirrorDialog() {
        final List<PrefsManager.Mirror> mirrors = prefs.getMirrors();
        final String active = prefs.getActiveUrl();
        String[] labels = new String[mirrors.size()];
        for (int i = 0; i < mirrors.size(); i++) {
            PrefsManager.Mirror m = mirrors.get(i);
            boolean isActive = m.url.equalsIgnoreCase(active);
            labels[i] = (isActive ? "● " : "○ ") + m.name + "\n" + m.url;
        }

        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(t("মিরর নির্বাচন করুন", "Select Mirror"))
                .setItems(labels, (d, which) -> {
                    PrefsManager.Mirror chosen = mirrors.get(which);
                    prefs.setActiveUrl(chosen.url);
                    loadUrl(chosen.url);
                    toast(t("মিরর: ", "Mirror: ") + chosen.name);
                })
                .setPositiveButton(t("+ নতুন URL", "+ Add URL"), (d, w) -> showAddUrlDialog())
                .setNeutralButton(t("রিসেট", "Reset"), (d, w) -> {
                    prefs.resetDefaults();
                    applyToolbarVisibility();
                    applyUserAgent();
                    loadUrl(prefs.getActiveUrl());
                    toast(t("ডিফল্ট মিরর ফিরিয়ে আনা হয়েছে", "Default mirrors restored"));
                })
                .setNegativeButton(t("বন্ধ করুন", "Close"), null)
                .show();
    }

    private void showAddUrlDialog() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (18 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);

        EditText nameInput = new EditText(this);
        nameInput.setHint(t("নাম (ঐচ্ছিক)", "Label (optional)"));
        nameInput.setInputType(InputType.TYPE_CLASS_TEXT);

        EditText urlInput = new EditText(this);
        urlInput.setHint("https://netout-app.pages.dev");
        urlInput.setInputType(InputType.TYPE_TEXT_VARIATION_URI);

        container.addView(nameInput);
        container.addView(urlInput);

        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(t("কাস্টম HTTPS URL যোগ করুন", "Add Custom HTTPS URL"))
                .setView(container)
                .setPositiveButton(t("সংরক্ষণ করুন", "Save"), (d, w) -> {
                    String normalized = PrefsManager.normalizeHttpsUrl(urlInput.getText().toString());
                    if (normalized == null) {
                        toast(t("সঠিক https:// URL দিন", "Please enter a valid https:// URL"));
                        return;
                    }
                    prefs.addCustomMirror(nameInput.getText().toString(), normalized);
                    loadUrl(normalized);
                    toast(t("সংরক্ষিত হয়েছে", "Saved & loaded"));
                })
                .setNegativeButton(t("বাতিল", "Cancel"), null)
                .show();
    }

    private String getCurrentUrlOrActive() {
        String url = webView.getUrl();
        if (url != null && url.startsWith("https://")) return url;
        return prefs.getActiveUrl();
    }

    private void openExternal(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            toast(t("ব্রাউজার খোলা যায়নি", "Could not open browser"));
        }
    }

    private void shareLink(String url) {
        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType("text/plain");
        share.putExtra(Intent.EXTRA_TEXT, url);
        startActivity(Intent.createChooser(share, t("শেয়ার করুন", "Share Link")));
    }

    private void handleBackNavigation() {
        if (customVideoView != null) {
            exitFullscreenVideo();
            return;
        }
        if (webView.canGoBack()) {
            webView.goBack();
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastBackPressMs < 2000L) {
            finish();
        } else {
            lastBackPressMs = now;
            toast(t("অ্যাপ বন্ধ করতে আবার Back চাপুন", "Press Back again to exit"));
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        handleBackNavigation();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        webView.saveState(outState);
    }

    @Override
    protected void onPause() {
        lastPausedMs = System.currentTimeMillis();
        super.onPause();
        webView.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        webView.onResume();
        // Automatically pull fresh website updates when returning after 10+ minutes away
        if (prefs.isAutoSyncEnabled()
                && customVideoView == null
                && lastPausedMs > 0L
                && (System.currentTimeMillis() - lastPausedMs) >= AUTO_SYNC_INTERVAL_MS) {
            reloadCurrent();
            syncRemoteConfig(false);
            checkAppUpdate(false);
        }
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && backInvokedCallback != null) {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(backInvokedCallback);
        }
        webView.destroy();
        super.onDestroy();
    }

    private String t(String bn, String en) {
        return prefs.isBangla() ? bn : en;
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
