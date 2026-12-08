# DashboardMK_1 continuation — Step 5.1 refinement

## Release identity
- Parent baseline: supplied Step 5 Music project (`0.7.0-music`).
- This is an in-place update of the existing Step 5 development installation.
- Application ID remains `com.mk.dashboardmk1.musicdev` (unchanged).
- Version is `0.7.1-refinement`, versionCode 2.
- The stable Step 4 application (`com.mk.dashboardmk1`) remains separate and untouched.
- Room remains at database version 2. No migration or schema change was needed.

## Refinements
- Fixed orientation preference in Settings: Landscape default or Portrait; no sensor/auto-rotate mode. Fuel route always forces portrait. Ride screen no longer overrides the app-level setting with sensor-landscape orientation.
- GPS speed correction and filtering are unchanged.
- Music library widget no longer truncates to 30 tracks.
- Music source folders can be selected using Android's Storage Access Framework folder picker. Multiple selected folders are persisted in DataStore. Selecting folders filters MediaStore results by relative path; with no folders selected, the existing `IS_MUSIC` filter is retained.
- Music library screen and widget highlight the current Media3 media item. A shared refresh signal updates the widget after permission grant/manual refresh.
- Analogue speedometer uses a fixed 0–200 km/h scale, with zero at 6 o'clock and the upper endpoint at approximately 2 o'clock. Integrated E/F sub-gauge uses a bounded 0–100% needle sweep and clearer markings.
- Fuel bar uses green for normal, amber for low, and red for critical fuel.

## Device test checklist
1. Open in Android Studio, sync Gradle and run `./gradlew test` (if wrapper scripts are present; otherwise use Android Studio's Gradle test task).
2. Install over the existing `com.mk.dashboardmk1.musicdev` app using the same signing key. Do not uninstall first unless app data has been backed up.
3. In Settings, switch between Landscape and Portrait; verify it stays fixed despite auto-rotate and phone tilt.
4. Open Fuel; verify it is portrait. Leave Fuel and verify the selected orientation is restored.
5. Grant audio permission, add one or more folders (e.g. Internal Storage/Download/Songs), refresh and verify all eligible songs in those folders appear.
6. Verify voice/call recordings outside selected folders are excluded; test subfolders and multiple folder sources.
7. Add the Music Library widget, play different tracks, and verify the current track highlight follows playback. Verify libraries larger than 30 tracks are not truncated.
8. Verify analogue gauge zero at 6 o'clock, 200 at the upper-right endpoint, E/F labels and fuel needle bounds.
9. Verify fuel bar green/amber/red transitions.
10. Recheck background playback, notification controls and the existing Step 4 fuel/odometer records.

## Verification limitation
No Android SDK or Gradle build environment is available in the authoring sandbox. XML validation and Kotlin parser-level syntax checks were performed, but a real Android Gradle build and device tests must still be completed in Android Studio.
