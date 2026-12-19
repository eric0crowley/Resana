# ۰۸ — بازبینی مهندس ارشد اندروید روی رسانا ۱٫۰٫۱۱

> ## تصمیم نهایی: **نیازمند آزمون**
> هر سه ایراد فهرست‌شده (P0 + دو P1) بازتولید، اصلاح و با تست سبز بسته شدند؛
> اما تأیید انتقال دوطرفه روی دستگاه واقعی (Phase 0) انجام نشده و `lintDebug` در این محیط اجراشدنی نیست.
> **شرط عبور باقی‌مانده:** ماتریس بخش ۶ روی دو گوشی واقعی + اجرای lint روی ماشین ≥4GB.
>
> سورس: `rasana-android-source-1.0.11.zip` ≡ مخزن (شامل همین سند و هر سه اصلاح؛ بدون `artifacts/` و `release/`). شناسهٔ SHA/تعداد فایلِ زیپِ تحویلی در `STATE.md` (بند زیپ) ثبت می‌شود — انحراف زیپ از مخزن فقط همان خط شناسهٔ خودِ زیپ است (قاعدهٔ همیشگی).
> شاخه: **`audit/1.0.11`** از `2cab249` — ۴ کامیت بازگشت‌پذیر: `712a4d6` (P0) · `790a178` (P1-A) · `65e4434` (P1-B) · `C4` (این سند).

## ۱. تطبیق نسخه و برابری سورس

| مورد | مقدار | شاهد |
|---|---|---|
| applicationId | `com.resano.rasana` | `app/build.gradle.kts:29` |
| versionName / versionCode | `1.0.11` / `15` | `app/build.gradle.kts:32-33` |
| minSdk / targetSdk / compileSdk | 29 / 36 / 36 | `app/build.gradle.kts:15,30-31` |
| JDK مبنا | 21 | `compileOptions` + `jvmToolchain(21)` |
| زیپ ≡ مخزن | ۱۱۵/۱۱۶ فایل بایت‌به‌بایت یکسان؛ تنها `STATE.md` (خط شناسهٔ خودِ زیپ) فرق دارد — نه کد | `diff -r` |

## ۲. وضعیت مخزن و baseline (پیش از هر تغییر)

- شاخهٔ مستقل `audit/1.0.11` از `2cab249`؛ porcelain=0؛ `fsck` تمیز.
- `./gradlew :core:coreChecks :app:lintDebug :app:assembleDebug --no-daemon --max-workers=1 -Dorg.gradle.jvmargs=-Xmx768m`:
  - `:core:coreChecks` → **`ALL 47 CORE CHECKS PASSED`** (لاگ `/home/user/audit-baseline.log`)
  - `:app:compileDebugKotlin` → UP-TO-DATE
  - `:app:lintDebug` → **گرسنگی** (avail=9MB، JVM لینت 1240MB) — تلاش ۲ با Xmx1024m سندباکس را wedge کرد (نیازمند کشتار out-of-band) → **مسدود-محیطی** (بخش ۷)
  - `:app:assembleDebug` (جدا) → **BUILD SUCCESSFUL in 3m 12s** (`/home/user/audit-assemble.log`)

## ۳. نقشهٔ جریان (مالک وضعیت · رشته · لغو · خطا)

وضعیت UI: `mutableStateOf` در `MainActivity` (کامپوز/Main). وضعیت پروتکل: setهای همزمان داخل `NearbyTransport`. I/O: `Dispatchers.IO` + executor `io`.

