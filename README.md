# Smart Screenshot — Android Studio project

This is a native Android project containing Java (`MainActivity.java`) and Kotlin (`CaptureService.kt`, `FloatingService.kt`) source.

## What it does
- Requests Android's official screen-capture consent.
- Captures one frame from a MediaProjection session.
- Saves PNG files to `Pictures/SmartScreenshot`.
- Can show a floating camera button after the user grants overlay permission.
- Uses a fresh system consent prompt for each capture.

## Important limitation
This app cannot capture another app's protected `FLAG_SECURE` content. Android may also block capture of certain system surfaces. It does not attempt to bypass those protections.

## Build
1. Install Android Studio.
2. Open this `SmartScreenshotAndroid` folder.
3. Allow Gradle sync and install Android SDK Platform 35 if prompted.
4. Run on your Android phone.
5. On first launch, tap **Enable floating button** and grant "Display over other apps".
6. Tap **Capture screen** and approve Android's screen-capture prompt.
7. The PNG is saved in `Pictures/SmartScreenshot`.

## Notes
- The floating button opens the app and asks for capture consent again. Android 14+ requires user consent for each MediaProjection session.
- This is a starter project. It has not been built or tested on your specific device in this environment.
- The app uses a simple native dashboard rather than a WebView because the HTML-to-APK wrapper you tried does not expose the required Android APIs.
