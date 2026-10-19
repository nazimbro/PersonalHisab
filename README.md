# Personal Hisab (পার্সোনাল হিসাব)

Offline-first personal finance app. Kotlin, Jetpack Compose, Material 3, Room, DataStore, optional Firebase.

## Status
| Stage | Content | State |
|---|---|---|
| 1 | Gradle config, theme (violet/cyan), logo, launcher icon, bn/en strings | Written, NOT yet compiled |
| 2 | Room entities/DAOs, calculation engine, Money utils, unit tests | Written, NOT yet compiled or run |
| 3 | Dashboard, wallets, Add Transaction sheet, basic History list | Written, NOT yet compiled |
| 4-10 | History filters/edit/delete, reports, budgets, savings, settings, backup, Firebase | Not started |

## Build with GitHub (no Android Studio needed)
Push to GitHub; Actions > Build APK > latest run > Artifacts > PersonalHisab-debug-apk.

## Build (Android Studio)
1. Open this folder in Android Studio (Koala or newer, JDK 17). It creates the Gradle wrapper and syncs.
2. Run unit tests: `./gradlew :app:testDebugUnitTest`
3. Build APK: Build > Build Bundle(s) / APK(s) > Build APK(s)
   Output: `app/build/outputs/apk/debug/app-debug.apk`

Firebase is optional. Without `app/google-services.json` the app builds and runs fully offline.
Firebase setup instructions will be completed in Stage 9.

## Money rule
All amounts are `Long` poisha (1 taka = 100 poisha). No Float/Double for money.