1. **انتخاب سبد** — محاسبهٔ SHA-256 هر قلم (I/O) → `sendOffer` (`NearbyTransport.kt:430`). مالک: `outgoingPlans[endpoint]`. خطا: «منبع فایل پیدا نشد»/شکست send. لغو: نگهبان ۲ دقیقه (`postDelayed` 120s).
2. **پیشنهاد** — پیام `session-manifest` (v=2: fileId/name/size/sha256/mime)؛ گیرنده `onOffer` → `pendingOffer` (کامپوز) → دیالوگ.
3. **جفت‌سازی** — Nearby: discovery/advertising → `pairRequest` (تأیید ارقام). QR: `qrRole` → `QrCode.pairingPayload` (کد6+fp+توکن خام در QR = کانال نوری؛ روی سیم فقط `auth-token` هش‌شده) → `connect`. انقضا: `PairingSession.isExpired` (TTL).
4. **قبول/رد** — `acceptOffer` (`acceptedSessions` + `resumeOffsets` از روی استیج) / `rejectOffer`. پاسخ‌نگرفتن ۲ دقیقه → لغو.
5. **دریافت موقت** — `manifest` سپس استریم → `handleIncomingStream` → استیج `staging/<session>/<id>/<relative>`؛ پیشوند موجود دوباره هش (resume). لغو: `cancelPayload` قبل از شروع / `cancelCurrent`. خطا: «استریم بدون manifest»/«قبل از قبول».
6. **بررسی SHA-256** — `verified = (transferred == size) && (hash == sha256)`؛ `!verified` → حذف استیج + «دریافت ناموفق» (هیچ‌وقت منتشر نمی‌شود ✓). APK → صف `signerReviews` فقط با `verified=true` + اثرانگشت (`ApkSigner`).
7. **انتشار** — `MediaStorePublisher.publish` (Downloads/Rasana, IS_PENDING) یا `publishToTree` (SAF) — هر دو حالا از درگاه‌های تست‌پذیر `core/Publish.kt` عبور می‌کنند؛ حذف استیج فقط پس از انتشارِ تأییدشده.

نقاط لغو کاربر: «رد کردن» دیالوگ · `cancelCurrent` · لغو اعلان `TransferService` (PendingIntent) · قطع اتصال (`onDisconnected` → پاک‌سازی `pendingOffer`/`pairRequest`/توقف سرویس).

## ۴. فهرست ایرادها (وضع نهایی)

| شناسه | شدت | فایل:خط (مبنا) | خلاصه | وضع |
|---|---|---|---|---|
| A-01 | **P0** | `MediaStorePublisher.kt:47` + `MainActivity.kt:1018,3796,1061` | نتیجهٔ `resolver.update` نادیده گرفته می‌شد؛ فراخواننده در هر شکست `staged` را حذف می‌کرد → از دست رفتن دادهٔ دریافتی | **بسته** — `712a4d6` |
| A-02 | P1 | `MediaStorePublisher.kt publishToTree` | بعد از `createFile`، شکست `openOutputStream`/`copyTo` بدون پاک‌سازی سند تازه | **بسته** — `790a178` |
| A-03 | P1 | `NearbyTransport.kt:355-400` | بدون کنترل ظرفیت اعلام‌شده قبل از نوشتن هر قطعه | **بسته** — `65e4434` |
| A-04 | P2 (مشاهده) | `MainActivity` شاخه DIRECTORY_MIME | `staged.delete()` پیش از موفقیت `createReceivedDirectory` — شکست ← نشانگر حذف‌شده | بدون تغییر (خارج از دستور) |
| A-05 | P2 (مشاهده) | دیالوگ `signerReviews` | مسابقهٔ دوباره‌لمس «پذیرفتن و ذخیره» (پیش‌وجود): دو coroutine هم‌زمان می‌توانند هم‌زمان منتشر کنند — نیازمند مدل state machine بخش ۴ دستور | بدون تغییر — خوراک workstream معماری |

## ۵. بازتولید و تست (قبل/بعد) — شواهد در `/home/user/`

