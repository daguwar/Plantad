# Plantad

An Android app that reminds you to water your household plants. Watering schedules
adapt automatically to the **current season** and the **window direction** of each
plant (a south-facing window dries soil faster than a north-facing one). It also
tracks **repotting** dates and can fetch **care instructions** for a plant species
from an online plant database (cached locally afterwards).

## Features

- Per-plant watering interval, adjusted by season (meteorological, northern hemisphere)
  and window direction (N/NE/E/SE/S/SW/W/NW sun exposure factor)
- Repotting tracker: last repotted date + interval, with due reminders
- Care instructions fetched from the [Perenual](https://perenual.com) plant API and
  cached in the local database
- Daily background check (WorkManager) with a notification when plants are due
- Local-first storage (Room/SQLite); backup/import as an open **JSON** file via a
  user-chosen folder (Storage Access Framework) or the share sheet
- Camera photo per plant with retake; photos are downscaled to max 1080 px JPEG
  (screen display only) and stored in app-private storage; folder backups include
  the photos in a `photos/` subfolder

## Tech stack

- Kotlin, Jetpack Compose (Material 3), Navigation Compose
- Room for local persistence, WorkManager for reminders
- No analytics, no tracking; all data stays on the device unless you export it

## Setup

1. Clone the repository and open it in Android Studio (or build with Gradle 8.9+,
   e.g. `gradle assembleDebug` after running `gradle wrapper` once to generate the wrapper).
2. Create a free API key at <https://perenual.com> and add it to a
   `local.properties` file in the repo root (this file is git-ignored):

   ```
   PERENUAL_API_KEY=your_key_here
   ```

   Without a key the app still works; care-instruction fetching is simply disabled.
3. Run the `app` configuration on an Android device or emulator (minSdk 26).

## Data & backup

All data is stored locally in a Room database in an open, exportable JSON format.

- **Folder backup (recommended):** on the Backup screen, choose a folder once via the
  system document picker — it can be a folder inside Google Drive, OneDrive, Dropbox,
  or local storage. The app remembers the folder and saves timestamped JSON backups
  there; **Restore latest** reloads the most recent backup from that folder. No
  sign-in or app registration needed; the cloud provider's own app handles syncing.
- **Share sheet:** **Export backup (share sheet)** sends the JSON file to any app.
  **Import backup (pick file)** restores plants from a chosen file.

## Roadmap

- iOS version

## Testing

- Unit tests (JVM): `./gradlew testDebugUnitTest`
- Instrumented tests (need an emulator or device with KVM/USB debugging):
  `./gradlew connectedDebugAndroidTest` — covers the Room DAO
  (`PlantDaoTest`) and the add-plant UI flow (`PlantListUiTest`)
