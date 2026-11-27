# My AI - Android Studio starter

A Kotlin + Jetpack Compose Android app prototype for creating customizable AI personalities.

## Included
- Home page with saved personality profiles
- **Create Anyone** text-to-personality starter generator
- Personality controls: humor, sarcasm, intelligence style, friendliness, attitude
- Accent/speech style and custom instructions fields
- Save personalities locally using SharedPreferences
- Demo chat UI that responds with personality-themed offline placeholder messages
- Prompt builder (`PersonalityEngine.buildSystemPrompt`) ready to pass to an AI backend

## Open
1. Unzip the project.
2. Open the `MyAIAndroid` folder in Android Studio.
3. Let Gradle sync (internet required to download Android/Compose dependencies).
4. Run on an Android device or emulator (min Android 8.0 / API 26).

## Important
This starter has **demo/offline responses**, not a live AI model. To enable real AI, add a secure backend service and call it from the app. Do not put private model API keys in the Android source or APK. The personality prompt builder is already in the project.

## Project settings
- Package: `com.example.myai`
- Kotlin
- Jetpack Compose / Material 3
- Min SDK 26 / target SDK 35