| ایراد | قبل (بازتولید) | بعد (اصلاح + تست) |
|---|---|---|
| A-01 | `audit-repro-p0.log` — `AssertionError: FAIL: finalize=0 must fail publish with PublishFailedException (got=null)` یعنی انتشارِ تأییدنشده «موفقیت» برمی‌گرداند | `audit-after-p0.log` — `ALL 56 CORE CHECKS PASSED` + `audit-compile-retry2.log` — `BUILD SUCCESSFUL in 2m 34s` |
| A-02 | `audit-repro-p1a.log` — `FAIL: tree openOutput failure deletes the newly created document (expected=new-doc actual=null)` | `audit-after-p1a.log` — `ALL 63 CORE CHECKS PASSED` + `audit-compile-p1a2.log` — `BUILD SUCCESSFUL in 2m 25s` |
| A-03 | `audit-repro-p1b.log` — `FAIL: zero-length with data must overflow (got=…transferred=2…overflow=false)` یعنی بایت‌های زائد نوشته می‌شد | `audit-after-p1b.log` — `ALL 79 CORE CHECKS PASSED` + `audit-compile-p1b5.log` — `BUILD SUCCESSFUL in 1m`، APK معتبر 26,114,764 B (۱۹۳ فایل، vc15، INTERNET=0) |

دستور بازتولید:
```bash
cd /home/user/rasana-android/rasana-android
export JAVA_HOME=/home/user/tools/jdk-21.0.13.1+2
./gradlew :core:coreChecks --no-daemon --max-workers=1 -Dorg.gradle.jvmargs=-Xmx768m
./gradlew :app:assembleDebug --no-daemon --max-workers=1 \
  -Dorg.gradle.jvmargs='-Xmx1024m -XX:MaxMetaspaceSize=384m' \
  -Dkotlin.compiler.execution.strategy=in-process   # هرگز ترکیب با coreChecks در یک اجرا (OOM-kill)
```
بازگشت: `git revert 65e4434 790a178 712a4d6` (هر کامیت مستقل و کوچک).

تست‌های افزوده (۳۲ چک جدید در `CoreTests.kt`؛ مجموع **۷۹/۷۹**):
- P0: finalize=0 → شکست+پاک‌سازی+حفظ staged · finalize=1 → کلید · شکست کپی در میانه · دیده‌شدن پاک‌سازیِ تأییدنشده · مسیر موفق هرگز staged را حذف نمی‌کند.
- P1-A: شکست openOutput → حذف فقط سند تازه · موفقیت بدون پاک‌سازی · پیام پاک‌سازی · فایل قبلی کاربر هرگز لمس نمی‌شود.
- P1-B: طول صفر (خالی/با داده) · قطع دقیقاً در مرز قطعه · استیج کامل+استریم خالی (retry بعد از شکست انتشار) · یک بایت زائد → overflow بدون نوشتن · پیشوند خراب → هش غلط · ادامه از آخرین بایت → کامل · ناقص بدون exception · ریست استیج بزرگ‌تر · پیشرفت صعودی.

## ۶. ماتریس تست Phase 0 (تبدیل‌شده از `05-PHASE0-CHECKLIST-FA.md` + سناریوهای دستور)

> **وضع همهٔ ردیف‌ها: اجرا نشده** — دستگاه واقعی در دسترس نیست. پرکردن «نتیجه/شاهد» فقط با عکس/لاگ/زمان مجاز است.
> هدف: `Rasana-1.0.11.apk` · SHA `9764fd3c…d14a04d` · vc15. تفکیک «گوشی واقعی» از «شبیه‌ساز» الزامی است.

