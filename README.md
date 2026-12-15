# EventLink

**Turn every handshake into a lasting relationship, so the people you meet at events stay part of your journey long after the event ends.**

Built by **Team TRIVIA** (`Keerthana`, `Thiruchelvam`, `Kaushik Babu`) for **iQOO Builders Cup – India Edition** (*Open Innovation Track*).

![EventLink Hero Banner](docs/images/eventlink-hero.jpg)

---

## Overview

Students, founders, developers, and professionals meet dozens of peers at hackathons, conferences, and summits—yet days later, names are forgotten, paper business cards are lost, and meaningful conversations fade away.

**EventLink** captures who you met, what you talked about, and where you connected in seconds—combining phone sensors (voice and camera), on-device AI, offline-first cloud sync, and Groq-powered semantic recall inside a frosted-glass pastel interface with Open Sans typography.

<p align="center">
  <img src="docs/images/eventlink-logo.jpg" alt="EventLink Official App Icon" width="180" />
</p>

---

## App Features

![EventLink App Screens](docs/images/eventlink-features.jpg)

### 1. Hands-Free Voice Capture
* Tap the microphone and speak a 5-second note right after meeting someone (for example: *"Met Hari from DeepTech Labs, AI engineer building LLMs, phone 9876543210"*).
* Automatically extracts **Name**, **Role / Designation**, **Company**, **Phone Number**, **Skills**, and **Conversation Context** straight into contact fields.
* Includes an instant on-device NLP parser (`LocalContactParser.kt`) so voice capture works reliably even when venue Wi-Fi drops.

### 2. Business Card OCR Scanner (Camera-to-Form)
* Uses **Google ML Kit Text Recognition** (`BusinessCardOcrHelper.kt`) to read physical paper business cards.
* Automatically populates **Name**, **Role**, **Company**, **Email**, and **Phone Number** directly into the add-contact form without manual typing.

### 3. LinkedIn & EventLink QR Exchange
* **LinkedIn QR Scanner**: Scans another attendee's LinkedIn QR code via ML Kit Barcode Scanning (`QrCodeScannerHelper`) and fills their profile URL automatically.
* **Unique EventLink QR Code**: Every user has a personal QR code inside **My Profile** so two EventLink users can scan and save each other's details in one tap.

### 4. Conversational Context-Aware Search
* Ask natural language questions across everyone you have met (for example: *"Who knows about LLMs?"* or *"Did I meet a Flutter developer?"*).
* Understands conceptual links across your saved event notes and replies in a **clean, conversational paragraph** containing the person's name, role, match context, phone number, and LinkedIn link.

### 5. Storytelling LinkedIn Post Generator
* Open any event and tap **Generate LinkedIn Content** to turn the event description and saved contacts into a genuine, human-written storytelling recap—complete with a **People to Tag** list for `@mentioning` connections on LinkedIn.

### 6. Relationship Pipeline & Duplicate Prevention
* Separates **Active Connections (Inbound)** you stay in touch with from **Needs Follow-Up (Outbound)** contacts you met once and have not reached out to recently, preventing relationship decay.
* Enforces duplicate prevention across user registration (email and normalized phone), event spaces, and contacts within each event.

### 7. Cloud Account Sync & Offline-First Persistence
* Integrated **Firebase Authentication** (Sign In, Register, Sign Out, Switch Account) and **Cloud Firestore** offline persistence so your contacts work offline in crowded venues and stay backed up across device changes or app reinstalls.

---

## How EventLink Works

![How EventLink Works](docs/images/eventlink-how-it-works.jpg)

1. **Meet & Capture (01)**: Meet someone at a hackathon, meetup, or summit. Capture their details in 5 seconds by speaking a short voice note, scanning a paper business card with OCR, or scanning a LinkedIn / EventLink QR code.
2. **Organize by Event (02)**: Every contact is grouped inside the specific event where you met them (date, location, venue, and notes), preventing duplicate entries and preserving context.
3. **Recall & Search (03)**: Days or months later, type a natural question into **Smart Search** (such as *"Who is building AI agents?"*) and receive a conversational summary with their contact details—online via Groq or offline via the on-device semantic engine.
4. **Follow Up & Share (04)**: Track connections who need a check-in, generate personalized follow-ups, or tap **Generate LinkedIn Content** to publish an authentic post tagging the people you met.

