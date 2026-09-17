# Android Validation Evidence

The Android client is intentionally validated against the same deployed AWS API as the web client. Capture evidence locally or in CI without recording credentials, access tokens, private audio, or account identifiers.

## Build evidence

- `./gradlew testDebugUnitTest assembleDebug`
- `app/build/outputs/apk/debug/app-debug.apk` exists after a successful build
- Android CI shows both `testDebugUnitTest` and `assembleDebug` passing

## Device smoke test

1. Launch the app with `SUPER_TRANSCRIBER_API_BASE_URL`, `SUPER_TRANSCRIBER_AWS_REGION`, and `SUPER_TRANSCRIBER_COGNITO_CLIENT_ID` configured through `local.properties`.
2. Register or sign in through the custom Cognito form.
3. Select a short MP3 or M4A and capture the pre-upload duration/cost preview.
4. Capture the upload progress state and the job's `PENDING` or `IN_PROGRESS` state.
5. Capture the completed speaker-labeled transcript and the copy/save actions.
6. Capture a failed job, if available, and the retry-without-reupload action.

## AWS evidence

- API Gateway access log or Lambda log showing authenticated API requests, with tokens redacted
- S3 object key showing the user/job prefix, with the user identifier redacted
- DynamoDB record showing the job transition from `PENDING`/`IN_PROGRESS` to `COMPLETED`
- EventBridge rule target invocation for the completion Lambda
- Transcript object in the private transcript bucket
