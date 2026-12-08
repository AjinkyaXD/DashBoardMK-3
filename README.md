# RoadSync

### Turn your Android smartphone into a smart vehicle dashboard.

RoadSync is a customizable Android-based digital vehicle dashboard designed to bring essential driving information, vehicle monitoring, and entertainment into a single interface.

Combining GPS-based speed tracking, fuel analytics, trip monitoring, interactive dashboard widgets, and local music playback, RoadSync transforms an everyday Android smartphone into a personalized digital instrument cluster.

---

## Features

### 🚗 Smart Driving Dashboard
- GPS-based speed tracking and display.
- Customizable dashboard layout.
- Interactive widgets and dashboard editor.
- Portrait and landscape orientation preferences.
- Analogue speedometer interface.

### ⛽ Fuel Monitoring
- Digital fuel-level monitoring.
- Fuel gauge with Empty (E) and Full (F) indicators.
- Visual fuel status using green, amber, and red states.
- Persistent fuel records using Room database.

### 📍 GPS & Trip Monitoring
- GPS-based speed measurement.
- Speed filtering and correction.
- Driving information presented through the dashboard.

### 🎵 Local Music Player
- Scan and access locally stored audio files.
- Music library powered by Android MediaStore.
- Background playback using Android Media3 ExoPlayer.
- Playback controls: Play, Pause, Previous and Next.
- Track seeking and volume control.
- Queue-based playback.
- Media notification and session integration.
- Audio focus management.
- Pause playback when headphones are disconnected.

### 🧩 Customizable Music Widgets

The dashboard editor supports six music widget types:

| Widget | Description |
|---|---|
| Compact Player | Minimal playback interface |
| Expanded Player | Extended music controls |
| Album Art Player | Displays track artwork |
| Music Controls | Dedicated playback controls |
| Track Information | Displays current track details |
| Music Library | Scrollable local music collection |

---

## Technology Stack

| Technology | Purpose |
|---|---|
| Android | Application platform |
| Kotlin | Application development |
| Room Database | Persistent local fuel data |
| DataStore | Application settings |
| Android MediaStore | Local audio discovery |
| Android Media3 | Music playback |
| ExoPlayer | Audio playback engine |
| MediaSessionService | Background playback and media controls |
| GPS / Location APIs | Speed tracking |

---

## Application Architecture

RoadSync uses Android's native components to handle dashboard functionality, persistent application data, location tracking, and background audio playback.

### Music Playback Flow

\`\`\`text
        Android MediaStore
                |
                v
         Local Music Library
                |
                v
          Music Player
                |
          Media3 ExoPlayer
                |
                v
         MediaSessionService
                |
       +--------+--------+
       |                 |
       v                 v
  Music Dashboard   Media Notification
       |
       v
  Custom Music Widgets
\`\`\`

### Local Data Management

- Room database stores fuel-related records.
- DataStore maintains application settings.
- Android's separate application sandbox isolates the development build from the original stable application.

---

## Getting Started

### Prerequisites

- Android Studio.
- A compatible Android device or emulator.
- Android SDK and required build tools.
- Internet access for the initial Gradle dependency synchronization.

### Installation

1. Clone the repository:

   \`\`\`bash
   git clone https://github.com/AjinkyaXD/DashBoardMK-3.git
   \`\`\`

2. Open the cloned project in Android Studio.

3. Navigate to the `DashboardMK_1_MusicDev` project directory.

4. Allow Android Studio to synchronize Gradle dependencies.

5. Select the `app` run configuration.

6. Connect an Android device or start an emulator.

7. Build and run the application.

8. Open the **MUSIC** section and grant the required audio permissions.

9. Open the **RIDE** dashboard editor to add and customize music widgets.

**Note:** The supplied repository archive does not include the Gradle wrapper scripts or JAR. Use Android Studio's configured Gradle installation or configure a Gradle wrapper before running terminal-based Gradle commands.

---

## Android Permissions

The application requires appropriate Android permissions for its functionality.

| Permission | Purpose |
|---|---|
| Location permissions | GPS-based speed tracking |
| `READ_MEDIA_AUDIO` | Access local audio files on Android 13+ |
| Legacy storage permission | Audio access on Android 12 and below |

Permissions should be granted at runtime where required by the Android version.

---

## Development Status

**Current development build:** `0.7.1-refinement`

The project is under active development, with the following improvements included in the latest documented build:

- Landscape and portrait orientation preferences.
- Persistent music folder selection.
- Improved music library widget without the previous 30-track limit.
- Current-track highlighting.
- Refined analogue speedometer design.
- Redesigned fuel gauge.
- Improved fuel-level status indicators.

### Application Versioning

| Property | Value |
|---|---|
| Development version | 0.7.1-refinement |
| Previous music version | 0.7.0-music |
| Application ID | `com.mk.dashboardmk1.musicdev` |
| Stable application ID | `com.mk.dashboardmk1` |

The development build uses a separate application ID, allowing it to coexist with the original stable application without overwriting its application data.

---

## Testing & Validation

Before considering a build production-ready, validate:

- GPS speed accuracy and stability.
- Fuel data persistence.
- Dashboard widget functionality.
- Orientation changes.
- Local music library permissions.
- Background music playback.
- Lock-screen and notification controls.
- Audio focus and headphone disconnection handling.
- Compatibility across supported Android versions.

Build and device testing should be completed before distributing a release.

---

## Contributing

Contributions, suggestions, bug reports, and improvements are welcome.

To contribute:

1. Fork the repository.
2. Create a feature branch.
3. Implement your changes.
4. Test your changes on an Android device or emulator.
5. Submit a pull request describing your contribution.

Please keep changes focused and include relevant testing details when submitting pull requests.

---

## Contributors

RoadSync is developed collaboratively by contributors working on its Android application, dashboard functionality, and feature development.

- **Ajinkya** – Project creator and maintainer.
- **Rayan Rahman** – [@xt67](https://github.com/xt67) – Project collaboration and development.

---

## License

No license has currently been specified for this repository. Please contact the repository maintainer regarding usage and distribution permissions.

---

**RoadSync**  
*Your dashboard. Your drive. Your experience.*
