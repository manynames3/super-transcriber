# Super Transcriber Android

Native Kotlin client for the existing Super Transcriber API. The app uses Jetpack Compose for the UI, Cognito's public app-client APIs for authentication, and the same presigned S3 plus asynchronous Amazon Transcribe pipeline as the web client.

## Features

- Sign in, register, and confirm a Cognito email with a 6-digit code
- Keep Cognito tokens in memory only; process death requires signing in again
- Pick MP3 or M4A files with the Android document picker
- Validate extension, file header, 200 MB size limit, and duration before upload
- Stream the selected file directly to the presigned S3 URL with progress reporting
- Start and monitor asynchronous transcription jobs with 3-to-30-second backoff
- Retry failed jobs without uploading the audio again
- Copy transcripts and save formatted `.txt` or raw `.json` exports
- Use the same per-user job history and soft-delete behavior as the web app

## Configuration

The Android build reads these values from `android/local.properties` or equivalent environment variables. `local.properties` is ignored by Git.

```properties
superTranscriber.apiBaseUrl=https://your-api-id.execute-api.us-east-1.amazonaws.com
superTranscriber.awsRegion=us-east-1
superTranscriber.cognitoClientId=your-cognito-app-client-id
```

The values come from Terraform:

```bash
cd terraform
terraform output -raw api_base_url
terraform output -raw aws_region
terraform output -raw cognito_client_id
```

The Android client does not need the Cognito user-pool ID because the existing custom auth flow calls the regional Cognito Identity Provider endpoint with the app-client ID.

## Build

Prerequisites:

- Android Studio or an Android SDK with platform 36 and build tools 36.0.0
- JDK 17
- A connected Android device or emulator for installation

From this directory:

```bash
./gradlew testDebugUnitTest assembleDebug
```

Install the debug APK on a connected device:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Android Studio can open the `android/` directory directly. If configuration is missing, the app reports the exact `SUPER_TRANSCRIBER_*` values required instead of silently using a different backend.

## API and security boundary

This is a second client, not a second backend. The app sends the Cognito access token as `Authorization: Bearer` to API Gateway, refreshes once after a `401`, and clears the in-memory session if refresh fails. Audio bytes do not pass through the Android app's backend or a new proxy: the app uploads them directly to the short-lived S3 URL returned by `POST /upload-url`.

Native Android requests are not subject to browser CORS, but they still use the same API Gateway JWT authorizer, S3 ownership validation, DynamoDB job ownership, and AWS lifecycle retention controls.

## Scope

The current branch provides a complete debug-build client for the deployed low-traffic service. Play Store signing, release keystore management, crash reporting, and offline job caching are intentionally separate release concerns and are not required to run the app against the existing backend.

©2026 SUPREME AI VENTURES LLC
