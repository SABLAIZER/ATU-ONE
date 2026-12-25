# ATU ONE — Web Management System

This folder contains the standalone **Firebase-hosted Web Management System** for ATU ONE. It keeps all admin and lecturer controls completely outside the student Android app while connecting securely to the exact same Firestore database (`ai-studio-android-atuone-94997345-640a-497e-aab1-6431a038fb4e`).

## What Admins & Lecturers Can Manage
- **Access Control (Admin):** Grant, pause, edit, or revoke **Lecturers** (`/lecturers`) and **Verified Sellers** (`/sellers`).
- **Student Support (Admin):** Search all **Students** (`/users`), inspect account/fees/wallet summaries (read-only), copy a student's UID to grant staff access, and reply to/resolve **Support Tickets** (`/support_tickets`) submitted straight from the Android app.
- **Push Alerts & Broadcasts:** Send real FCM notifications via the existing `sendCampusPushAlert` Cloud Function. Admins can broadcast to `ALL` students or a specific `CLASS`; active lecturers can broadcast to `CLASS` only.
- **App Content Control (Admin):** Manage **Announcements**, **Campus Map Pins** (including `hardToFind`, floor/wing, landmark hints, and photo URLs), **Live Classes**, **Hostels**, and **E-Library Books** in real time.

## Auto-Deploy via GitHub (No Commands Needed)
This project includes `.github/workflows/deploy-web-admin.yml` and `.firebaserc` preconfigured for project `gen-lang-client-0611988141`.

1. **Push this project to GitHub** from the AI Studio Settings menu.
2. In **Firebase Console → Project Settings → Service accounts**, click **Generate new private key** to download the JSON file. *(Do not commit this file to GitHub.)*
3. In your GitHub repo, open **Settings → Secrets and variables → Actions → New repository secret**:
   - Name: `FIREBASE_SERVICE_ACCOUNT`
   - Secret: paste the entire contents of the downloaded JSON file, then save.
4. Open the **Actions** tab in GitHub, select **Deploy ATU ONE Web Admin Portal**, and click **Run workflow**. Every future push touching `web-admin/` or `firebase.json` deploys automatically.
5. Open your live portal at **`https://gen-lang-client-0611988141.web.app`** and click **Sign in with Google** with `sablaizer@gmail.com`.

## Alternative: Deploy from a Computer (CLI)
From the project root:

```bash
firebase deploy --only hosting
```

Firebase Hosting automatically serves `/__/firebase/init.json` on your live `https://gen-lang-client-0611988141.web.app` link — no API keys are hardcoded in source files. *(If the page asks for a Firebase Web Config JSON, make sure you have added at least one Web App under Firebase Console → Project Settings → Your apps.)*

## Granting Secondary Admin Access
For maximum safety, secondary admins cannot be added from the client app or website. Add their Firebase Auth UID as a document ID under `/admins/{uid}` in the Firebase Console (`Firestore -> ai-studio-android-atuone-94997345-640a-497e-aab1-6431a038fb4e -> admins`).

## Authorized Domains Check
In **Firebase Console -> Authentication -> Settings -> Authorized domains**, ensure `gen-lang-client-0611988141.web.app` (or your custom domain) is listed so Google Sign-In works seamlessly.
