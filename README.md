# FlameMC — Android starter

Neon gaming-style Android app starter built with Kotlin and Jetpack Compose.

## Build the Android APK
A GitHub Actions workflow builds a debug APK whenever code is pushed to `main`.
Open **Actions → Build FlameMC APK**, wait for the run to finish, then download the `FlameMC-debug-apk` artifact.

## Current status
This is an early UI prototype. It includes a prompt field, text-to-video/image-to-video mode selection, duration selection, and a projects placeholder. It does **not** yet generate videos, accept image uploads, edit a storyboard/timeline, play generated clips, or download generated videos.

A secure backend and a video-generation provider/API must be selected and connected before generation can work. Keep provider API keys in server-side environment secrets; never place them in the Android app or commit them to Git.
