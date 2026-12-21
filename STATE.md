# STATE — Rasana (رسانا)
Updated: 2026-12-19 (دور ۷: آچارکشی Arena) — **گیتهاب**: سورس ۷۹فایلی + APK روی `main` ریپوی `eric0crowley/Resana` (PR #1)؛ سپس **پروتکل حلقه‌ای ۷ دور** روی شاخهٔ `arena/4a70583d-resana` — **PR #2 ادغام شد → main @ `b0aa27d` (2026-12-20)**: ۸ از ۱۰ یافتهٔ گزارش ارزیابی فنی بسته شد (P0: تسویهٔ «ارسال≠ذخیره» با پروتکل ack + نگهبان تحویل، **مالکیت نشست در TransferHost سطح-فرایند با لغو اعلان بدون رابط**؛ P1: پیمایش صادقانه، دفترچهٔ در-انتظار-ذخیره با بازیابی آفلاین، تفکیک خطاها، هم‌نام‌ها، گروهبندی گزارش تست‌ها؛ **دور ۷ / یافتهٔ ۷ گام ۱: `core/SaveAttempt.kt` + تفکیک `startSend`→`hashBasket` + تست قبولی بدون Activity**) — جزئیات: `09-ARENA-AUDIT-FA.md` — راستی‌آزمایی: **`ALL 175 CORE CHECKS PASSED (20 groups)`** (۱۶۸→۱۷۵) + kotlinc-smoke دور ۷ در برابر `c908595` (۳۸۲۰→۳۸۰۸؛ ۰ خطای جدید به‌جز متن suspend-context = artifact نبودن dependency در smoke)؛ بیلد کامل Android در سندباکس ممکن نشد (مسدود بودن maven/google) → قبل از انتشار، `./gradlew` روی CI/ماشین واقعی.

## Status
رسانا ۱٫۰٫۱۱ (versionCode 15) ساخته، امضا (با کلید ریلیز) و تحویل شده است. انتقال فایل/برنامه/دیتای بازی با Nearby Connections، بدون اینترنت و بدون حساب؛ APKهای دریافتی با اثرانگشت امضای بازبینی می‌شوند. قابلیت‌های کلیدی: سبد چندفایلی، اتصال QR و مستقیم، ادامهٔ انتقال بعد از قطع، پوشهٔ دریافت سفارشی (SAF)، دیتای بازی (data+obb) با نشان نارنجی و نصب خودکار در مقصد، باندل split APK با نصب یکجای PackageInstaller. **هنوز روی گوشی واقعی تست نشده (Phase 0 باز)** — این تنها مانع «نسخهٔ نهایی» است. R8/minify روی این سندباکس خاموش است.

**دور ۱٫۰٫۱۰ (کد اعمال، اعتبارسنجی و بیلد شد):**
- سه اقلام کوچک بسته شد: (۱) بازسازی پوشهٔ خالی در گیرنده با قلم `inode/directory`، (۲) گارد symlink در هر سه پیمایش دیتا با `Safety.isSymlink` (+ سقف عمق ۱۲)، (۳) استیج به تفکیک `fileId` — رفع برخورد دو قلم هم‌نام.
- **باگ حیاتی رفع شد:** `MANAGE_EXTERNAL_STORAGE` در مانیفست ۱٫۰٫۹ نبود ⇒ کلید «دسترسی کامل فایل‌ها» خاکستری و `isExternalStorageManager()` همیشه false — کل زنجیرهٔ دیتای بازی روی ۱٫۰٫۹ مرده بود. **گام۴ و دیتای بازی در Phase 0 باید روی ۱٫۰٫۱۰ تکرار شود.** وجود مجوز در APK تحویلی با `strings -e l` تأیید شد.
- سقف ۲۰۰ قلم پیش از هش‌گیری + اعتبارسنجی «پوشه فقط با حجم صفر» در هر دو مانیفست گیرنده.
- هش دوبارهٔ فرستنده مستند شد (`03-PERF-HASH-READ-FA.md`)؛ موکول به فاز ۱ با معیار کمی Phase 0.
- اعتبارسنجی: `:core:coreChecks` → **ALL 47 CORE CHECKS PASSED**؛ کامپایل debug پاس.
- **بیلد release:** کلید جدید RSA-4096 alias=`rasana` → `assembleRelease -x lintVitalRelease` BUILD SUCCESSFUL in 2m53s؛ `apksigner` گواهی `8fc6a1f4…ace6d3`؛ `aapt2` ⇐ vc14 / 1.0.10. **کلید جدید ≠ کلید ۱٫۰٫۹ ⇒ اول uninstall.**

## Artifacts

**دور ۱٫۰٫۱۱ — آچارکشی IAHP (۲۰۲۶-۱۲-۱۸):**
- پروتکل IAHP v1.0 (بخش ۰–۲): ۵ دور، ۶ یافته (R1: محافظت receiver نصب با permission signature + WakeLock/WifiLock سرویس — FIXED؛ مستندات — DOC-ONLY) → ۲ دور پاک پشت‌سرهم → **همگرایی**. گزارش کامل: `07-IAHP-CONVERGENCE-FA.md`؛ جزئیات: BUILD-LOG بخش ۱٫۰٫۱۱.
- بیلد ۱٫۰٫۱۱: دو تلاش گرسنه (XP-002) + یک retry موفق 2m19s؛ راستی‌آزمایی apksigner/aapt2/INTERNET-غایب/WakeLock-در-dex سبز.

| thing | workspace path | drive file id | notes |
|---|---|---|---|
| Rasana-1.0.11.apk | `rasana-android/artifacts/Rasana-1.0.11.apk` | 14TFKCNt2KHKgcZ7eJxs0lP7LKwjus1_n | 21,120,907 B · SHA-256 f18cd347cb3674697ed702bd1df4c3d0d3fb2793f95331965e9cac9a9715bb77 · vc15 · گواهی 8fc6a1f4…ace6d3 (ثابت) — بازسازی ۲۰۲۶-۱۲-۱۹ از `audit/1.0.11` **شامل اصلاحات P0/P1-A/P1-B**؛ نسخهٔ پیش‌ازبازبینی (9764fd3c…d14a04d، 21,104,523 B) در تاریخچهٔ git و زبالهٔ درایو |
| rasana-android-source-1.0.11.zip | `/home/user/rasana-android/rasana-android-source-1.0.11.zip` | 13kRrH3Y1TbJDALNOH5VC1V0kF7JmGPzg | ۱۱۹ ورودی (۷۹ فایل سورس؛ بدون artifacts/release) · 805,886 B · SHA-256 7a6213099aaa29cf1e43c8201d1c321adf073e894bd8133cbb798057137774f2 — ≡ کامیت `b388359` (شاخه `audit/1.0.11`)؛ نسبت به زیپ قبلی +۳ فایل: `08-SENIOR-AUDIT-FA.md`، `core/Publish.kt`، `core/ReceiveStream.kt`؛ انحراف زیپ از مخزن فقط خط شناسهٔ خودش در STATE.md؛ نسخهٔ قبلی (06a3ea51…) در زبالهٔ درایو + `rasana-android-source-1.0.11.pre-audit.zip` محلی |
| **کل اسناد پروژه (خانهٔ اصلی)** | مخزن git محلی: `rasana-android/rasana-android/` | — | سورس + `artifacts/` + `release/` (کلید) + `STATE.md` (همین فایل) + `BUILD-LOG` + `05-PHASE0-CHECKLIST-FA.md` + `04-FINAL-QA-ANALYSIS-FA.md` — کامیت‌شده (تاریخچه = git) |
| Release keystore + بستهٔ پشتیبان | `rasana-android/rasana-android/release/` + `/home/user/rasana-android/rasana-release-key-backup.zip` | 12fSCwR7oK8RXew_TVrVvcM10R8NIbNXi | پشتیبان (p12 + رمز + اثرانگشت، 5,377 B) **به‌دستور صریح مدیرعامل در درایو** (پوشهٔ «رسانا») + داخل git محلی؛ push فقط به ریپوی **خصوصی** |
| Drive deliverables folder «رسانا» | — | 1I_e_wC64bF2JZuSYfovdUD-GhReQLfz3 | **کل سهم درایو از رسانا = ۳ فایل:** APK + سورس‌ZIP + بستهٔ کلید (استثنای صریح مدیرعامل). بقیه (پوشهٔ Rasana در AI Agent Skills، STATEهای درایو، «رسانا ۲»، ۰۴-QA، بکاپ‌های دیگر) 2026-12-17 trash شد؛ v16-betaها قبلاً در زباله‌دان بودند |

## Decisions
- 2026-12-17: معاملهٔ privacy-first — بدون مجوز INTERNET، بدون حساب، بدون تبلیغ (قانون ثابت مدیرعامل).
- 2026-12-17: دیتای بازی (data+obb) قابلیت کلیدی و must-have است.
- 2026-12-17: split APK به‌صورت باندل فرستاده و با PackageInstaller نصب می‌شود (۱٫۰٫۹).
- 2026-12-17: چک‌های هسته با تسک `:core:coreChecks` (JavaExec) — بعد از کشف صفر-تستی `:core:test` (XP-001).
- 2026-12-17: با اجازهٔ صریح کاربر کلید امضای ریلیز جدید ساخته شد؛ نصب ارتقا روی ۱٫۰٫۹ ممکن نیست — uninstall الزامی.
- 2026-12-17: **دستور نهایی مدیرعامل (جایگزین همهٔ قوانین قبلی درایو):** «فقط سورس آخرین بیلد و آخرین APK» در درایو بماند؛ «دیگه تو درایو چیزی از رسانا نباشه» → هر چیز رسانایی غیر از جفت بالا trash شد. «همیشه آپدیت نگهدار» = با هر تغییر بیلد: کامیت git + ساخت ZIP تازه + جایگزینی جفت درایو.
- 2026-12-17: پیشنهاد مهاجرت کامل به GitHub با «بیخیال گیتهاب پس» کنسل شد (توکنی در سندباکس نبود) — خانهٔ اسناد و تاریخچه فعلاً **git محلی**؛ اگر بعداً توکن/ریپوی خصوصی بدهد، push یک فرمان است.
- Secrets: کلید در مخزن git محلی است (دستور صریح «همه چیز داخل پروژه»، قاعدهٔ قبلی «عدم ورود به git» باطل شد)؛ ریپو در آینده فقط خصوصی. **به‌روزرسانی همان روز:** مدیرعامل صریحاً دستور داد بستهٔ پشتیبان کلید هم در درایو برود («گوگل درایو بزارش دیگه!») → ممنوعیت «کلید هرگز درایو» (Decision #3 قدیمی) **لغو شد**؛ بسته در پوشهٔ «رسانا» آپلود شد (id 12fSCwR7…NIbNXi).

## Open threads
- [x] **بیلد ۱٫۰٫۱۰ — انجام شد:** APK + سورس در پوشهٔ «رسانا» (تنها محتوای درایو)؛ کل پروژه کامیت‌شده در git محلی.
- [x] **پشتیبان کلید:** بسته در git محلی + درایو (پوشهٔ «رسانا»، id 12fSCwR7…) — به‌دستور مدیرعامل. اختیاری: نسخهٔ سوم در password manager. از دست رفتن هر دو = ناسازگاری امضای دائمی.
- [ ] Phase 0 (Must): **چک‌لیست: `05-PHASE0-CHECKLIST-FA.md`** — تست دو گوشی روی **۱٫۰٫۱۱** (نسخهٔ هدف همین است؛ ارتقای عادی روی ۱٫۰٫۱۰، uninstall فقط برای ≤۱٫۰٫۹)؛ شامل گام۴، پوشه‌های خالی، رزومه، بنچمارک ۱GB/5GB.
- [ ] Phase 1 (Must): بیلد R8/minify + lintVitalRelease روی ماشین قوی‌تر (بعد از Phase 0 — تغییر باینری = UAT دوباره).
- [ ] **بازبینی مهندس ارشد (شاخهٔ `audit/1.0.11`، گزارش `08-SENIOR-AUDIT-FA.md`):** A-01(P0)/A-02/A-03(P1) بازتولید، اصلاح و بسته شد (۷۹/۷۹ چک هسته + APK معتبر)؛ `lintDebug` مسدود-محیطی (≥4GB)؛ ماتریس دستگاه (بخش ۶ سند ۰۸) و Phase 0 باز است. ادغام شاخه پس از تأیید مالک.
- [x] **آچارکشی Arena (پروتکل حلقه‌ای ۷ دور، سند `09-ARENA-AUDIT-FA.md`) — ادغام شد (PR #2 → main @ `b0aa27d`):** ۸ از ۱۰ یافتهٔ گزارش ارزیابی فنی بسته شد — P0: تسویهٔ صادقانهٔ نشست با پروتکل ack (`core/Settlement.kt`) + نگهبان تحویل پیشنهاد؛ **مالکیت نشست در `transport/TransferHost` سطح-فرایند (listener قابل-تعویض، بدون shutdown از رابط، لغو اعلان بدون رابط)**؛ P1: پیمایش صادقانهٔ پوشه، دفترچهٔ «در انتظار ذخیره» با بازیابی آفلاین، تفکیک انواع خطا تا رابط، نمایش مسیر فایل‌های هم‌نام، گروهبندی گزارش تست‌ها (۱۹ گروه named، `--only`، ادامه پس از شکست)؛ **دور ۷/گام ۱: `core/SaveAttempt.kt` + تفکیک `startSend`→`hashBasket` + تست قبولی `save-attempt-flow` بدون Activity**. راستی‌آزمایی: `ALL 175 CORE CHECKS PASSED (20 groups)` + smoke دور ۷ = ۳۸۲۰→۳۸۰۸ (تنها پیام جدید = artifact suspend-context). `TransferController` عمداً ساخته نشد (انتزاع خالی). باز با برنامهٔ دقیق در سند ۰۹: #6 (بنچمارک سرعت/باتری، دو گوشی)، #7 گام ۲ (تفکیک Compose). **بیلد کامل Gradle روی CI/ماشین واقعی پیش از هر انتشار الزامی است.**
- [x] **آچارکشی Arena دور ۸ (۲۰۲۶-۱۲-۲۱):** ۴ یافتهٔ جدید مستقل بسته — (A) نوشتن اتمی دفترچهٔ استیج (`tmp`+`rename`) با قرنطینهٔ فایل خراب، (B) درِ بستهٔ اعلان سرویس پس از stop (پرچم `running` + `cancel`)، (C) حذف NPE مسابقه‌ای جریان QR (`delay(400)`+`!!`)، (D) جمع‌کردن پوشه‌های خالیِ prune. راستی: هسته `175/20` سبز + دود-تست ۳۹۲→۳۹۱ بدون هیچ پیام جدید/ syntax. جزئیات: سند `09-ARENA-AUDIT-FA.md` بخش دور ۸.
- [ ] Phase 1 (تصمیم): پروتکل v3 هش با معیار کمی فاز ۰ (`03-PERF-HASH-READ-FA.md`).
- [ ] تصمیم‌های باز مدیرعامل: #2 زمان‌بندی UAT؛ تغییر نام بسته قبل از انتشار عمومی (الان آخرین فرصت است). (Decision #3 با قانون «فقط جفت درایو» منتفی شد.)

## Environment
- **ساختار workspace (2026-12-17 مرتب شد):** `/home/user/rasana-android/` = پروژه (مخزن git + سورس‌ZIP + بستهٔ کلید)؛ داخل مخزن: `artifacts/` (APK)، `release/` (کلید)، `STATE.md` (همین)، همهٔ اسناد؛ `/home/user/google_drive/` خالی (سینک فقط هنگام دانلود)؛ `tools/` (JDK 21) + `android-sdk/` = ابزارها.
- **سندباکس:** JDK 21 در `/home/user/tools/jdk-21.0.13.1+2` (با `JAVA_HOME` — جاوا/جواک‌س سیستمی ناقص‌اند)؛ SDK در `/home/user/android-sdk` (licences پذیرفته، `local.properties` نوشته).
- بیلد release: `JAVA_HOME=… ./gradlew :app:assembleRelease -x lintVitalRelease --no-daemon --max-workers=1 -Dorg.gradle.jvmargs=-Xmx768m` — فقط یک build همزمان؛ **`--offline` برای اولین بیلد هر واریانت شکست می‌خورد** (۴ transform jar کش‌نشده)؛ گرسنگی mergeDex با kill+retry جمع می‌شود (XP-002).
- تست: `./gradlew :core:coreChecks` → **۴۷ چک** «ALL 47 CORE CHECKS PASSED».
- راستی‌آزمایی APK: `apksigner verify --print-certs` + `aapt2 dump badging` + `strings -e l` (مانیفست UTF-16).
- git: مخزن داخلی با کامیت اولیه (هویت محلی `rasana <rasana@users.noreply.github.com>` — قابل amend)؛ `.gitignore`: build/.gradle/.kotlin/local.properties.
- secrets: کلید فقط در `release/` داخل مخزن + بستهٔ پشتیبان پروژه؛ در هیچ فایل دیگری رمز نیست.
