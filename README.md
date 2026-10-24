# Personal Hisab (পার্সোনাল হিসাব)

Offline-first personal finance app. Kotlin, Jetpack Compose, Material 3, Room, DataStore, optional Firebase.

## Status
| Stage | Content | State |
|---|---|---|
| 1 | Gradle config, theme (violet/cyan), logo, launcher icon, bn/en strings | Written, NOT yet compiled |
| 2 | Room entities/DAOs, calculation engine, Money utils, unit tests | Written, NOT yet compiled or run |
| 3 | Dashboard, wallets, Add Transaction sheet, basic History list | Written, NOT yet compiled |
| 4 | History: search, filters (type, period, wallet), edit, delete | Written, NOT yet compiled |
| 5 | Reports: monthly summary, category breakdown, 6-month trend | Written, NOT yet compiled |
| 6 | Budgets (overall + per category) and savings goals | Written, NOT yet compiled |
| 7 | Settings: language, theme, nickname; More tab | Written, NOT yet compiled |
| 8 | Backup / restore (JSON file, merge) | Written, NOT yet compiled |
| 9 | Firebase login (email + password) and cloud sync (Firestore) | Written, NOT yet compiled |

## Build with GitHub (no Android Studio needed)
Push to GitHub; Actions > Build APK > latest run > Artifacts > PersonalHisab-debug-apk.

## Build (Android Studio)
1. Open this folder in Android Studio (Koala or newer, JDK 17). It creates the Gradle wrapper and syncs.
2. Run unit tests: `./gradlew :app:testDebugUnitTest`
3. Build APK: Build > Build Bundle(s) / APK(s) > Build APK(s)
   Output: `app/build/outputs/apk/debug/app-debug.apk`

## Firebase login and cloud sync
Without `app/google-services.json` the app still builds and runs fully offline (it shows a notice instead of login).

Setup (one time):
1. https://console.firebase.google.com > Add project.
2. Project > Add app > Android. Package name must be exactly `com.personalhisab.app`. Download `google-services.json`.
3. Put the file at `app/google-services.json` and commit it. It is not a secret (it only identifies the project); access is protected by the rules below.
4. Build > Authentication > Get started > Sign-in method > enable **Email/Password**.
5. Build > Firestore Database > Create database (production mode), then **Rules** > paste and Publish:
```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{uid}/{document=**} {
      allow read, write: if request.auth != null && request.auth.uid == uid;
    }
  }
}
```

How sync works: Room on the phone is the source of truth (works offline). When signed in, changes are pushed/pulled
with Firestore under `users/{uid}`; the newer `updatedAt` wins. Deletions are synced as tombstones.
If a different account signs in on the same phone, the local data is cleared first (it lives in the cloud).

## Money rule
All amounts are `Long` poisha (1 taka = 100 poisha). No Float/Double for money.

## Screens
Bottom tabs: Home, History, Reports, Wallets, More (Budgets, Savings goals, Settings).
- Editing a transfer also updates its fee row; deleting a transfer deletes its fee. Deletions are synced to the cloud as tombstones.
- A savings goal that still holds money cannot be archived (take the money back first).
- Backup file = one JSON file (versioned). Restore MERGES: records already on the phone are kept, missing ones are added; a damaged file changes nothing.
