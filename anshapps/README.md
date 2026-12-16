# AnshApps — Download & Build All 4 AnshEats APKs

AI Studio's web Code Explorer and ZIP download filter out large binary `.apk` files (~68 MB each), which is why `src/` appears empty in the browser even after the server builds the APKs.

Use either option below to download or generate all 4 side-by-side installable `.apk` files:

| App | Package Name | Output APK |
|---|---|---|
| AnshEats | `com.ansheats` | `AnshEats-Customer.apk` |
| AnshEats Partner | `com.ansheats.partner` | `AnshEats-Partner.apk` |
| AnshEats Delivery Partner | `com.ansheats.delivery` | `AnshEats-Delivery.apk` |
| AnshEats Admin | `com.ansheatsadmin` | `AnshEats-Admin.apk` |

## Option 1: Direct Phone Download via GitHub (No PC Setup Needed)
1. Use AI Studio's **GitHub** integration to push this project to GitHub.
2. AI Studio excludes `app/google-services.json` from GitHub pushes for security. Copy the contents of `app/google-services.json` from AI Studio and save it in your GitHub repo under **Settings -> Secrets and variables -> Actions -> New repository secret** with name `GOOGLE_SERVICES_JSON` (and optionally `DEBUG_KEYSTORE_BASE64` from `debug.keystore.base64`).
3. Go to **Actions -> Build AnshApps APKs -> Run workflow**.
4. Open **Releases -> `AnshApps - 4 Standalone APKs`** (or **Actions -> `AnshApps-4-APKs`**) on your phone and download all 4 `.apk` files directly.

## Option 2: Build Locally in One Step (Windows / Mac / Linux)
1. Download/extract the project ZIP from AI Studio.
2. Run:
   - **Windows:** Double-click `anshapps\build_anshapps.bat`
   - **Mac / Linux:** Run `bash anshapps/build_anshapps.sh`
   - **Any OS (Gradle):** `./gradlew buildAnshApps`
3. All 4 `.apk` files will be created inside both `anshapps/` and `src/`.