---

## Technical Architecture

![EventLink Technical Architecture](docs/images/eventlink-architecture.jpg)

EventLink uses a **4-layer Play Store-safe architecture** designed for zero-typing capture, offline reliability, and strict API key protection:

1. **Native Android Client (`android/`)**
   * Built in **Kotlin**, **Jetpack Compose**, and **Material 3** with **Navigation Compose** and bundled **Open Sans** fonts.
   * Integrates Android hardware and edge AI via **Google ML Kit** (`barcode-scanning` and `text-recognition` OCR), **ZXing** (`core`), and Android Speech Recognition (`SpeechToTextHelper`).
   * Includes deterministic on-device fallbacks (`LocalContactParser.kt`, `LocalExpertSearchEngine.kt`) for instant offline responsiveness.

2. **Cloud Auth & Offline-First Database**
   * **Firebase Authentication** manages user registration, login, sign-out, and account switching.
   * **Cloud Firestore** provides automatic on-device caching at venues and background cloud sync under user-scoped security rules (`users/{userId}/...`).

3. **Play Store-Safe AI & Auth Proxy (`server/index.js`)**
   * **Zero API keys are compiled into the Android APK.**
   * All AI requests (`/api/ai/parse`, `/api/ai/search`, `/api/ai/pitch`, `/api/ai/linkedin-post`) route through the Node.js proxy backend.
   * Supports `scrypt`-salted local auth endpoints (`/api/auth/register`, `/api/auth/login`) for standalone/web deployments.

4. **Groq Multi-Key AI Engine & Quality Assurance**
   * Routes prompts to Groq Cloud inference (`openai/gpt-oss-120b`, `openai/gpt-oss-20b`, `qwen/qwen3.8-27b`) with automatic multi-key rotation whenever a key hits `429` rate limits or `503` demand spikes.
   * Verified by **54 automated tests across 11 Vitest suites** (`src/`) and automated **GitHub Actions CI/CD** (`.github/workflows/ci.yml`).

---

## Repository Structure

```text
EventLink/
├── android/                        # Native Android App (Kotlin + Jetpack Compose + Material 3)
│   ├── app/src/main/java/com/eventlink/
│   │   ├── network/                # Backend Proxy Client (GeminiService.kt) & Location Search
│   │   ├── repository/             # Event & Contact persistence (EventLinkRepository.kt)
│   │   ├── ui/screens/             # EventList, EventDetail, AddPerson, DigitalCard, AiExpertSearch
│   │   ├── ui/theme/               # Frosted-Glass Pastel Bento Colors, Shapes & Open Sans Font
│   │   └── util/                   # ML Kit Business Card OCR, Local NLP Parser & Semantic Search
│   └── app/src/main/res/font/      # Bundled Open Sans TTF fonts
├── server/                         # Play Store-Safe Node.js Backend Proxy
│   └── index.js                    # Groq multi-key rotation (/api/ai/*) & Scrypt Auth (/api/auth/*)
├── src/                            # Companion Web App & 54 Automated Tests (11 Vitest suites)
├── api/                            # Vercel Serverless Auth Handlers
├── docs/images/                    # Hero banner, logo, app screens, workflow & architecture diagrams
└── .github/workflows/ci.yml        # Automated GitHub Actions CI (TypeScript, Vitest, Coverage, Build)
```

---

## Running Locally

### 1. Start the Groq Backend Proxy
```bash
pnpm install
cp .env.example .env
# Add your GROQ_API_KEY / GROQ_API_KEYS in .env (never committed to Git)
pnpm server
```

### 2. Run the Android App
1. Open `android/` in **Android Studio**.
2. Add your `google-services.json` inside `android/app/` (refer to `android/app/google-services.json.example`).
3. Run on an Android Emulator (`http://10.0.2.2:5000` connects automatically to the local backend) or build the debug APK:
   ```bash
   cd android
   ./gradlew assembleDebug
   ```

### 3. Run Automated Tests & Build Check
```bash
pnpm exec tsc --noEmit
pnpm test
pnpm run build
```