| # | سناریو | پیش‌شرط | انتظار | پوشش API | نوع | نتیجه | شاهد |
|---|---|---|---|---|---|---|---|
| M-01 | نصب: ارتقا روی ۱٫۰٫۱۰؛ uninstall اول برای ≤۱٫۰٫۹ | دو گوشی (ترجیحاً دو سازنده) | نصب موفق؛ SHA مطابق | 29,33,35,36 | واقعی | | |
| M-02 | اجرای اول + مجوزها + گام۴ (دسترسی کامل فایل‌ها حس شود) | — | بدون کرش؛ کلید فعال و نشانگر درست | 29,33,35,36 | واقعی | | |
| M-03 | جفت‌سازی QR بدون اینترنت | بلوتوث/موقعیت روشن | اتصال + زمان کشف/اتصال ثبت شود | 29,33,35,36 | واقعی | | |
| M-04 | اتصال مستقیم بدون QR، بدون اینترنت | همان | اتصال موفق | 33,35,36 | واقعی | | |
| M-05 | تک‌فایل تصویر — هش مطابق | M-03/04 | «ذخیره شد» + هش یکسان مبدأ/مقصد | 29,33,35,36 | واقعی | | |
| M-06 | سبد ۱۰۰ فایل کوچک | — | همه رسیدند؛ بدون تکرار ناخواسته | 29,33,35,36 | واقعی | | |
| M-07 | فایل صفر بایت | — | ذخیره/ردِ منطقی بدون کرش (پوشش overflow صفر در کد ✓ تست هسته) | 29,33,35,36 | واقعی | | |
| M-08 | فایل >۲GB (در صورت ظرفیت دستگاه) | فضای کافی | انتقال کامل یا خطای صریح و صادقانه | 33,35,36 | واقعی | | |
| M-09 | نام فارسی تکراری در سبد | — | هر دو ذخیره بدون روی‌هم‌افتادن (staging با fileId ✓) | 29,33,35,36 | واقعی | | |
| M-10 | ارسال پوشه با فرعی (عمق ≤۱۲) | — | ساختار مقصد درست | 29,33,35,36 | واقعی | | |
| M-11 | APK تکی + کارت امضا + نصب با تأیید | — | نصب فقط با تأیید کاربر | 29,33,35,36 | واقعی | | |
| M-12 | باندل split APK — نصب یکجای PackageInstaller | — | نصب موفق؛ ناسازگاری صریح گزارش شود | 30+ | واقعی | | |
| M-13 | دیتای بازی legacy (Android/data\obb) + انتقال خودکار | گام۴ | مپ/اسکین سر جایش | 29–32 legacy؛ 33+ محدودیت | واقعی | | |
| M-14 | مسیر SAF: پوشهٔ دریافت سفارشی | انتخاب درخت | ذخیره در همان پوشه؛ تاریخچه مرتب | 29,33,35,36 | واقعی | | |
| M-15 | پوشهٔ خالی (+ داخل پوشهٔ پر) و ردِ ادعای کاذب | — | ساخت/ردِ درست | 29,33,35,36 | واقعی | | |
| M-16 | قطع در ۱۰٪/۵۰٪/۹۵٪ + resume از همان‌جا | — | بدون شروع دوباره؛ بدون فایل ناقص قابل استفاده | 29,33,35,36 | واقعی | | |
| M-17 | خاموشی صفحه / تماس ورودی حین انتقال | — | از سر گرفته می‌شود | 29,33,35,36 | واقعی | | |
| M-18 | چرخش + مرگ فرایند (کشته‌شدن اپ) | — | بدون انتشار تکراری؛ وضعیت بازیابی صادقانه | 29,33,35,36 | واقعی | | |
| M-19 | لغو از اعلان + رد پیشنهاد + لغو وسط ارسال | — | بازگشت به حالت عادی؛ پیام روشن | 29,33,35,36 | واقعی | | |
| M-20 | کمبود فضا در مقصد | پرکردن دیسک | علت + اقدام بعدی؛ staged حفظ می‌شود (اصلاح P0 ✓) | 29,33,35,36 | واقعی | | |
| M-21 | تعویض نقش فرستنده/گیرنده بین دو گوشی | M-05..08 تکرار | نتایج هم‌سنگ | 29,33,35,36 | واقعی | | |
| M-22 | بنچمارک 1GB/5GB (جدول چک‌لیست ۰۵ بخش ۸) + زمان اولین بایت/نرخ/حافظهٔ اوج/زمان هش — ۵ بار هر کدام | دو گوشی ثابت | میانه+دامنه با مدل دستگاه؛ **بدون عدد تخمینی** | — | واقعی | | |
| M-23 | کنترل: اجرای تست‌های هسته/lint/build پس از هر تغییر | — | core 79/79 ✓ (انجام شد) · build APK معتبر ✓ (انجام شد) · lint → بخش ۷ | — | سندباکس | **core+build سبز؛ lint مسدود** | لاگ‌های بخش ۵ |

