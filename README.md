# EDUU — Native Android Education Platform

EDUU is a complete native Android application built with **Kotlin**, **Jetpack Compose**, **Material Design 3**, **Firebase Authentication**, and **Cloud Firestore** (designed around the zero-cost **Firebase Spark Plan**). Both **Student** and **Admin** dashboards live inside one Android APK (`edu.education.eduapp`).

---

## 1. Architecture & Zero-Cost Design

- **UI:** Jetpack Compose + Material 3 (English & Bengali typography via bundled `Plus Jakarta Sans` + `Hind Siliguri`).
- **State & Architecture:** MVVM + Repository Pattern + Kotlin Coroutines & Flow.
- **Database:** Cloud Firestore (default database for project `eduu-1f3b2`).
- **Firebase Initialization:** Programmatic via `FirebaseOptions.Builder()` and `FirebaseApp.initializeApp()` in `EduuFirebaseInitializer` — **no `google-services.json` and no Google Services Gradle plugin required**. Configure `FIREBASE_API_KEY` via the **Secrets panel in AI Studio** (`.env`) to connect at runtime.
- **Authentication:** Firebase Authentication with **Email & Password only** (registration, login, session persistence, and password reset email). Google Sign-In is completely removed.
  > **Firebase Console Setup:** Enable **Email/Password** in Firebase Console → Authentication → Sign-in method.
- **Local PDF Metadata:** Room (`DownloadedPdfEntity`) stores metadata for downloaded PDF files stored privately inside `filesDir/pdfs/` (no broad storage permissions required).
- **Zero-Cost Media Hosting:** No Firebase Storage, Cloud Functions, or paid APIs are used.
  - Course thumbnails & banners: HTTPS image URLs.
  - Video lessons: Official YouTube embedded player (`youtube-nocookie.com/embed/...`) — **no video downloading or stream extraction**.
  - PDF materials: Google Drive links (set sharing to *"Anyone with the link can view"*).

---

## 2. Initial Owner Account Setup (CRITICAL)

No user is ever granted admin rights automatically, and no client code can promote an account to `owner`.

1. Launch the EDUU app and register your first account using Email & Password.
2. Open **Profile** and tap the **Firebase UID** card to copy your UID.
3. Open **Firebase Console → Firestore Database** for project `eduu-1f3b2`.
4. Create a collection named `admins` (if it does not exist).
5. Create a document with **Document ID = `<YOUR_FIREBASE_UID>`** and fields:
   - `userId` (string): `<YOUR_FIREBASE_UID>`
   - `email` (string): your account email
   - `name` (string): your display name
   - `role` (string): `"owner"`
   - `active` (boolean): `true`
   - `createdAt` (timestamp): current timestamp
   - `updatedAt` (timestamp): current timestamp
6. Restart the app (or re-sign in). You will now see **ADMIN DASHBOARD** and **STUDENT DASHBOARD** options on login.

Once logged in as `owner`, you can add/edit/disable `admin` and `editor` accounts inside **Admin Dashboard → Admin Management**.

---

## 3. Firestore Schema & Security Rules

Collections (see `firebase-blueprint.json` and `firestore.rules`):
- `users/{uid}` — Student profile (`userId`, `name`, `email`, `photoUrl`, `phone`, `bio`, `role`: `"student"`, `status`: `"active"` / `"banned"`, `banned`, timestamps)
- `users/{uid}/enrollments/{courseId}` — Student free enrollments & resume lesson (`lastLessonId`, `lastLessonTitle`)
- `admins/{uid}` — Verified admin role records (`role`: `owner` / `admin` / `editor`, `active`)
- `banners/{bannerId}` — Auto-sliding home carousel banners (`COURSE` or `URL` target)
- `courses/{courseId}` — Course metadata, features, `published`, counts
- `courses/{courseId}/folders/{folderId}` — Unlimited nested folder tree (`parentId`: `""` for root)
- `courses/{courseId}/lessons/{lessonId}` — YouTube video lesson metadata
- `courses/{courseId}/materials/{materialId}` — Google Drive PDF metadata
- `announcements/{announcementId}` — In-app announcements
- `settings/app` — Dynamic app name, logo URL, greeting, contact details, and about text

### Security Rule Highlights
- Default deny (`match /{document=**} { allow read, write: if false; }`).
- Users cannot modify `role`, `status`, `banned`, `email`, `userId`, or create `admins/{uid}`. Public registration always enforces `role == 'student'` and `status == 'active'`.
- Only active verified admins can manage banners, courses, folders, lessons, PDFs, announcements, settings, and ban/unban users (never escalating roles).
- Only verified `owner` accounts can manage non-owner admins.
- Students can only read published courses, and must be **enrolled + not banned** to access folders, videos, or PDFs.
- Banned accounts are blocked synchronously by Firestore Rules (not only in the UI).

---

## 4. Testing Firestore Security Rules & Unit Tests

```bash
# 1. Start the Firestore emulator (single database matching firebase.json)
firebase emulators:start --only firestore --project demo-no-project

# 2. Run Kotlin-aligned security rule tests
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js

# 3. Run Android unit tests & build Debug APK
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

---

## 5. GitHub Actions Automatic APK Build

The workflow at `.github/workflows/android-build.yml`:
1. Runs on every push to `main` and manual `workflow_dispatch`.
2. Requires **only one** GitHub Actions repository secret: `FIREBASE_API_KEY` (added under **Settings → Secrets and variables → Actions**). No `google-services.json` or other Firebase secrets are required.
3. Fails immediately if `FIREBASE_API_KEY` is missing or empty, and never prints the secret value in logs.
4. Sets up JDK 21 and the runner's preinstalled Android SDK (`sdkmanager`), generates a temporary CI-only `debug.keystore` if missing, runs unit tests, lint checks, builds `app-debug.apk`, verifies `BuildConfig.FIREBASE_API_KEY` is populated, and uploads `eduu-debug-apk` as a downloadable artifact.

### Optional Signed Release Build Secrets
Add these repository secrets only if you want to trigger an optional signed release build via manual `workflow_dispatch`:
- `ANDROID_KEYSTORE_BASE64` (upload keystore using key alias `upload`)
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_PASSWORD`

Never commit `.jks` / `.keystore` files, `.env`, or signing passwords to Git.

---

## 6. Known Limitations (Free-Tier Spark Plan)
- **Push Notifications (FCM):** Not auto-provisioned in this environment; in-app Firestore Announcements are implemented instead.
- **Google Drive PDF Previews/Downloads:** Files must be shared as *"Anyone with the link can view"*. Very large Drive files may display a Google virus-scan confirmation HTML page; EDUU detects that cleanly and offers an external Drive fallback.
- **YouTube Embedded Player:** Playback relies on the official YouTube embed (`youtube-nocookie.com`). Videos with embedding disabled by the uploader will display a playback error.
- **Firestore Daily Quota:** Spark plan free tier has daily read/write quotas; quota errors are surfaced gracefully in the UI.
