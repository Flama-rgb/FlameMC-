# FlameMC

Android AI-video studio prototype built with Kotlin and Jetpack Compose, with a secure backend foundation.

## Android APK
A GitHub Actions workflow builds a debug APK on pushes to `main`. Open **Actions → Build FlameMC APK**, wait for a successful run, then download the `FlameMC-debug-apk` artifact.

## App status
The Android app currently contains the FlameMC studio UI and navigation for creating projects, scripts, storyboards, timelines, reusable elements, audio, retakes, and export. These screens are currently a UI prototype; they are not yet fully connected to production media services.

## Backend foundation
See [backend/README.md](backend/README.md). The Node.js server provides a health endpoint and a validated generation-request contract. Provider-specific generation, job polling, storage, and signed downloads still need to be implemented after a video provider/model and hosting are selected.

## Security
Keep provider API keys only in backend-host environment secrets. Never put keys in the Android app, APK, GitHub source, or chat. A parent or guardian should manage any paid provider account and billing.
