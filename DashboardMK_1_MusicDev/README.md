# DashboardMK_1 — Music Development Build

This is an **independent Android application** branched from the verified Step 4 fuel build. It preserves the original dashboard, GPS, widget editor, Room fuel data and settings code, then adds the next roadmap step: local music playback.

## Version separation
- Version: `0.7.0-music`
- Application ID: `com.mk.dashboardmk1.musicdev`
- Original stable app ID remains `com.mk.dashboardmk1` and can stay installed alongside this development build.
- The two apps have separate Android app sandboxes and separate Room/DataStore files. No data migration or overwrite of the stable app is performed.

## Music step included
- Local audio library via MediaStore.
- Runtime audio permission: `READ_MEDIA_AUDIO` on Android 13+, legacy storage permission on Android 12 and below.
- Media3 ExoPlayer in a `MediaSessionService`, with media notification/session integration, audio focus handling and pause-on-headphone-disconnect behaviour.
- Queue playback, previous/next, play/pause, seek and volume.
- Music tab with now-playing card and scrollable local library.
- Six widget types in the widget editor: compact player, expanded player, album-art player, controls, track information and scrollable library.

## Open and run
1. Extract this ZIP.
2. Open the `DashboardMK_1` folder in Android Studio.
3. Allow Gradle sync; the new Media3 artifacts require internet access on the first sync.
4. Run the `app` configuration on your phone. It installs as a separate app named **DashboardMK_1 Music Dev**.
5. Open MUSIC and grant audio access. Tap a song to start playback.
6. In RIDE, open the dashboard editor and add widgets from the **Music** category.

## Running tests
Use Android Studio's Gradle tool window and run `app > Tasks > verification > test`, or run the equivalent Gradle task from a terminal if your environment has a Gradle wrapper configured. This supplied archive, like the Step 4 archive, does not include the Gradle wrapper scripts/JAR.

## Important validation note
The authoring environment did not have Android SDK/Gradle or Maven access, so this delivery has been statically reviewed but **not compiled or run here**. Please run the unit-test task from Android Studio and build/install from Android Studio. Confirm music playback, lock-screen/notification controls and background playback on the device.

## Baseline preservation
This is cumulative from the supplied `DashboardMK_1_step4_fuel_widgets.zip`. Existing Room schema/version and fuel records are unchanged; no database migration was added.


## Version 0.7.1-refinement

- Keeps the same application ID as 0.7.0-music so this build updates the existing Music Dev installation rather than creating another app.
- Adds fixed Landscape/Portrait orientation preference; Fuel is always portrait.
- Removes the Ride screen's competing sensor-landscape orientation override.
- Removes the 30-track cap from the Music Library widget.
- Adds persistent Android folder selection for music sources and current-track highlighting.
- Moves the analogue speedometer zero to 6 o'clock and redesigns the integrated E/F fuel sub-dial.
- Changes fuel bar colour states to green / amber / red.
- Leaves GPS speed filtering and correction unchanged.

Build and install over the existing 0.7.0 Music Dev app using the same signing key. Back up important odometer/fuel information before testing any new build.
