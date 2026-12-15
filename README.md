# EventLink

**Turn every handshake into a lasting relationship, so the people you meet at events stay part of your journey long after the event ends.**

Built for **iQOO Builders Cup – India Edition** and Play Store release.

![EventLink Hero Banner](docs/images/eventlink-hero.jpg)

---

## Overview

Students, founders, developers, and professionals meet dozens of people at hackathons, conferences, and summits—yet days later, names are forgotten, paper business cards are lost, and meaningful conversations fade away.

**EventLink** solves post-event relationship decay through hands-free phone sensor capture, on-device AI, cloud sync, and instant sharing—designed in a frosted-glass pastel bento interface with Open Sans typography and zero visual clutter.

<p align="center">
  <img src="docs/images/eventlink-logo.jpg" alt="EventLink Official App Icon" width="180" />
</p>

---

## App Showcase

![EventLink Key Screens](docs/images/eventlink-features.jpg)

---

## Core Capabilities

### 1. Hands-Free Voice Capture & On-Device Parsing
* Tap the microphone and speak naturally for 5 seconds (for example: *"Met Hari from DeepTech Labs, AI engineer building LLMs, phone 9876543210"*).
* Automatically extracts **Name**, **Role / Designation**, **Company**, **Phone Number**, **Skills**, and **Conversation Notes** directly into form fields.
* Powered by the Groq backend (`POST /api/ai/parse`) with an instant on-device NLP parser fallback (`LocalContactParser.kt` / `localContactParser.ts`) for offline venues.

### 2. Business Card OCR Scanner (Camera-to-Form)
* Built with **Google ML Kit Text Recognition** (`BusinessCardOcrHelper.kt`).
* Snap or pick a photo of a paper business card to automatically extract **Name**, **Role**, **Company**, **Email**, and **Phone Number** straight into the contact form.

### 3. LinkedIn & EventLink QR Exchange
* **LinkedIn QR Scanner**: Scans any attendee's LinkedIn QR code using ML Kit Barcode Scanning (`QrCodeScannerHelper`) and populates their profile URL immediately.
* **Unique EventLink QR Code**: Every user has a dedicated QR code inside **My Profile** (`DigitalCardScreen.kt`) encoding their profile so another EventLink user can scan and add them directly.

### 4. Custom Digital Business Cards & Shareable PNGs
* Separate from the EventLink QR scanner, users can create custom, Instagram-bio-style **Digital Business Cards** containing their Name, Role, Company, Bio, Phone, and LinkedIn.
* Includes 4 curated visual themes (**Frosted Coral**, **Midnight Slate**, **Lavender Mist**, **Warm Sunset**), a **Custom Digital Link** (`https://eventlink.app/u/<handle>`), and **1-tap PNG image export** (`FileProvider`) to share directly over WhatsApp, Instagram, Email, or any platform.

![EventLink Digital Card Themes](docs/images/eventlink-card-themes.jpg)

### 5. Conversational Context-Aware Search
* Query your network in everyday natural language (for example: *"Who knows about LLMs?"* or *"Did I meet a Flutter developer?"*).
* Understands conceptual relationships across your saved notes and returns a **clean, conversational paragraph answer** with the person's name, role, context, and contact details.

### 6. Storytelling LinkedIn Post Generator
* Tap **Generate LinkedIn Content** inside any event (`POST /api/ai/linkedin-post`) to turn your event description and the people you met into a genuine, human-written storytelling recap—complete with a **People to Tag** list for `@mentioning` connections on LinkedIn.

### 7. Relationship Pipeline & Duplicate Prevention
* **Inbound (Active Connections)** vs. **Outbound (Needs Follow-Up)** tracking highlights dormant contacts who need a quick check-in.
* Strict duplicate prevention ensures no duplicate accounts (by email or normalized phone), duplicate events, or duplicate contacts within an event.

### 8. Cloud Account Sync & Offline-First Persistence
* Integrated **Firebase Authentication** (Email/Password & Sign Out / Switch Account inside **My Profile**) and **Cloud Firestore** offline persistence so user contacts survive app uninstalls and work seamlessly without venue Wi-Fi.

---

## Repository Architecture

```text
EventLink/
├── android/                        # Native Android App (Kotlin + Jetpack Compose + Material 3)
│   ├── app/src/main/java/com/eventlink/
│   │   ├── network/                # Groq Backend Proxy Client (GeminiService.kt) & Location Search
│   │   ├── repository/             # Event & Contact persistence (EventLinkRepository.kt)
│   │   ├── ui/screens/             # EventList, EventDetail, AddPerson, DigitalCard, AiExpertSearch
│   │   ├── ui/theme/               # Frosted-Glass Pastel Bento Colors, Shapes & Open Sans Font
│   │   └── util/                   # ML Kit Business Card OCR, Local NLP Parser & Semantic Search
│   └── app/src/main/res/font/      # Bundled Open Sans TTF fonts
├── server/                         # Play Store-Safe Node.js Backend Proxy
│   └── index.js                    # Groq multi-key rotation (/api/ai/*) & Scrypt Auth (/api/auth/*)
├── src/                            # Companion Web App & Automated Test Suite (54 Vitest tests)
├── api/                            # Vercel Serverless Auth Handlers
├── docs/images/                    # App showcases, logo, and card theme assets
└── .github/workflows/ci.yml        # Automated GitHub Actions CI (TypeScript, Vitest, Coverage, Build)
```

---

## Tech Stack

* **Android App**: Kotlin, Jetpack Compose, Material 3, Navigation Compose, Open Sans Typography, Google ML Kit (`barcode-scanning`, `text-recognition`), ZXing (`core`), FileProvider PNG sharing.
* **Cloud & Auth**: Firebase Authentication, Cloud Firestore (offline-first sync), Node.js Scrypt Auth Backend.
* **AI Engine**: Groq Cloud API (`openai/gpt-oss-120b`, `openai/gpt-oss-20b`, `qwen/qwen3.8-27b`) routed through `server/index.js` with automatic multi-key rotation and zero API keys bundled inside the APK.
* **Companion Web & QA**: React 18, TypeScript, Vite, Tailwind CSS, Vitest, React Testing Library, Happy-DOM, GitHub Actions CI.

---

## Setup & Running Locally

### 1. Start the Play Store-Safe Groq Backend Proxy
```bash
# Install dependencies
pnpm install

# Configure server-side Groq API key(s) in .env (never committed to Git)
cp .env.example .env
# Edit .env and set GROQ_API_KEY / GROQ_API_KEYS

# Start the backend server on port 5000
pnpm server
```

### 2. Run the Android App
1. Open `android/` in **Android Studio**.
2. Place your Firebase `google-services.json` inside `android/app/` (see `android/app/google-services.json.example`).
3. Run on an Android Emulator (automatically connects to `http://10.0.2.2:5000`) or build the APK:
   ```bash
   cd android
   ./gradlew assembleDebug
   ```

### 3. Run Automated Tests & Companion Web Build
```bash
# TypeScript check
pnpm exec tsc --noEmit

# Run all 54 unit & component tests across 11 suites
pnpm test

# Generate coverage report
pnpm run test:coverage

# Verify production build
pnpm run build
```
