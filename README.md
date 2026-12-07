# تنزيل من يوتيوب · YouTube Downloader (Android)

تطبيق أندرويد صغير بينزّل فيديوهات يوتيوب العامة على جهازك. الصق الرابط، اختار الجودة، والتطبيق ينزّل الملف في مجلد التنزيلات.

A small Android app that downloads public YouTube videos to your phone. Paste a link, pick a quality, and the file lands in your Downloads folder.

## المزايا

- بيفهم روابط `watch` و `youtu.be` و `shorts` و `live` و `music.youtube.com`.
- جودات: أعلى جودة، 1080p، 720p، 480p، 360p، صوت فقط M4A، صوت فقط MP3.
- شريط تقدم مع الوقت الباقي، وإلغاء في أي لحظة.
- بيشتغل من شاشة المشاركة في أي تطبيق تاني (Share ← تنزيل من يوتيوب).
- محرك التنزيل (yt-dlp) بيحدّث نفسه أول ما تفتح التطبيق، فالتطبيق بيفضل شغال لما الموقع يتغير.
- واجهة عربية RTL، بدون إعلانات، بدون حسابات، بدون أي بيانات بتتجمّع.

## Features (English)

- Understands `watch`, `youtu.be`, `shorts`, `live` and `music.youtube.com` links.
- Qualities: best, 1080p, 720p, 480p, 360p, audio-only M4A, audio-only MP3.
- Progress with ETA, cancel at any time.
- Registers as a share target, so you can send a link from the YouTube app straight into it.
- Self-updating download engine (yt-dlp), so page changes on the site don't break it.
- Arabic RTL interface, no ads, no account, no analytics.

## التثبيت

1. نزّل الـ APK من صفحة [Releases](https://github.com/nilebuilds/youtube-downloader-android/releases/latest).
2. افتح الملف، ولو النظام سأل اسمح بالتثبيت من مصدر غير معروف.
3. يعمل على أندرويد 7.0 (API 24) وأحدث، لمعمارية `arm64-v8a` فقط.
4. النسخة الجاهزة في Releases هي 1.1.0، والمصدر في المستودع ده هو شجرة 1.0.0.
5. أول تشغيل محتاج إنترنت: التطبيق بينزّل محرك التنزيل (yt-dlp) مرة واحدة.

## Install

Get the APK from [Releases](https://github.com/nilebuilds/youtube-downloader-android/releases/latest) and open it. Android 7.0 (API 24) or newer, `arm64-v8a` only. The first launch needs a connection, because the app fetches the download engine (yt-dlp) once.

## البناء من المصدر · Build from source

Requirements: JDK 17, Android SDK 34, Gradle 8.5.2.

```bash
gradle assembleDebug     # app/build/outputs/apk/debug/
gradle assembleRelease   # signed with the debug key unless you add a signing config
```

نسخة أخف بدون ffmpeg (حوالي 1 ميجا بدل 19 ميجا، بس بتخسر MP3 ودمج الصوت مع الفيديو):

```bash
gradle assembleDebug -Pffmpeg=false
```

## كيف بيشتغل

الواجهة بتقرا الرابط من الحافظة أو من شاشة المشاركة، وبتتحقق إنه رابط يوتيوب، وبعدين بتشغّل مكتبة [youtubedl-android](https://github.com/yausername/youtubedl-android) (غلاف أندرويد لـ yt-dlp) مع خيارات الجودة المطلوبة. الملف بيتحفظ في مجلد التنزيلات عن طريق MediaStore، فمفيش حاجة لصلاحية تخزين على أندرويد 10 وأحدث.

## تنبيه قانوني

نزّل بس المحتوى اللي ليك حق فيه، أو اللي صاحبه سامح بتنزيله، أو اللي القانون في بلدك بيسمح بيه. احترام شروط استخدام يوتيوب وحقوق أصحاب المحتوى مسؤوليتك إنت. التطبيق أداة، ومش تشجيع على مخالفة الحقوق. الفيديوهات الخاصة أو اللي محتاجة تسجيل دخول مش هتشتغل.

Only download content you have the rights to, that the rights holder allows, or that the law where you live permits. Following YouTube's terms and copyright law is your responsibility. The app does not handle private or login-only videos.

## الترخيص

GPL-3.0. التطبيق بيستخدم مكتبة youtubedl-android المرخّصة بـ GPL-3.0، فالترخيص لازم يكون متوافق معاها. شوف [LICENSE](LICENSE).
