# OpenJarvis Android app

This is a native Android companion for the Cloudflare Gemini gateway.

## Included in v0.1
- Native Android app screen.
- Android speech recognition for microphone input.
- Android TextToSpeech for spoken replies.
- Gemini chat through the Cloudflare Worker.
- Explicit local command allowlist: open Settings, YouTube, Chrome, WhatsApp, Gmail, Maps, Clock, Docs, Camera, or Files; go home; open the alarm screen for a requested time.
- File access uses Android's document picker. A file is not automatically read or uploaded.
- The Cloudflare bearer token is held in memory only and is not saved by the app.

## Build
GitHub Actions workflow .github/workflows/android-apk.yml builds a debug APK when Android source changes. Download the openjarvis-android-debug artifact from a successful workflow run.

## Install
Install the APK on the Android tablet. Android may ask permission to install from the browser or file manager. Grant microphone permission only if you want voice input.

## Boundaries
This first version does not inspect other apps' screens, read notifications, click arbitrary UI elements, or run continuously in the background. It uses explicit Android intents for the listed actions. Device-control features should be added individually and with clear Android permissions.
