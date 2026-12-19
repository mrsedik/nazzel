# Nazzel (حمّل) — Android video downloader

An Arabic Android app that downloads video and audio from a link. Open source alternative to tools like Snaptube.

<!-- TODO before publishing: add 3-4 phone screenshots here (home screen, quality picker, downloads list, settings). -->

## What it does

- Paste any link, or share to the app from any other app, and it reads the link and lists the available qualities.
- Download video at any quality, or audio as MP3 on its own.
- Background downloads with a notification and progress, cancellable at any time.
- Download WhatsApp statuses from the device itself, after you have viewed them in WhatsApp.
- Arabic right-to-left interface, dark mode, no ads and no tracking.

The engine is yt-dlp through the `youtubedl-android` library, the same engine behind apps like Seal. It covers more than 1,800 sites, including YouTube, TikTok, Twitter/X, Facebook, Vimeo, SoundCloud and public Telegram posts.

## What it does not do

- Nothing behind DRM or a paid subscription: Netflix, Shahid, OSN, Spotify Premium.
- Instagram needs a signed-in cookie and may put the account at risk. The option is in settings and off by default.
- WhatsApp statuses are read from the device's own files, so only your own device, never someone else's.
- Telegram stories are not supported in this version (they need an MTProto client).
- It is not on Google Play, because Google's policy blocks YouTube downloaders. Distribution is a direct APK.

## Download

Get the latest `app-release.apk` from [Releases](../../releases/latest).

## Install

1. Download `app-release.apk` from Releases.
2. The browser warns that the file type may harm the device: choose **Download anyway**.
3. On install, Android asks to allow installs from this source: **Settings → Allow from this source → Install**.
4. If Play Protect warns: **More details → Install anyway**.
5. On first run, two optional permissions:
   - Notifications (Android 13+) for the progress bar.
   - All files access, so downloads land in `Download/Hammel` and WhatsApp statuses can be read. Without it, files stay in the app's private folder.

The current build is `arm64-v8a`, which covers modern Android devices. Signing has been stable since v0.1.7, so updates install over each other.

## Build

The project builds on GitHub Actions: every push to `main` produces a new APK on Releases.

To build locally:

```bash
./gradlew assembleRelease
```

You need JDK 17 and Android SDK 34.

### Windows build

`desktop/` holds a Windows app (C# WinForms) on the same engine. It builds on GitHub Actions and ships as a ZIP with `Hammel.exe` and a `bin` folder containing yt-dlp and ffmpeg.

## Signing

The Android signing key is not in the repository. CI reads it from GitHub Secrets (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`), and a CI step fails if a key file or password is ever committed by mistake.

## Credits and licences

This app stands on open source work by other people, used under their own licences:

- [youtubedl-android](https://github.com/yausername/youtubedl-android) - GPL-3.0, runs yt-dlp inside the app.
- [yt-dlp](https://github.com/yt-dlp/yt-dlp) - the download engine.
- [ffmpeg](https://ffmpeg.org) - audio and video conversion in the Windows build.

Because of these, the app itself is GPL-3.0 and its source stays public.

## License

GPL-3.0, because the app uses GPL-licensed open source libraries.

---

# النسخة العربية

تطبيق أندرويد عربي بيحمّل فيديوهات وصوت من أي لينك. بديل مفتوح المصدر لأدوات زي سناب تيوب.

## بيعمل إيه

- تلصق أي لينك، أو تعمل مشاركة من أي تطبيق تاني، والتطبيق يحلّل اللينك ويوريك الجودات المتاحة.
- تحميل فيديو بأي جودة، أو صوت MP3 لوحده.
- تحميل في الخلفية مع إشعار وتقدّم، وإلغاء في أي وقت.
- تحميل ستاتس واتساب من جهازك (بعد ما تشوفها في واتساب).
- واجهة عربي RTL، وضع ليلي، وبدون إعلانات أو تتبّع.

المحرك اللي بيشتغل تحته هو yt-dlp عن طريق مكتبة youtubedl-android، يعني نفس المحرك اللي بيشغّل تطبيقات زي Seal. بيغطي أكتر من 1800 موقع: يوتيوب، تيك توك، تويتر/X، فيسبوك، فيميو، ساوند كلاود، وبوستات تليجرام العامة.

## اللي مش بيعمله

- مش بينزّل من حاجة ورا DRM أو اشتراك مدفوع (نتفليكس، شاهد، OSN، سبوتيفاي المدفوع).
- انستجرام محتاج تسجيل دخول بكوكيز، وممكن يعرّض الحساب للحظر. الخيار موجود في الإعدادات ومقفول افتراضيًا.
- ستاتس واتساب بتتقرأ من ملفات الجهاز نفسه، يعني بتاعة جهازك أنت بس، مش جهاز حد تاني.
- ستوريز تليجرام مش مدعومة في النسخة دي (محتاجة عميل MTProto).
- التطبيق مش على جوجل بلاي، لأن سياسات جوجل بتمنع تطبيقات تحميل فيديوهات يوتيوب. التوزيع APK مباشر.

## التحميل

من صفحة Releases في آخر نسخة، نزّل ملف app-release.apk وافتحه على التليفون (لازم تسمح بالتثبيت من مصدر غير معروف).

## التثبيت والصلاحيات

١. نزّل `app-release.apk` من صفحة Releases.
٢. المتصفح هيقول «هذا النوع من الملفات قد يضر جهازك» → «تحميل على أي حال».
٣. عند التثبيت هيطلب السماح بالتثبيت من مصدر غير معروف → الإعدادات → «السماح من هذا المصدر» → تثبيت.
٤. لو ظهر تحذير Play Protect → «مزيد من التفاصيل» → «تثبيت على أي حال».
٥. بعد أول تشغيل:
 - إشعارات (أندرويد ١٣+): عشان شريط التقدم. اختيارية.
 - الوصول لكل الملفات: عشان يحفظ في Download/Hammel ويقرأ ستاتس واتساب. من غيرها بيحفظ في مجلد التطبيق الخاص.

النسخة الحالية arm64-v8a (كل أجهزة أندرويد الحديثة). التوقيع ثابت من v0.1.7، فالتحديثات بتتثبت فوق بعضها.

## البناء

المشروع بيتبني على GitHub Actions. كل push على main بيطلع APK جديد على Releases.

للبناء على جهازك:

 ./gradlew assembleRelease

محتاج JDK 17 و Android SDK 34.

## نسخة ويندوز

في `desktop/` تطبيق ويندوز (C# WinForms) بنفس المحرك. بيتبني على GitHub Actions وينزل كـZIP فيه `Hammel.exe` ومجلد `bin` فيه yt-dlp و ffmpeg.

## التوقيع

مفتاح توقيع الأندرويد مش في الريبو. البيلد بياخده من GitHub Secrets (`ANDROID_KEYSTORE_BASE64` و `ANDROID_KEYSTORE_PASSWORD`)، وفيه خطوة في الـCI بتفشل لو أي ملف مفتاح أو باسورد اترفع بالغلط.

## الترخيص

GPL-3.0، لأن التطبيق بيستخدم مكتبات مفتوحة المصدر بترخيص GPL.