## ۷. موارد اجرا‌نشده، دلیل و گام بعدی

| مورد | دلیل | گام بعدی |
|---|---|---|
| `lintDebug` | سندباکس ۲گیگ: تلاش ۱ (Xmx768m) → avail=9MB گرسنگی؛ تلاش ۲ (Xmx1024m) → wedge سندباکس (کشتار out-of-band لازم شد) | اجرای `:app:lintDebug` روی ماشین ≥4GB و الحاق خروجی به این سند |
| ماتریس بخش ۶ (M-01..M-22) | دستگاه واقعی در دسترس نیست | مالک: `05-PHASE0-CHECKLIST-FA.md` / این ماتریس را با عکس/لاگ پر می‌کند |
| بنچمارک عملکرد ۵× (زمان جفت‌سازی، TTFB، نرخ، حافظهٔ اوج، زمان هش) | نیازمند دو گوشی ثابت | همراه M-22 |
| `dumpsys` مصرف منابع/قفل‌های TransferService | نیازمند دستگاه | بعد از M-17 |
| مقایسهٔ بیلد R8 آزمایشی | محیط ≤4GB (طبق قاعدهٔ خودِ دستور) + اول تست مسیرهای اصلی | بعد از Phase 0؛ `isMinifyEnabled=false` دست‌نخورده ✓ |
| جداسازی منطق تصمیم از Compose + مدل state machine + ضمانت انتشارِ-یک-بار در دوباره‌لمس/بازسازی (بند ۴ دستور) | workstream معماری با الزام «تست مشخصه قبل از جابه‌جایی» — خارج از فهرست P0/P1 | فاز بعدی؛ A-05 خوراک اول آن |
| هشدار A-04/A-05 | مشاهده‌شده، خارج از دستور اصلاح | ثبت‌شده در بخش ۴ |

**تأیید نشده/محیطی بودن‌ها هرگز به‌عنوان موفقیت اعلام نشده‌اند.** موفقیت بیلد ≠ سلامت محصول.

## ۸. ضمیمه: پچ‌ها و رسپی‌های محیطی

- کامیت‌ها (شاخه `audit/1.0.11`): `712a4d6` → `790a178` → `65e4434` → این سند. بازگشت: `git revert` معکوس.
- **رسپی بیلد این سندباکس (۲گیگ) — درس‌خورده از این جلسه:**
  1. هرگز `coreChecks` و `assembleDebug` در یک اجرا (اوج ترکیبی → OOM-kill هستهٔ گرادل با پیام «daemon disappeared»).
  2. کامپایل: `--no-daemon --max-workers=1 -Dorg.gradle.jvmargs='-Xmx1024m -XX:MaxMetaspaceSize=384m' -Dkotlin.compiler.execution.strategy=in-process` — Xmx768m برای compileDebugKotlin مرتب به حلقهٔ GC می‌افتد.
  3. یخ‌زدن (CPU-time ثابت): `pkill -9 java` → ری‌استارت فوری — هر ری‌استارت روی state نیمه‌گرم جلوتر می‌رود (الگوی XP-002).
  4. APK خرابِ بسته‌بندی‌نشده بعد از وسط‌کشته‌شدن: `rm -rf app/build/outputs/apk/debug app/build/intermediates/{apk,dex,merge_dex,merge_java_res,merged_java_res}` → ری‌استارت.
  5. `lintDebug` فقط روی ≥4GB.
- کلید امضا و رمز آن در این دور خوانده/کپی/ثبت نشد (طبق دستور).
