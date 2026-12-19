# Resana (رسانا)

برنامهٔ اندروید انتقال فایل/برنامه/دیتای بازی با Nearby Connections — بدون اینترنت، بدون حساب، privacy-first.
نسخهٔ فعلی: **۱٫۰٫۱۱** (versionCode 15) — شامل اصلاحات P0/P1 و صیقل دور ۱ (F1/F2/F3).

- سورس و مستندات: `app/` و `core/` و اسناد `*-FA.md`
- بیلد نهایی: [`artifacts/Rasana-1.0.11.apk`](artifacts/Rasana-1.0.11.apk)
- راهنمای کاربر: [`USER-GUIDE-FA.md`](USER-GUIDE-FA.md) · وضعیت: [`STATE.md`](STATE.md)

> ⚠️ روی گوشی واقعی تست نشده (Phase 0 باز). R8/minify در این سندباکس خاموش است.

## لینک‌های درایو (نسخهٔ تحویلی)

**۱) سورس آپدیت‌شده (zip) — ۷۹ فایل سورس، بدون `artifacts/` و `release/`:**

- نمایش: `https://drive.google.com/file/d/1J3iJN49totd5VNzjqAAMyoSwU2U03D30/view`
- دانلود مستقیم: `https://drive.google.com/uc?id=1J3iJN49totd5VNzjqAAMyoSwU2U03D30&export=download`
- 📦 806,556 B · SHA-256 `8d5d2a0ab6853d96ca82df0799c3b32f0480451188583a4333d17761cc76cfa0`
- ≡ کامیت `e8ca716` شاخهٔ `audit/1.0.11`

**۲) بیلد نهایی (APK):**

- نمایش: `https://drive.google.com/file/d/1JyEUU7fmtVP2BFZ9aPNuTmkt54xCGa3T/view`
- دانلود مستقیم: `https://drive.google.com/uc?id=1JyEUU7fmtVP2BFZ9aPNuTmkt54xCGa3T&export=download`
- 📱 21,120,907 B · SHA-256 `cbb3ed24fe6efdbd98adc3cdd04d96d07551cc792e6558fa0dc1edb34a0c5fe1` · vc15/1.0.11 · امضا `8fc6a1f4…` · شامل P0/P1 + صیقل F1/F2/F3

## ساخت و تست

```bash
export ANDROID_HOME=$HOME/android-sdk JAVA_HOME=/path/to/jdk21
./gradlew :app:assembleDebug
```

چک‌های هسته: `./gradlew :core:coreChecks` — تست مستقل هسته در `core/src/test/.../CoreTests.kt`.

> ⚠️ **کلید امضای ریلیز و رمز آن در این مخزن نیست** و نباید هرگز اضافه شود (فقط در درایو + بکاپ).
