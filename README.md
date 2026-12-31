# Tigre Arabic Keyboard for Android (حروف التقري · ትግረ)

Complete, self-contained Android keyboard (`InputMethodService`) project supporting:
- **Tigre Arabic (Ajami)**: All 28 Arabic letters + harakat (`َ ُ ِ ْ ّ ً ٌ ٍ`) + Tigre extended letters (`گ ݣ چ چّ پ پّ ڤ ژ ڽ ێ ۉ`).
- **Tigre Fidel (ትግረ)**: All 31 consonant rows with dynamic 7-vowel-order top bar.
- **Numbers & Symbols**: Western & Eastern Arabic numerals and Arabic punctuation.

---

## Option 1: Build the APK for Free in the Cloud (No PC Required!)
1. Create a free account at **github.com** and make a new repository (e.g. `tigre-arabic-keyboard`).
2. Upload **all files and folders** from this zip (including the `.github/workflows/build-apk.yml` file!).
3. Open the **Actions** tab on GitHub — the build runs automatically in ~2 minutes.
4. Click the finished workflow run and download **`TigreArabicKeyboard-APK`** to get your real **`app-debug.apk`**.
5. Copy `app-debug.apk` to your Android phone, install it, then open the app and tap:
   - **1. Enable Keyboard in Settings**
   - **2. Switch to Tigre Arabic Keyboard**

---

## Option 2: Build the APK in Android Studio
1. Open this extracted folder in **Android Studio** (Giraffe / Hedgehog / Jellyfish or newer).
2. Wait for Gradle sync to finish (requires JDK 17 and Android SDK 34).
3. Go to **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. Your installable APK is generated at:
   `app/build/outputs/apk/debug/app-debug.apk`

---

## Option 3: Keyman Keyboard Source
The folder `keyman/tigre_arabic.kmn` contains a ready-to-edit **Keyman** keyboard layout you can open in Keyman Developer to publish inside the Keyman app.

---

## طريقة بناء ملف APK مجاناً بدون كمبيوتر (عبر GitHub)
1. أنشئ حساباً مجانياً على **github.com** وأنشئ مستودعاً جديداً (Repository).
2. ارفع جميع ملفات هذا المجلد (مع مجلد `.github/workflows`).
3. افتح تبويب **Actions** وسيبدأ بناء تطبيق أندرويد تلقائياً خلال دقيقتين.
4. اضغط على العملية المكتملة وحمّل ملف **`app-debug.apk`** وثبّته على هاتفك.
