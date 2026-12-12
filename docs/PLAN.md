# نقشه‌ی پروژه‌ی «زبان‌یار»

> یادگاری وریا برای استاد حمیدرضا بخشعلی

## ۱. فناوری
| بخش | انتخاب |
|---|---|
| زبان | Kotlin 2.1 |
| UI | Jetpack Compose + Material 3 |
| معماری | MVVM (ViewModel + StateFlow) + Repository |
| ناوبری | Navigation Compose با گذارهای انیمیشنی |
| پایگاه داده | Room (آفلاین) |
| تنظیمات | DataStore Preferences |
| JSON | kotlinx.serialization |
| تایمر | Foreground Service + Notification (Chronometer) + AlarmManager |
| خروجی | XLSX دست‌ساز (بدون وابستگی سنگین) و PDF با `PdfDocument` |
| minSdk / targetSdk | 26 / 35 |
| package | `com.zabanyar.app` |

## ۲. ساختار پوشه‌ها
```
app/src/main/java/com/zabanyar/app/
├── ZabanYarApp.kt              ← Application + AppContainer (DI دستی)
├── MainActivity.kt             ← Splash سیستمی + میزبان Compose (RTL)
├── data/
│   ├── db/                     ← Entity ها، DAO ها، AppDatabase، Converters
│   ├── model/                  ← مدل‌های دامنه و آمار (StudentStats, ...)
│   ├── repository/             ← ClassroomRepository (تنها منبع حقیقت)
│   ├── prefs/                  ← SettingsRepository (DataStore)
│   └── backup/                 ← BackupManager (JSON)
├── domain/
│   └── ReportCalculator.kt     ← رتبه‌بندی، میانگین، شیب رگرسیون، پیشرفت
├── export/
│   ├── XlsxWriter.kt           ← نویسنده‌ی سبک xlsx (SpreadsheetML)
│   ├── PdfReportWriter.kt      ← PDF راست‌چین با فونت وزیرمتن
│   └── ShareHelper.kt          ← FileProvider + Intent.ACTION_SEND
├── timer/
│   ├── TimerState.kt           ← وضعیت دو تایمر
│   ├── TimerController.kt      ← منطق تایمر (singleton، StateFlow)
│   ├── TimerService.kt         ← Foreground Service + notification
│   └── AlertPlayer.kt          ← صدا و لرزش
├── ui/
│   ├── theme/                  ← رنگ، تایپوگرافی وزیرمتن، شکل‌ها، تم روشن/تاریک
│   ├── components/             ← GlassCard، AnimatedGradient، Confetti، ProgressRing، ...
│   ├── navigation/             ← Routes + NavHost
│   ├── splash/                 ← اسپلش انیمیشنی
│   ├── home/                   ← صفحه‌ی اصلی + لیست کلاس‌ها
│   ├── classroom/              ← صفحه‌ی کلاس، شاگردان، امتیاز، حضور، نوار تایمر
│   ├── student/                ← جزئیات شاگرد
│   ├── sessions/               ← ترم‌ها و جلسات
│   ├── reports/                ← گزارش جلسه و ترم، سکو، نمودار
│   ├── timer/                  ← صفحه‌ی تایمرها
│   ├── settings/               ← تنظیمات، بکاپ/بازیابی
│   └── about/                  ← تقدیم‌نامه
└── util/                       ← اعداد فارسی، تاریخ شمسی، Haptics
```

## ۳. مدل داده
```
Class (کلاس) 1──* Term (ترم) 1──* Session (جلسه)
Class 1──* Student (شاگرد)
Session 1──* ScoreEntry (امتیاز)   ← هر امتیاز: شاگرد، مقدار (+/−)، زمان
Session 1──* Attendance (حضور)     ← (جلسه، شاگرد) → حاضر | تأخیر | غایب
```
| جدول | فیلدهای اصلی |
|---|---|
| `classes` | id, name, description, colorIndex, createdAt |
| `students` | id, classId, name, note, createdAt |
| `terms` | id, classId, name, startedAt, endedAt?, isActive |
| `sessions` | id, termId, classId, number, startedAt, endedAt?, isLocked |
| `score_entries` | id, sessionId, studentId, value, createdAt |
| `attendance` | sessionId, studentId, status, updatedAt |

قواعد:
- با ساخت کلاس، «ترم ۱» به‌صورت خودکار ساخته می‌شود.
- هر کلاس حداکثر یک ترم فعال و هر ترم حداکثر یک جلسه‌ی باز دارد.
- با «پایان جلسه» جلسه قفل می‌شود؛ امتیاز و حضور آن دیگر قابل تغییر نیست.
- Undo آخرین امتیازِ جلسه‌ی باز را حذف می‌کند.

