package com.netout.wrapper;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Manages persisted user settings: active URL, saved mirrors, language,
 * auto-sync, remote config cache timestamps, floating button position,
 * popup/redirect guard, desktop mode, and optional browser bar visibility.
 */
public class PrefsManager {
    private static final String PREF_NAME = "netout_wrapper_prefs";
    private static final String KEY_ACTIVE_URL = "active_url";
    private static final String KEY_MIRRORS = "mirrors_json";
    private static final String KEY_LANG = "lang";
    private static final String KEY_POPUP_GUARD = "popup_guard";
    private static final String KEY_DESKTOP_MODE = "desktop_mode";
    private static final String KEY_SHOW_TOOLBAR = "show_toolbar";
    private static final String KEY_AUTO_SYNC = "auto_sync_updates";
    private static final String KEY_LAST_CONFIG_SYNC = "last_config_sync_ms";
    private static final String KEY_LAST_UPDATE_CHECK = "last_update_check_ms";
    private static final String KEY_LAST_VERSION_CODE = "last_version_code";
    private static final String KEY_FAB_X = "fab_pos_x";
    private static final String KEY_FAB_Y = "fab_pos_y";
    private static final String KEY_DEFAULT_V2_APPLIED = "default_v2_netout_app";
    private static final String KEY_APP_MODE_V3 = "app_mode_v3_no_bar";

    public static final String DEFAULT_URL = "https://netout-app.pages.dev";

    public static final class Mirror {
        public final String name;
        public final String url;
        public final boolean builtin;

        public Mirror(String name, String url, boolean builtin) {
            this.name = name;
            this.url = url;
            this.builtin = builtin;
        }
    }

    private final SharedPreferences prefs;

    public PrefsManager(Context context) {
        this.prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        migrateDefaultIfNeeded();
    }

    private void migrateDefaultIfNeeded() {
        if (!prefs.getBoolean(KEY_DEFAULT_V2_APPLIED, false)) {
            String current = prefs.getString(KEY_ACTIVE_URL, null);
            if (current == null || "https://netout.pages.dev".equalsIgnoreCase(current)) {
                setActiveUrl(DEFAULT_URL);
            }
            if (prefs.contains(KEY_MIRRORS)) {
                List<Mirror> updated = getDefaultMirrors();
                for (Mirror m : getMirrors()) {
                    if (!m.builtin && !containsUrl(updated, m.url)) {
                        updated.add(0, m);
                    }
                }
                saveMirrors(updated);
            }
            prefs.edit().putBoolean(KEY_DEFAULT_V2_APPLIED, true).apply();
        }
        if (!prefs.getBoolean(KEY_APP_MODE_V3, false)) {
            prefs.edit()
                    .putBoolean(KEY_SHOW_TOOLBAR, false)
                    .putBoolean(KEY_APP_MODE_V3, true)
                    .apply();
        }
    }

    private boolean containsUrl(List<Mirror> list, String url) {
        for (Mirror m : list) {
            if (m.url.equalsIgnoreCase(url)) return true;
        }
        return false;
    }

    public String getLang() {
        return prefs.getString(KEY_LANG, "bn");
    }

    public void setLang(String lang) {
        prefs.edit().putString(KEY_LANG, "en".equals(lang) ? "en" : "bn").apply();
    }

    public boolean isBangla() {
        return "bn".equals(getLang());
    }

    public boolean isPopupGuardEnabled() {
        return prefs.getBoolean(KEY_POPUP_GUARD, true);
    }

