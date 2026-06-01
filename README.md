# Receipt Claim Logger

Native Android expense logging app for the JCS Module 2 app development challenge.

## What the app does

- Captures receipt photos using the device camera.
- Saves each receipt with a timestamp captured at the point it is saved.
- Lets the user manually enter the amount to claim for each receipt.
- Shows every saved receipt with its image, amount, and timestamp.
- Displays a running total of all receipt amounts.
- Allows a receipt to be deleted, including its local photo file.

Receipt photos and metadata are stored in the app's private local storage. Do not commit real receipt images or classified/sensitive information to the repository.

## Tech stack

- Kotlin using Android Gradle Plugin built-in Kotlin support
- Native Android views
- Android Studio project with Gradle
- Local JSON file persistence
- Android `FileProvider` for full-size camera image capture

The Gradle files use Android Gradle Plugin 9.2.0, Gradle 9.4.1, `compileSdk` 36, and `targetSdk` 36.

## Run the app

1. Open this folder in Android Studio.
2. Let Android Studio sync the Gradle project.
3. Install Android SDK 36 if prompted.
4. Run the `app` configuration on an Android device or emulator with a camera.
5. Press `Add receipt`, take a photo, enter the claim amount, and check that the running total updates.

The compiled app does not need to be published to an app store for the assessment.

## Suggested evidence for submission

- Link to the GitHub repository after pushing this project.
- Screenshot of the main screen after adding one or more test receipts.
- Screenshot of the project open in Android Studio.
- Course completion certificate or screenshot, as required by the assessment page.
- Completed plagiarism declaration, in line with your scheme rules.