## ۴. محاسبات گزارش
- **گزارش جلسه:** مثبت، منفی و خالص هر شاگرد در جلسه؛ رتبه‌بندی بر اساس خالص؛ بیشترین امتیاز.
- **گزارش ترم:** مجموع، میانگین هر جلسه، نفر اول، درصد حضور (حاضر=۱، تأخیر=۰٫۵)،
  **بیشترین پیشرفت** = شیب رگرسیون خطی امتیاز خالص در جلسات (با تفاوت میانگین نیمه‌ی دوم و اول به‌عنوان معیار تکمیلی).
- سکوی نفرات اول تا سوم با انیمیشن.

## ۵. صفحه‌ها
1. **Splash** – اسپلش سیستمی + لوگوی انیمیشنی
2. **خانه** – هدر گرادیانی متحرک، آمار (تعداد کلاس‌ها/شاگردان/جلسات)، کارت‌های کلاس
3. **کلاس** – شروع/پایان جلسه، کارت شاگردان (مثبت/منفی/خالص)، حضور یک‌لمسی، Undo، نوار تایمر شناور
4. **دیالوگ امتیاز** – دکمه‌های ۵/۱۰/۲۰/۳۰/۴۰/۵۰ و فلش‌های ±۱، کنفتی/لرزش
5. **جزئیات شاگرد** – نمودار پیشرفت، آمار حضور، تاریخچه
6. **ترم‌ها و جلسات** – لیست، ترم جدید
7. **گزارش جلسه / گزارش ترم** – سکو، جدول، نمودار، خروجی Excel و PDF
8. **تایمرها** – تایمر کلاس (پیش‌فرض ۱:۳۰) و تایمر تسک (۱/۳/۵/۱۰ دقیقه + دلخواه)
9. **تنظیمات** – تم، مدت پیش‌فرض کلاس، صدا/لرزش، بکاپ و بازیابی
10. **درباره‌ی اپ** – تقدیم‌نامه با ظاهر تدریجی و درخشش

## ۶. مراحل پیاده‌سازی
1. نقشه، اسکلت Gradle، CI
2. لایه‌ی داده (Room، DataStore، Repository)
3. تم، فونت، کامپوننت‌ها، آیکون و Splash
4. خانه، کلاس‌ها، شاگردان، امتیازدهی
5. ترم/جلسه، حضور و غیاب، گزارش‌ها
6. تایمرها و Foreground Service
7. خروجی Excel/PDF و بکاپ JSON
8. درباره، تنظیمات، صیقل نهایی و README

## به‌روزرسانی ۲ (دیتابیس نسخه‌ی ۲)

- `classes.plannedSessions`: تعداد جلسات هر ترم (۰ = نامشخص) ← جلسات باقی‌مانده = برنامه‌ریزی‌شده − جلسات ترم فعال.
- جدول `class_schedule` (classId، dayOfWeek ۰=شنبه…۶=جمعه، startMinute، durationMinutes): برنامه‌ی هفتگی و تقویم.
- جدول `lectures` (termId + studentId، grade A+…F، topic، presentedAt): یک لکچر برای هر شاگرد در هر ترم.
- مهاجرت خودکار Room از نسخه‌ی ۱ به ۲؛ داده‌های قبلی حفظ می‌شوند (تست `MigrationTest`).
- فایل پشتیبان `formatVersion = 2` با فیلدهای `schedule` و `lectures`؛ فایل‌های قدیمی هم بازیابی می‌شوند.
- صفحه‌ی جدید: `ui/schedule` (تقویم هفتگی). جمله‌ی روز: `ui/home/Greetings.kt`.

## به‌روزرسانی ۳ (مصرف باتری)

- حذف WakeLock دائمی: هشدار دقیقه‌ی آخر و پایان با `TimerAlarms` (آلارم دقیق `ELAPSED_REALTIME_WAKEUP`)؛ فقط هنگام هشدار WakeLock ده‌ثانیه‌ای.
- شمارش ۲۰۰ میلی‌ثانیه‌ای فقط وقتی اپ روی صفحه است (`TimerController.setUiVisible`).
- نوتیفیکیشن با `Chronometer` شمارش معکوس را خودش انجام می‌دهد و فقط با تغییر وضعیت به‌روز می‌شود.
- انیمیشن‌های تزئینی با `rememberSlowPhase` (۱۲ تا ۲۰ فریم) و `LocalDecorativeMotion`؛ «حالت کم‌مصرف»، صرفه‌جویی باتری گوشی یا خاموش بودن انیمیشن‌های سیستم آن‌ها را ثابت می‌کند.
