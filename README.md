# Dynamic Island

An early Android prototype targeting API 36. Enable overlay permission, select always-visible or activity-only mode, then enable the island. The app attempts to detect a top display cutout; width, height, and position can be adjusted manually. Charging events expand the island briefly before it returns to the selected idle state. The service does not automatically restart after reboot.

The Activities section includes a one-minute test timer, experimental media-session detection, and previews for selected apps' notifications. Selected ongoing notifications are tracked until removed and shown as live activities; content is hidden by default and depends on what the source app exposes. Notification access is required for media and notification integration. Timer state currently lives in the service and is lost when the service is stopped or killed. This is not a replacement for a reliable alarm.

Build with JDK 17 and `./gradlew :app:assembleDebug`. Test on a physical device: overlay behavior, cutouts, and background restrictions vary by device. System bars can obscure the overlay or intercept taps near the camera. The foreground service uses Android's special-use category; distribution requires checking current Google Play policy and declaration requirements.

## Google Play release preparation

**Not ready for production submission.** The release application ID is `com.offline.coders.dynamic.island`. Confirm it is available in Play Console before creating the listing; changing it after upload creates a different app. The previous prototype used `com.example.islandhub`, so the release ID installs as a separate app and does not automatically carry over its settings. The current version is a prototype with known issues: notification-derived navigation and delivery updates are best effort, music and notifications require broader real-device tests, and the in-app timer is lost if the service stops. Do not represent these as guaranteed integrations or a reliable alarm.

`./gradlew :app:lintRelease :app:bundleRelease` builds and checks a release bundle. Without signing configuration the bundle is **unsigned** and cannot be uploaded. To use an existing upload key, set all four environment variables `ISLAND_UPLOAD_STORE` (keystore path), `ISLAND_UPLOAD_STORE_PASSWORD`, `ISLAND_UPLOAD_KEY_ALIAS`, and `ISLAND_UPLOAD_KEY_PASSWORD` in the build environment; do not commit or send credentials in chat. Then run the same bundle task. Keep the upload key and recovery details secure. New Play apps use Play App Signing.

Before submission:

- Confirm availability of the application ID, developer identity, support contact, app name and icon.
- Review [the privacy policy](app/src/main/assets/privacy_policy.html), publish the same text at a public, non-geofenced, non-PDF URL, and link that URL in Play Console. The policy is also shown inside the app. Update both copies together whenever data practices change.
- Review and complete the Data safety form based on the final build, SDKs and data flows. This version has no INTERNET permission and disables app backup; selected apps and settings are stored locally. Recheck these facts before submission.
- Declare the special-use foreground service in Play Console, describe why the user-enabled overlay needs it, and provide the requested demonstration. Approval is subject to Google Play review.
- Test music, timer, charging, notification privacy and third-party activity updates on representative devices and Android versions, including permissions denied/revoked, restarts, rotation and accessibility. Validate the pending Maps directions behavior with a real route; do not claim unverified integrations.
- Prepare real in-app screenshots, a Play icon, a feature graphic, content rating, app-access information, a support email, and accurate store text. Do not use personal notification content in screenshots.
- If the developer account is subject to the new personal-account testing rule, complete the required closed test and apply for production access.

Draft store copy (revise after testing):

- Title: Dynamic Island
- Short description: See selected activities and music controls at a glance.
- Description: Dynamic Island places a customizable activity display near your phone’s camera. Choose when it appears, adjust its fit, view charging and media activity, and select apps whose notifications can appear. Notification access is optional and is used for music and selected app updates. Availability and detail depend on the source app and device.