    public void setPopupGuardEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_POPUP_GUARD, enabled).apply();
    }

    public boolean isAutoSyncEnabled() {
        return prefs.getBoolean(KEY_AUTO_SYNC, true);
    }

    public void setAutoSyncEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTO_SYNC, enabled).apply();
    }

    public long getLastConfigSyncMs() {
        return prefs.getLong(KEY_LAST_CONFIG_SYNC, 0L);
    }

    public void setLastConfigSyncMs(long ms) {
        prefs.edit().putLong(KEY_LAST_CONFIG_SYNC, ms).apply();
    }

    public long getLastUpdateCheckMs() {
        return prefs.getLong(KEY_LAST_UPDATE_CHECK, 0L);
    }

    public void setLastUpdateCheckMs(long ms) {
        prefs.edit().putLong(KEY_LAST_UPDATE_CHECK, ms).apply();
    }

    public int getLastVersionCode() {
        return prefs.getInt(KEY_LAST_VERSION_CODE, 0);
    }

    public void setLastVersionCode(int code) {
        prefs.edit().putInt(KEY_LAST_VERSION_CODE, code).apply();
    }

    public boolean hasFabPosition() {
        return prefs.contains(KEY_FAB_X) && prefs.contains(KEY_FAB_Y);
    }

    public float getFabX() {
        return prefs.getFloat(KEY_FAB_X, 0f);
    }

    public float getFabY() {
        return prefs.getFloat(KEY_FAB_Y, 0f);
    }

    public void setFabPosition(float x, float y) {
        prefs.edit().putFloat(KEY_FAB_X, x).putFloat(KEY_FAB_Y, y).apply();
    }

    public boolean isDesktopMode() {
        return prefs.getBoolean(KEY_DESKTOP_MODE, false);
    }

    public void setDesktopMode(boolean enabled) {
        prefs.edit().putBoolean(KEY_DESKTOP_MODE, enabled).apply();
    }

    public boolean isToolbarVisible() {
        return prefs.getBoolean(KEY_SHOW_TOOLBAR, false);
    }

    public void setToolbarVisible(boolean visible) {
        prefs.edit().putBoolean(KEY_SHOW_TOOLBAR, visible).apply();
    }

    public String getActiveUrl() {
        String saved = prefs.getString(KEY_ACTIVE_URL, DEFAULT_URL);
        String normalized = normalizeHttpsUrl(saved);
        return normalized != null ? normalized : DEFAULT_URL;
    }

    public void setActiveUrl(String url) {
        String normalized = normalizeHttpsUrl(url);
        if (normalized != null) {
            prefs.edit().putString(KEY_ACTIVE_URL, normalized).apply();
        }
    }

    public List<Mirror> getMirrors() {
        String raw = prefs.getString(KEY_MIRRORS, null);
        List<Mirror> list = new ArrayList<>();
        if (raw != null) {
            try {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject obj = arr.getJSONObject(i);
                    String name = obj.optString("name", "");
                    String url = normalizeHttpsUrl(obj.optString("url", ""));
                    boolean builtin = obj.optBoolean("builtin", false);
                    if (url != null) {
                        if (name.isEmpty()) name = extractHost(url);
                        list.add(new Mirror(name, url, builtin));
                    }
                }
            } catch (JSONException ignored) {
                list.clear();
            }
        }
        if (list.isEmpty()) {
            list.addAll(getDefaultMirrors());
            saveMirrors(list);
        }
        return list;
    }

    public void saveMirrors(List<Mirror> mirrors) {
        JSONArray arr = new JSONArray();
        for (Mirror m : mirrors) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("name", m.name);
                obj.put("url", m.url);
                obj.put("builtin", m.builtin);
                arr.put(obj);
            } catch (JSONException ignored) {
            }
        }
        prefs.edit().putString(KEY_MIRRORS, arr.toString()).apply();
    }

    /**
     * Merges updated built-in mirrors from remote config.json while preserving
     * any custom URLs added by the user.
     */
    public boolean mergeRemoteMirrors(List<Mirror> remoteMirrors) {
        if (remoteMirrors == null || remoteMirrors.isEmpty()) return false;
        List<Mirror> existing = getMirrors();
        List<Mirror> merged = new ArrayList<>();
        for (Mirror m : existing) {
            if (!m.builtin && !containsUrl(merged, m.url)) {
                merged.add(m);
            }
        }
        for (Mirror rm : remoteMirrors) {
            String norm = normalizeHttpsUrl(rm.url);
            if (norm != null && !containsUrl(merged, norm)) {
                merged.add(new Mirror(rm.name, norm, true));
            }
        }
        if (merged.isEmpty()) return false;
        boolean changed = merged.size() != existing.size();
        if (!changed) {
            for (int i = 0; i < merged.size(); i++) {
                if (!merged.get(i).url.equalsIgnoreCase(existing.get(i).url)
                        || !merged.get(i).name.equals(existing.get(i).name)) {
                    changed = true;
                    break;
                }
            }
        }
        if (changed) {
            saveMirrors(merged);
        }
        return changed;
    }

    public void addCustomMirror(String name, String normalizedUrl) {
        List<Mirror> list = getMirrors();
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i).url.equalsIgnoreCase(normalizedUrl)) {
                list.remove(i);
            }
        }
        String finalName = (name == null || name.trim().isEmpty())
                ? extractHost(normalizedUrl)
                : name.trim();
        list.add(0, new Mirror(finalName, normalizedUrl, false));
        saveMirrors(list);
        setActiveUrl(normalizedUrl);
    }

    public void removeMirrorAt(int index) {
        List<Mirror> list = getMirrors();
        if (list.size() <= 1 || index < 0 || index >= list.size()) return;
        Mirror removed = list.remove(index);
        saveMirrors(list);
        if (removed.url.equalsIgnoreCase(getActiveUrl())) {
            setActiveUrl(list.get(0).url);
        }
    }

    public void resetDefaults() {
        List<Mirror> defaults = getDefaultMirrors();
        saveMirrors(defaults);
        setActiveUrl(DEFAULT_URL);
        setPopupGuardEnabled(true);
        setAutoSyncEnabled(true);
        setDesktopMode(false);
        setToolbarVisible(false);
        prefs.edit().remove(KEY_FAB_X).remove(KEY_FAB_Y).apply();
    }

    public List<Mirror> getDefaultMirrors() {
        List<Mirror> defaults = new ArrayList<>();
        defaults.add(new Mirror("NetOut Primary", "https://netout-app.pages.dev", true));
        defaults.add(new Mirror("NetOut Pages Mirror", "https://netout.pages.dev", true));
        defaults.add(new Mirror("NetOut Vercel Mirror", "https://netout.vercel.app", true));
        return defaults;
    }

    public static String normalizeHttpsUrl(String raw) {
        if (raw == null) return null;
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) return null;
        if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) {
            trimmed = "https://" + trimmed;
        }
        try {
            Uri uri = Uri.parse(trimmed);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (scheme == null || host == null || host.isEmpty()) return null;
            if (!"https".equalsIgnoreCase(scheme)) return null;
            String path = uri.getPath();
            if (path == null) path = "";
            while (path.endsWith("/") && path.length() > 1) {
                path = path.substring(0, path.length() - 1);
            }
            if ("/".equals(path)) path = "";
            return "https://" + host.toLowerCase() + path;
        } catch (Exception e) {
            return null;
        }
    }

    public static String extractHost(String url) {
        try {
            Uri uri = Uri.parse(url);
            String host = uri.getHost();
            return (host != null && !host.isEmpty()) ? host : url;
        } catch (Exception e) {
            return url;
        }
    }
}
