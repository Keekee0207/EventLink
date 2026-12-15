# 📱 EventLink — Smart Event Networking & AI Contact Manager

> **EventLink** is a modern, responsive, offline-first Android application built with Kotlin and Jetpack Compose. It empowers professionals to create event sections, log contacts met at events, scan LinkedIn QR codes, import phone contacts, search Indian venues instantly, and query past networking contacts using **Google Gemini AI**.

---

## 🌟 Key Features

* **📅 Event Management & Calendar Date Picker**: Create and organize event sections with dates selected using an interactive Material 3 `DatePickerDialog`.
* **📇 Smart Contact Logging**: Save names, roles/designation, meeting descriptions, photo thumbnails, phone numbers, and LinkedIn links.
* **📷 LinkedIn QR Code Camera Scanner**: Point your phone camera at any LinkedIn QR code to scan and auto-fill profile links instantly using **Google ML Kit Barcode Scanning**.
* **📱 Phone Contacts Import**: Import saved contacts directly from your device address book with one tap using native Android contact contracts.
* **🗺️ Instant India Location Autocomplete**: Ultra-fast (0ms) local search for 80+ Indian cities, state capitals, tech hubs (*Whitefield, Hitec City, BKC*), and major trade/convention centers (*BIEC, Pragati Maidan, Jio World Centre, HITEX, Chennai Trade Centre*) + OpenStreetMap Nominatim.
* **🤖 Gemini AI Networking Companion**: Powered by `gemini-3.6-flash` and Android `SpeechRecognizer` for hands-free voice notes, automatic contact parsing, and natural language query search (*"Find a senior backend engineer I met last week"*).
* **📱 Responsive Multi-Device UI**: Connective pastel cream/lavender/peach theme that automatically adapts between single-column lists on mobile phones and dual-column grid layouts on tablets/foldables.
* **🔒 100% Offline-First Privacy & Local Storage**: All events and contacts persist locally on device private storage (`SharedPreferences` JSON) across app closes and phone restarts.

---

## 🎨 UI Aesthetic & Theme

EventLink uses a soft, aesthetic pastel design system:
- **Background**: Soft Warm Cream (`#FBF5ED`)
- **Card Containers**: Soft Lavender (`#E8E0F4`) & Light Peach (`#FDE8E5`)
- **Action Buttons**: Rounded Pill Shapes (`RoundedCornerShape(50)`)
- **Typography**: Deep Charcoal Espresso (`#2B2324`)

---

## 🛠️ Technology Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin |
| **UI Framework** | Jetpack Compose (Material 3) |
| **Navigation** | Jetpack Compose Navigation + 3-Tab Bottom Navigation Bar |
| **State Management** | Kotlin Coroutines & `StateFlow` |
| **AI Model** | Google Gemini API (`gemini-3.6-flash`) |
| **Speech Recognition** | Android Native `SpeechRecognizer` API |
| **QR Code Scanner** | Google ML Kit Barcode Scanning (`com.google.mlkit:barcode-scanning`) |
| **Image Loading** | Coil (`coil-compose`) |
| **Location Search** | OpenStreetMap Nominatim API (Geo-filtered to India `countrycodes=in`) + Instant Local Database |
| **Data Persistence** | Android `SharedPreferences` + Gson JSON Serialization |

---

## 📂 Project Structure

```
eventlink/
├── app/
│   ├── src/
│   │   └── main/
│   │       ├── java/com/eventlink/
│   │       │   ├── MainActivity.kt           # Main Scaffold & 3-Tab Navigation
│   │       │   ├── model/                    # Data models (Event, Person, GeminiResult)
│   │       │   ├── network/                  # GeminiService & LocationSearchService
│   │       │   ├── repository/               # EventLinkRepository (StateFlow & Local JSON Storage)
│   │       │   ├── ui/
│   │       │   │   ├── screens/              # EventList, EventDetail, AddEvent, AddPerson, AllContacts, AiExpertSearch
│   │       │   │   └── theme/                # Color.kt & Theme.kt (Connective Pastel Theme)
│   │       │   └── util/                     # PhotoStorageHelper, QrCodeScannerHelper, SpeechToTextHelper
│   │       ├── res/                          # XML resources & FileProvider paths
│   │       └── AndroidManifest.xml
│   └── build.gradle
├── build.gradle
├── settings.gradle
└── README.md
```

---

## 🚀 Getting Started

### Prerequisites
- **Android Studio**: Jellyfish (2024.1.1) or newer
- **JDK**: Java 21
- **Min SDK**: API 24 (Android 7.0)
- **Target SDK**: API 34 (Android 14)

### Building the APK
Run the Gradle command in terminal or PowerShell:
```bash
# Windows PowerShell
$env:JAVA_HOME="C:\Users\KEERTHANA S\.jdks\jbr-21.0.11"
.\gradlew.bat assembleDebug
```
The compiled APK will be output at: `app/build/outputs/apk/debug/app-debug.apk`.

---

## 📄 License
This project is licensed under the MIT License - see the LICENSE file for details.
