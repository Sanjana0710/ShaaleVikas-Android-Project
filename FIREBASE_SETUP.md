# Firebase Setup Steps

## 1. Create Firebase Project

1. Go to [Firebase Console](https://console.firebase.google.com/).
2. Click **Add project**.
3. Name it `ShaaleVikas`.
4. Create the project.

## 2. Register Android App

1. In Firebase project, click the Android icon.
2. Use this package name:
   `com.example.shaalevikas`
3. App nickname:
   `Shaale-Vikas`
4. Download `google-services.json`.
5. Put the file here:
   `app/google-services.json`

## 3. Enable Authentication

1. Go to **Authentication > Sign-in method**.
2. Enable **Email/Password**.
3. Save.

## 4. Enable Firestore

1. Go to **Firestore Database**.
2. Click **Create database**.
3. Start in test mode for development.
4. Choose your nearest region.

## 5. Firestore Rules For Student Demo

Use these rules while developing:

```txt
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    function signedIn() {
      return request.auth != null;
    }

    function isAdmin() {
      return signedIn()
        && exists(/databases/$(database)/documents/users/$(request.auth.uid))
        && get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role in ['admin', 'headmaster'];
    }

    match /users/{userId} {
      allow create: if signedIn() && request.auth.uid == userId;
      allow read: if signedIn();
      allow update: if request.auth.uid == userId || isAdmin();
    }

    match /needs/{needId} {
      allow read: if signedIn();
      allow create, update, delete: if isAdmin();
    }
  }
}
```

## 6. Make Admin Account

1. Run the app.
2. Sign up with a lowercase Gmail account.
3. In Firebase Console, open **Firestore Database > users**.
4. Open your user document.
5. Change `role` from `donor` to `admin`.
6. Log out and log in again.

## 7. Run

1. Open project in Android Studio.
2. Sync Gradle.
3. Connect Android phone or start emulator.
4. Click **Run**.
