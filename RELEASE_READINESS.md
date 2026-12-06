# Release readiness — 6 December 2026

**Status: not ready for Google Play production submission.** The release bundle is unsigned, the public privacy-policy URL and Play Console setup have not been verified, and the current build needs real-device testing. Google Play review may impose further requirements.

## Verified locally

- The app ID is `com.offline.coders.dynamic.island`, with minSdk 26, targetSdk 36, versionCode 1 and versionName 0.1. Package-name availability in Play Console is unverified.
- A clean debug build, release bundle and release lint task succeeded. Release lint reported zero errors and 12 warnings. The Gradle unit-test task completed, but the current tests are standalone Java programs rather than JUnit tests; running both programs directly passed.
- `jarsigner -verify` reported that the release bundle was unsigned. Do not upload it as a signed release.
- On an Android API 37 emulator, the installed-app disclosure appeared before the app list. With overlay and notification access enabled for testing, a synthetic ongoing activity produced the compact island and user-opened sheet, and removal dismissed them. The in-app timer opened its sheet and changed to paused with a Resume control. The charging preview was visually checked on the previous build; a new physical-charger test remains outstanding. The simulated activity is not a test of Swiggy, Maps, or another actual app's notification.
- The main manifest does not declare INTERNET. The in-app privacy policy describes notification, media, battery and installed-app access and the support address. An in-app disclosure precedes the notification-access settings screen. Local-only processing is based on the current code and manifest; reassess after adding any SDK or network feature.

## Changes made during this audit

- Added a disclosure and explicit continue action before listing installed apps.
- Refresh displayed notification data when returning to the app or when notification access disconnects, and clear transient notification content during refresh.

## Outstanding work

1. Test the latest build on representative physical phones, including the user's camera-cutout device and different Android versions. Check camera positioning, touch, animation, accessibility and large text, rotation, process death, restart, low-memory and battery restrictions, denied/revoked permissions, and simultaneous activities. Test actual Swiggy, Maps and music-app notifications and controls. Notification-based integrations depend on what each source exposes.
2. Decide how to handle timer reliability: the current one-minute test timer exists only in service memory and is lost when the process or service stops. It is not a dependable alarm. The service also does not restart automatically after reboot.
3. Sign the AAB with an appropriate upload key and use Play App Signing. The Gradle release signing configuration accepts the four `ISLAND_UPLOAD_*` environment variables described in README.md. Protect the key and passwords; do not put them in source control.
4. Publish the privacy policy at a public, globally accessible web URL and supply that URL in Play Console. The bundled HTML alone is not a public URL.
5. Complete Play Console setup and review the final build's Data safety answers, content rating, target audience, app access instructions, and special-use foreground-service declaration and demonstration. Google reviews the service use and policy compliance.
6. Finalize the Play icon, feature graphic, screenshots and store listing. `play-assets` contains a draft feature graphic, listing copy, icon and emulator screenshots; they need final visual review against the release build. Confirm ownership of `offlinecoders@gmail.com` and availability of the package ID.
7. Check the account's production-access requirements. Certain newer personal developer accounts must run a qualifying closed test before applying for production access.
8. Review the requested app name before release. Apple lists Dynamic Island as a trademark, and Google Play prohibits titles that mislead users about affiliation. The impact depends on the relevant jurisdiction and use; seek trademark advice or choose a distinctive name before submission.

## References

- [Target API level requirements](https://support.google.com/googleplay/android-developer/answer/11926878)
- [Prepare your app for review](https://support.google.com/googleplay/android-developer/answer/9859455)
- [Foreground-service requirements](https://support.google.com/googleplay/android-developer/answer/13392821)
- [Personal account testing requirements](https://support.google.com/googleplay/android-developer/answer/14151465)
- [Apple trademark list](https://www.apple.com/legal/intellectual-property/trademark/appletmlist.html)
- [Google Play impersonation policy](https://support.google.com/googleplay/android-developer/answer/9888374)
