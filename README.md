# Strikers Dojo Tkd (Android App + Netlify Web Edition)

This repository contains **two ready-to-use targets**:

1. **Netlify Web Edition (`netlify-site/`)** — Zero-build static HTML/CSS/JS web trainer automatically configured via `netlify.toml`.
   - Interactive 360° 3D Body Target Map (WT scoring zones, vulnerabilities, illegal zones)
   - WT Sparring & Heavy Bag Round Timer with Web Audio brass bells, 10s warning & voice cues
   - Mobile Browser Accelerometer Strike Power Meter (`DeviceMotionEvent` on HTTPS)
   - Korean Command Studio flashcards (persisted in `localStorage`)
   - Belt Progression Roadmap
2. **Native Android App (`app/`)** — Full Kotlin / Jetpack Compose app featuring native `SensorManager` accelerometer power tracking, offline `MediaPlayer` brass bells, haptic feedback patterns, formatted PDF export, and Gemini AI Corner Tactics.

## Deploy to Netlify via GitHub

1. Push this repository to **GitHub**.
2. Go to **Netlify** → **Add new site** → **Import an existing project** → select your GitHub repo.
3. Netlify automatically detects `netlify.toml`:
   - **Build command:** *(leave empty)*
   - **Publish directory:** `netlify-site`
4. Click **Deploy site** — live in seconds!

## Build the Android APK

Open the project in Android Studio or run:

```bash
./gradlew :app:assembleDebug
```
