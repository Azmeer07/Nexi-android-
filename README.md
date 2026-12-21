# NEXI — Android Productivity Application

Course project for Mobile Application Development (MAD), Section S — The University of Lahore.
Kotlin + XML layouts, **Firebase Authentication** and **Cloud Firestore**.

## Before you build

Read **FIREBASE_SETUP.md** first. You need to create a Firebase project and drop
`google-services.json` into `app/` — the build will not succeed without it.

## How to run

1. Do everything in `FIREBASE_SETUP.md` (about five minutes).
2. Open Android Studio → **File → Open** → select this `Nexi` folder.
3. Let Gradle sync. Install **Android SDK 34** if it asks.
4. Pick an emulator (Pixel, API 24+) or a connected phone, then press **Run ▶**.

The emulator needs an internet connection — all data goes to Firebase.

## What's implemented

| Doc feature | Where |
|---|---|
| User Authentication | `LoginActivity`, `RegisterActivity` — Firebase Auth email/password |
| Home Dashboard | `MainActivity` — greeting, 4 live summary tiles, shortcuts |
| Task Manager | `TasksActivity` — add / edit / complete / delete, due date picker, priority |
| Smart Notes | `NotesActivity` — create / open / edit / delete |
| Focus Mode | `FocusActivity` — 5/15/25 min countdown, start, pause, resume, stop, records sessions |
| Profile & Activity | `ProfileActivity` — account details, five activity totals, log out |

## Firebase design

**Authentication** — Firebase Authentication, email and password. The app never sees,
sends or stores a password itself, which satisfies the security note in section 7 of
the documentation.

**Cloud Firestore** — four collections, matching the database design table:

| Collection | Fields |
|---|---|
| `users/{uid}` | name, email, createdAt |
| `tasks/{autoId}` | userId, title, description, dueDate, priority, isDone, createdAt |
| `notes/{autoId}` | userId, title, content, createdAt, updatedAt |
| `focus_sessions/{autoId}` | userId, durationMinutes, startTime, endTime, completed |

Every query filters on `userId`, and `firestore.rules` enforces the same restriction
on the server — so even a modified app could not read another account's records.

Sorting is done on the device rather than in the query. A Firestore query that filters
*and* orders needs a composite index to be built first; sorting locally means the app
works the moment Firestore is switched on.

## Project structure

```
Nexi/
├── FIREBASE_SETUP.md       ← start here
├── firestore.rules         ← paste into Firebase Console
└── app/
    ├── google-services.json   ← YOU ADD THIS (step 3 of the setup)
    └── src/main/java/com/nexi/app/
        ├── data/
        │   ├── Models.kt           User, Task, Note, FocusSession, ActivityStats
        │   └── FirebaseRepo.kt     every Firebase Auth + Firestore call
        └── ui/
            ├── SplashActivity.kt
            ├── LoginActivity.kt
            ├── RegisterActivity.kt
            ├── MainActivity.kt     Home dashboard
            ├── TasksActivity.kt    + TaskAdapter.kt
            ├── NotesActivity.kt    + NoteAdapter.kt
            ├── FocusActivity.kt
            └── ProfileActivity.kt
```

## Taking the six screenshots for section 9

1. Sign up with a test account → **Screenshot 1** (Login / Registration).
2. Add 3–4 tasks, 2 notes and complete one 5-minute focus session so the numbers aren't zeros.
3. Home → **Screenshot 2**. Tasks → **Screenshot 3**. Notes → **Screenshot 4**.
4. Focus Mode mid-countdown → **Screenshot 5**. Profile → **Screenshot 6**.

In the emulator, the camera icon in the right-hand toolbar saves a screenshot.

Worth adding as a bonus: a screenshot of the Firestore **Data** tab showing your
documents, which proves the backend connection for objective 7.
