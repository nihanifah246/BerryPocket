# BerryPocket (Kotlin + Jetpack Compose)

## Setup
1. Buka folder ini di Android Studio (Koala+), biarkan Gradle sync.
2. Firebase Console → buat project → tambahkan app Android `com.example.berrypocket`
   → unduh `google-services.json` → taruh di `app/`.
3. Aktifkan: Authentication (Email/Password), Cloud Firestore, Cloud Storage.
4. Rules Firestore:
   match /users/{uid}/{document=**} { allow read, write: if request.auth.uid == uid; }
   Rules Storage:
   match /users/{uid}/{f=**} { allow read, write: if request.auth.uid == uid; }
5. Install di hp & tablet, login dengan akun yang sama -> data sinkron realtime (offline pun jalan, sync saat online).
