# NESTRA 🚀
### Your World. Never Forgotten.

<p align="center">
  <strong>A smarter way to organize your world.</strong>
</p>

NESTRA is a modern Android personal organization and memory management application designed to help you remember, organize, and manage everything that matters in your everyday life.

From personal belongings and documents to spaces, reminders, and smart search, NESTRA brings your important things together in one place.

**Produced by YUGAI**  
**Founder & CEO: Yugant Patil**

---

## ✨ Features

### 📦 Personal Memory Vault
- Save and manage your personal belongings.
- Organize items into categories.
- Add descriptions, photos, and notes.
- Mark important items as favorites.
- Keep track of where your belongings are stored.

### 🏠 Smart Spaces
- Organize your home and personal spaces.
- Create hierarchical locations.
- Manage rooms, storage areas, and boxes.
- Navigate your organized spaces easily.

### 🔍 Smart Search
- Quickly find saved belongings.
- Search using item names and descriptions.
- Voice search support.
- Search history management.

### 📄 Document Management
- Store and organize important documents.
- Extract text using offline OCR.
- View document details.
- Link documents with saved belongings.

### 📱 QR Code Management
- Scan QR codes.
- Create QR-based storage labels.
- Organize and identify storage boxes.

### ⏰ Smart Reminders
- Create personal reminders.
- Track pending and completed reminders.
- Receive scheduled notifications.

### 🔐 Privacy & Security
- App lock with PIN support.
- Biometric authentication where supported.
- Local data storage.
- Backup and restore functionality.

---

## 🎨 Design

NESTRA combines a modern interface with a premium futuristic visual identity.

- Clean Android interface.
- Premium typography.
- Modern layouts.
- Smooth navigation.
- Carefully designed visual components.

---

## 🛠️ Technology Stack

| Technology | Purpose |
|---|---|
| Kotlin | Main programming language |
| Jetpack Compose | Android UI |
| Material 3 | Design system |
| Room Database | Local data management |
| DataStore | Preferences |
| CameraX | Camera functionality |
| ML Kit | Offline text recognition and barcode scanning |
| ZXing | QR code support |
| Android Biometric | Authentication |
| WorkManager | Background reminder scheduling |
| Gradle | Build system |

---

## 📲 Installation & Setup

### Requirements
- Android Studio
- Android SDK
- JDK 11 or compatible Gradle JDK
- Android device or emulator running Android 8.0 (API 26) or higher

### 1. Clone the repository

```bash
git clone https://github.com/YOUR-USERNAME/NESTRA.git
```

### 2. Open the project

1. Open Android Studio.
2. Select Open Project.
3. Choose the downloaded NESTRA folder.
4. Allow Gradle to synchronize.

### 3. Configure API credentials

If using Gemini-powered functionality, configure your API key through the project's supported secrets configuration.

Refer to `.env.example` for the expected variable.

Never upload your actual API key or private credentials to GitHub.

### 4. Run NESTRA

1. Connect your Android phone using USB debugging or start an emulator.
2. Select your device in Android Studio.
3. Click Run.
4. Wait for the application to install.

---

## 📁 Project Structure

```text
NESTRA/
│
├── app/
│   └── src/
│       └── main/
│           ├── java/
│           │   └── com/example/nestra/
│           │       ├── backup/
│           │       ├── data/
│           │       ├── documents/
│           │       ├── domain/
│           │       ├── qr/
│           │       ├── reminders/
│           │       ├── search/
│           │       ├── security/
│           │       ├── ui/
│           │       ├── utils/
│           │       └── viewmodel/
│           │
│           ├── res/
│           └── AndroidManifest.xml
│
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
└── README.md
```

---

## 🔒 Privacy

NESTRA is designed around personal organization and local data management.

The project includes local database storage, biometric/PIN app locking, and user-controlled backup and restore functionality.

Some optional functionality may require additional configuration. Review the application permissions and API configuration before use.

---

## 🚀 Vision

Our vision is simple:

Make everyday life easier by helping people remember where everything is, organize their personal world, and stay in control of what matters.

NESTRA is built with a vision of making personal organization smarter, simpler, and more accessible.

**Your World. Never Forgotten.**

---

## 👑 Official Credits

**NESTRA**

Produced by **YUGAI**

Founder & CEO: **Yugant Patil**

Built with vision. Designed for the future.

---

## 📜 License

All rights reserved unless a license is explicitly provided in this repository.

