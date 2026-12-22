# RX Auto — Backend, Security Rules, Custom Claims, Auth & FCM Deployment Təlimatı

Bu sənəd hazırkı AI Studio Android mühitində avtomatik deploy edilə bilməyən server-tərəfi komponentlərin (Cloud Functions, Admin SDK Custom Claims, Storage Rules, Email/Password Auth, Phone SMS OTP və FCM Push) real Firebase layihəsində (`gen-lang-client-0139058846`) işə salınması üçün addım-addım təlimatdır.

---

## 1. Firebase Cloud Functions və Custom Claims (Admin SDK)

Hazır fayllar:
- `/functions/package.json`
- `/functions/index.js`
- `/firebase.json` (`functions` və `storage` qeydiyyatı əlavə edilib)

### Tələblər
- Firebase layihəsi **Blaze** planında olmalıdır (Cloud Functions v2 və Cloud Messaging trigger-ləri üçün).
- Lokal maşında **Node.js 20+** və **Firebase CLI** (`npm install -g firebase-tools`) quraşdırılmalıdır.

### Deployment addımları
```bash
firebase login
firebase use gen-lang-client-0139058846
cd functions && npm install && cd ..
firebase deploy --only functions
```

### Deploy edilən funksiyalar
1. **`bootstrapSuperAdmin`** (HTTPS Callable, `europe-west1`)
   - Yalnız təsdiqlənmiş `rzayevnicat00@gmail.com` hesabına ilkin `SUPER_ADMIN` Custom Claim verir və `admins/{uid}` sənədini yazır.
2. **`setAdminRoleAndPermissions`** (HTTPS Callable, `europe-west1`)
   - Yalnız `SUPER_ADMIN` çağıra bilər. İstənilən əməkdaşa rol/icazə verir, Custom Claims yeniləyir, deaktivasiya zamanı `revokeRefreshTokens` çağırır və dəyişməz `auditLogs` yazır.
3. **`onAdminDocWritten`** (Firestore Trigger — `ai-studio-android-rxauto-1fb21475-1deb-4a33-8c2a-c8499f422a7b`)
   - `admins/{adminUid}` dəyişəndə Custom Claims-i avtomatik sinxronlaşdırır və `rzayevnicat00@gmail.com` hesabının endirilməsinin qarşısını alır.
4. **`onOrderStatusChangedSendPush`** (Firestore Trigger)
   - Sifariş statusu `CONFIRMED`, `PREPARING`, `READY_FOR_PICKUP` və ya `CANCELLED` olduqda yalnız sifariş sahibinin `/users/{uid}/fcmTokens` tokenlərinə real FCM push göndərir və köhnə/etibarsız tokenləri silir.
5. **`onProductStockLowAlert`** (Firestore Trigger)
   - Məhsul stoku `lowStockThreshold` həddinə və ya `0`-a düşəndə yalnız anbar icazəli əməkdaşlara real FCM push və bildiriş yazır.

### İlk Super Admin claim-in aktivləşdirilməsi
Cloud Functions deploy edildikdən sonra `rzayevnicat00@gmail.com` ilə tətbiqə daxil olub bir dəfə `bootstrapSuperAdmin` callable funksiyasını çağırın (və ya Admin SDK skripti ilə `setCustomUserClaims` icra edin), sonra tətbiqdə çıxış edib yenidən daxil olun ki, yeni ID token alınsın.

---

## 2. Firebase Storage Rules Deployment

Hazır fayl: `/storage.rules`
- Yalnız `image/jpeg`, `image/png`, `image/webp` formatlarına icazə verir (SVG/HTML/exe bloklanır).
- Ölçü limitləri: `/products/` və `/campaigns/` < 5 MB, `/brands/` < 2 MB.
- `activeAdmin == false` Custom Claim olduqda dərhal bloklayır.
- Silmə (`delete`) əməliyyatı yalnız icazəli adminlər üçün açıqdır.

Deploy əmri:
```bash
firebase deploy --only storage
```
*(Alternativ: Firebase Console → **Storage → Rules** bölməsinə `/storage.rules` məzmununu yapışdırıb **Publish** edin.)*

---

## 3. Firestore Rules Lokal Təhlükəsizlik Testləri

Hazır fayl: `/firestore.test.js` (bütün 7 tələb olunan ssenarini əhatə edir).

Lokal icra:
```bash
npm install --save-dev @firebase/rules-unit-testing
firebase emulators:start --only firestore --project demo-no-project
# Başqa terminalda:
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

---

## 4. Email/Password Authentication Konfiqurasiyası

AI Studio Android backend mühitində yalnız **Google Sign-In (Credential Manager)** avtomatik aktivdir. Email/Password Auth üçün:
1. Firebase Console → **Authentication → Sign-in method** → **Email/Password** aktivləşdirin.
2. Firebase Console → **Authentication → Templates** → *Email address verification* və *Password reset* şablonlarını Azərbaycan dilinə uyğunlaşdırın.
3. Mövcud tətbiqdə `ProfileScreen` daxilində təsdiqlənməmiş hesablar üçün real `sendEmailVerification()` düyməsi artıq aktivdir.
4. *(AI Studio mühit qaydalarına görə `app/src/main/` daxilində `signInWithEmailAndPassword()` çağırışı saxlanılmayıb; müstəqil Android Studio layihənizdə provayderi aktivləşdirdikdən sonra aşağıdakı real axınları əlavə edə bilərsiniz:)*
   - Qeydiyyat: `auth.createUserWithEmailAndPassword(email, password)` → `user.sendEmailVerification()`
   - Giriş: `auth.signInWithEmailAndPassword(email, password)` → `if (!user.isEmailVerified)` məhdudiyyət ekranı göstər
   - Şifrə sıfırlama: `auth.sendPasswordResetEmail(email)`

---

## 5. Telefon və SMS OTP (Firebase Phone Auth) Konfiqurasiyası

Real SMS OTP üçün (heç bir statik/saxta kod yoxdur):
1. Firebase Console → **Authentication → Sign-in method** → **Phone** aktivləşdirin.
2. **Project Settings → Your Apps → Android (`com.aistudio.rxauto.azxrkq`)** bölməsində release və debug **SHA-1** + **SHA-256** barmaq izlərini əlavə edin.
3. **Google Cloud Console** → Play Integrity API aktivləşdirin (reCAPTCHA fallback ilə birlikdə) və SMS bölgəsi olaraq **Azerbaijan (+994)** icazəsini yoxlayın (**SMS region policy**).
4. Müstəqil build-də `PhoneAuthOptions.newBuilder(auth)` + `PhoneAuthProvider.verifyPhoneNumber(options)` (`timeout = 60L, TimeUnit.SECONDS`) və `ForceResendingToken` istifadə edin.

---

## 6. Firebase Cloud Messaging (FCM Push)

Android müştəri tərəfi **artıq qurulub**:
- `firebase-messaging` BoM `35.1.0` ilə əlavə edilib.
- `POST_NOTIFICATIONS` icazəsi (Android 13+ runtime sorğu ilə) `RxAutoApp.kt`-də aktivdir.
- `RxAutoMessagingService` və `FcmManager` real cihaz tokenlərini `/users/{uid}/fcmTokens/{tokenId}` altına yazır və çıxışda təmizləyir.

Real push-un işləməsi üçün Firebase Console-da **Cloud Messaging API (V1)** aktiv olmalı və yuxarıdakı Cloud Functions deploy edilməlidir.
