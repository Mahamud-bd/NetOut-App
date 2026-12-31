# NetOut Movie App (PWA + Android APK)

`netout-app.pages.dev` ব্যবহার করে তৈরি একটি দ্বিভাষিক (**বাংলা ও English**) মুভি অ্যাপ লঞ্চার — এতে ইনস্টলযোগ্য **ওয়েব অ্যাপ (PWA)** এবং নেটিভ **Android WebView APK** দুটিই রয়েছে।

- **লাইভ ওয়েব অ্যাপ (PWA):** https://mahamud-bd.github.io/NetOut-App/
- **Android APK ডাউনলোড (v1.2.1):** https://github.com/Mahamud-bd/NetOut-App/releases/latest
- **রিপোজিটরি:** https://github.com/Mahamud-bd/NetOut-App

## প্রজেক্ট কাঠামো

```text
NetOut-App/
├── web/                              # ইনস্টলযোগ্য PWA ওয়েব অ্যাপ (HTML/CSS/JS)
│   ├── index.html
│   ├── styles.css
│   ├── app.js
│   ├── manifest.json
│   ├── sw.js
│   └── icons/
├── android/                          # নেটিভ Android WebView অ্যাপ (Java, API 24+)
│   ├── app/src/main/
│   │   ├── AndroidManifest.xml
│   │   ├── java/com/netout/wrapper/
│   │   │   ├── MainActivity.java
│   │   │   └── PrefsManager.java
│   │   └── res/
│   ├── build.gradle
│   ├── settings.gradle
│   └── build_apk_local.sh            # অফলাইন Android SDK বিল্ড স্ক্রিপ্ট
└── .github/workflows/build-apk.yml   # GitHub Actions দিয়ে অটো APK বিল্ড
```

## প্রধান ফিচারসমূহ

### ওয়েব অ্যাপ / PWA (`web/`)
- **বাংলা ও English টগল** — এক ক্লিকে পুরো UI ভাষা পরিবর্তন (localStorage-এ সংরক্ষিত)।
- **মিরর ও কাস্টম URL ম্যানেজার** — `netout-app.pages.dev` (ডিফল্ট), `netout.pages.dev`, `netout.vercel.app` এবং নিজের যেকোনো কাস্টম URL যোগ/মুছে ফেলার সুবিধা।
- **দ্রুত নেভিগেশন শর্টকাট** — Home (`/`), Movies (`/movies`), Browse (`/browse`), Search (`/search`), My List (`/my-list`)।
- **এমবেডেড ভিউয়ার ও ফুলস্ক্রিন** — ফ্রেম পপআপ গার্ডসহ ইন-অ্যাপ ভিউ; কোনো সাইট iframe ব্লক করলে সরাসরি **"নতুন ট্যাব / Open Directly"** অপশন।
- **PWA ইনস্টলেশন ও অফলাইন শেল** — মোবাইল/পিসিতে অ্যাপ হিসেবে ইনস্টল করা যাবে (`manifest.json` ও `sw.js`)।

### Android APK (`android/`)
- **হার্ডওয়্যার Back বাটন ও নেভিগেশন** — ফুলস্ক্রিন ভিডিও থেকে বের হওয়া, হিস্ট্রি ব্যাকে যাওয়া এবং ডাবল-ব্যাক এক্সিট।
- **অটো ল্যান্ডস্কেপ ফুলস্ক্রিন ভিডিও** — `WebChromeClient.onShowCustomView` দিয়ে ইমার্সিভ ফুলস্ক্রিন।
- **পপআপ ও রিডাইরেক্ট গার্ড** — অবাঞ্ছিত পপআপ ব্লক এবং বাইরের ডোমেইনে যাওয়ার আগে সতর্কতা ডায়ালগ।
- **SSL ও HTTPS নিরাপত্তা** — `usesCleartextTraffic="false"` এবং SSL এরর কঠোরভাবে বাতিল (`handler.cancel()`)।
- **কলাপসিবল টুলবার, ডেস্কটপ মোড, শেয়ার লিংক ও ক্যাশ ক্লিয়ার**।
- **অফলাইন এরর রিকভারি** — রিট্রাই ও মিরর পরিবর্তনের বাটন।

## কীভাবে ব্যবহার ও বিল্ড করবেন

### ১. ওয়েব অ্যাপ (PWA) চালানো
```bash
cd web
python3 -m http.server 8080
```
হোস্ট করার জন্য `web/` ফোল্ডারটি **Cloudflare Pages**, **Netlify**, অথবা **GitHub Pages**-এ আপলোড করলেই হবে।

### ২. Android APK বিল্ড করা
**উপায় ক — লোকাল বিল্ড (Android SDK থাকলে):**
```bash
chmod +x android/build_apk_local.sh
./android/build_apk_local.sh
```
তৈরি হওয়া APK পাওয়া যাবে: `android/app/build/outputs/apk/debug/app-debug.apk`

**উপায় খ — GitHub Actions দিয়ে:**
প্রজেক্টটি GitHub রিপোজিটরিতে পুশ করলেই `.github/workflows/build-apk.yml` স্বয়ংক্রিয়ভাবে APK বিল্ড করে **Actions → Artifacts**-এ আপলোড করবে।

## নিরাপত্তা নোট
- `netout.pages.dev` একটি থার্ড-পার্টি ওয়েবসাইট। কিছু সিকিউরিটি স্ক্যানার পপআপ অ্যাড বা থার্ড-পার্টি এমবেডের কারণে এটিকে ফ্ল্যাগ করে।
- অপরিচিত পপআপ, লগইন ফর্ম বা ডাউনলোড লিংকে ব্যক্তিগত তথ্য দেবেন না।
- প্লে-স্টোরে সরাসরি থার্ড-পার্টি স্ট্রিমিং সাইটের WebView র‍্যাপার প্রকাশ করা নীতিমালা-বিরোধী হতে পারে; ব্যক্তিগত ব্যবহারের জন্য সাইডলোড/PWA উপযুক্ত।
