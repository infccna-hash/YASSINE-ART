# ART YASSINE

An Android app for making your own little universe of feelings. Touch the screen, choose a feeling from the circle, and a living being of light is born where you touched. Every feeling joins the galaxy and stays there all day. Tap a being to dive into its own endless kaleidoscope world. The galaxy remembers past days.

## Install
Open the latest release on your phone, download `ART-YASSINE.apk`, and allow installing from this source when Android asks.

## How it's built
- `app/src/main/assets/www/index.html` holds the whole experience (canvas particles, WebAudio sound, local storage).
- `MainActivity.java` shows it full screen in a WebView. The back button closes the zoom, the menu or past days first.
- Every push to `main` builds the APK with GitHub Actions and publishes it as a release.
