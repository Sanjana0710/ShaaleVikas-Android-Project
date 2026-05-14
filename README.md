# Shaale-Vikas Android App

Native Android Studio project for a school repair needs dashboard.

## Features

- Login and signup with Firebase Authentication.
- Signup fields: name, Gmail, password, confirm password.
- Password validation: minimum 6 characters, 1 capital letter, 1 number, and 1 special character.
- Gmail validation: lowercase address ending with `@gmail.com`.
- Eye icon to view/hide password fields.
- Forgot password sends a Firebase reset email and opens the mail app.
- Users must sign up before login. Existing Firebase Auth users can login anytime.
- App returns to login on fresh app start for demo safety.
- Needs dashboard with card views, progress bars, cost estimate, collected amount, donor hall of fame, and impact photos.
- Signup can create an Admin or User account.
- Admin can add, edit, and delete needs, upload old/before photos, and upload new/after photos.
- User can pledge to any need with name, optional short reason, required amount display, amount paying, and optional donation image.
- User donation images appear as new/after impact photos.
- Amount required in the pledge form shows the remaining amount: cost estimate minus already pledged amount.
- When a need reaches 100%, the user button changes to **Amount Collected** and cannot be pledged again.
- Image picker saves compressed need photos, old/before photos, and new/after photos in Firestore.
- Firestore snapshot listener updates collection status instantly across devices.

## Open In Android Studio

1. Open Android Studio.
2. Choose **File > Open**.
3. Select this folder:
   `C:\Users\91866\Documents\Codex\2026-05-13\files-mentioned-by-the-user-screenshot`
4. Let Gradle sync.
5. Add your Firebase `google-services.json` file inside:
   `app/google-services.json`

## Admin / Headmaster Login

When a user signs up, the app creates this Firestore document:

`users/{uid}`

```json
{
  "name": "User Name",
  "email": "user@gmail.com",
  "role": "donor"
}
```

To make the headmaster/admin able to edit the dashboard and upload images:

1. Open Firebase Console.
2. Go to **Firestore Database > users**.
3. Open the signed-up user's document.
4. Change:

```json
"role": "admin"
```

You can also use:

```json
"role": "headmaster"
```

Then log out and log in again.

## Firebase Collections

### users

Stores user profile and role.

### needs

Each repair item is stored like this:

```json
{
  "title": "Toilet Repair",
  "description": "Repair broken doors and water line.",
  "costEstimate": 20000,
  "amountCollected": 12000,
  "donors": "Ravi, Meena, Class of 2012",
  "needImageBase64": "compressed image text",
  "beforeImageBase64": "compressed image text",
  "afterImageBase64": "compressed image text",
  "createdAt": "server timestamp"
}
```

### pledges

Stores user donations. Hall of Fame reads this collection and sorts by highest amount.

```json
{
  "needId": "related need document id",
  "needTitle": "Library Benches",
  "donorName": "Amrutha",
  "headline": "For better learning",
  "amount": 30000,
  "donationImageBase64": "optional compressed image text",
  "createdAt": "server timestamp"
}
```

## Firestore Setup Step By Step

1. Open [Firebase Console](https://console.firebase.google.com/).
2. Select your project: `Shaale-Vikas`.
3. Click **Firestore Database** from the left menu.
4. Click **Create database**.
5. Choose **Start in test mode** for student/demo use.
6. Select a nearby location.
7. Click **Enable**.
8. Open the **Rules** tab.
9. Copy the rules from [firestore.rules](firestore.rules).
10. Paste them into Firebase Rules editor.
11. Click **Publish**.

## Firestore Data Used By This App

### `users`

Created automatically after signup.

- `name`: name from signup page
- `email`: registered Gmail
- `role`: `admin` or `user`

### `needs`

Created by Admin from the app.

- `title`: need title
- `description`: need description
- `costEstimate`: total estimated cost
- `amountCollected`: total pledged amount
- `beforeImageBase64`: old/before photo
- `afterImageBase64`: new/after impact photo
- `createdAt`: timestamp

### `pledges`

Created by User from the app.

- `donorName`: donor name
- `headline`: optional reason
- `amount`: amount paying
- `needId`: linked need
- `needTitle`: linked need title
- `donationImageBase64`: optional donation image
- `createdAt`: timestamp

## Admin Flow

1. Signup and choose **Admin**.
2. Login.
3. On **Needs**, tap **Add School Need**.
4. Enter need title, description, and cost estimate.
5. Upload **Old Photo** and/or **New Photo**.
6. Tap **Save**.
7. To update later, tap **Edit** on a need.
8. To delete, tap **Delete** on a need.
9. On **Impact**, Admin can also upload a new/after photo.

## User Flow

1. Signup and choose **User**.
2. Login.
3. On **Needs**, tap **Pledge to Help**.
4. The app shows the remaining amount required from the Admin cost estimate minus previous pledges.
5. Enter name, optional reason, amount paying, and optional donating image.
6. Submit.
7. Hall of Fame updates automatically with highest donor on top.
8. If a donating image is uploaded, it appears under **New Photos** in Impact.
9. After 100% collection, the pledge button becomes **Amount Collected**.

## Image Upload Flow

### Admin

1. Open **Needs**.
2. Tap **Add School Need** or **Edit**.
3. Tap **Upload Old Photo** for the before image.
4. Tap **Upload New Photo** for the after image.
5. Tap **Save**.

### User

1. Open **Needs**.
2. Tap **Pledge to Help**.
3. Tap **Upload donating image (optional)**.
4. Submit the pledge.
5. The image is shown as a **New Photo** in Impact.

## Performance Notes

- Images are compressed before saving to Firestore.
- New uploads use smaller images so the emulator runs faster.
- If old uploaded images were large and the app feels slow, delete those old `needs` documents and upload images again with this updated version.

## Important Image Upload Notes

- Need photos, before photos, and after photos are selected using the Android image picker.
- Images are compressed and saved directly in Firestore, so Firebase Storage billing is not required.
- After choosing images in the admin dialog, press **Save** so the image data is written to Firestore.

## Build Note

This folder does not include your private `google-services.json`. Download it from Firebase and place it in `app/google-services.json`.
