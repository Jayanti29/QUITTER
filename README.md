# Quitter (`quitter`)

> *Your journey. Your pace. Your comeback.*  
> *A little better, every single day.*

Quitter is a personal, AI-powered smoking cessation and wellness companion built with a warm, non-judgmental philosophy: **never shame the user for smoking, never erase past progress on a relapse, and celebrate every small step forward.**

---

## Repository Structure (Phase 1)

```
QUITTER/
├── pom.xml                     # Root Maven multi-module build (Java 21)
├── .env.example                # Environment variable template (Groq, Gemini, DB, JWT)
├── backend/                    # Spring Boot 3.4.5 REST API (Auth, Profile, Smoking Tracker, Lumi AI, Support)
├── desktop/                    # JavaFX 21.0.6 Desktop App (Pastel & Dark Themes, Onboarding, Dashboard, Tracker)
└── android/                    # Kotlin + Jetpack Compose Android App (Firebase Auth/Firestore, com.jayanti.mindmaze)
```

---

## Phase 1 Implemented Features

1. **Welcome & Interactive 5-Step Onboarding**
   - Screen 01: Welcome (*"Ready to bloom again?"*) + Sign In + Get Started
   - Screen 02: Profile (Name, Age, Occupation, Daily Routine, Wake/Sleep schedule)
   - Screen 03: Smoking Habits & Baseline (Daily cigarettes, Price/cig, Years smoking, Triggers)
   - Screen 04: Personality & Interests
   - Screen 05: Goals & Lumi AI Consent
2. **Authentication & Database Persistence**
   - BCrypt password hashing + stateless JWT authentication (`/api/auth/register`, `/api/auth/login`, `/api/auth/me`)
   - Local file-backed H2 database (`./data/quitter-db` in PostgreSQL compatibility mode) and ready-to-use `postgres` profile (`application.yml`)
   - Android Firebase Auth + Cloud Firestore (`users/{uid}` and `users/{uid}/smoking_logs`) + `android/firestore.rules`
3. **Live Main Dashboard**
   - Real database stats (Smoked today, Saved today, Cigarettes avoided, Current & Longest streak)
   - Animated circular `ProgressRing`
   - Lumi AI Daily Note & Quick Mood Check-in (`Groq` primary → `Gemini` fallback → warm offline fallback)
4. **Smoking Tracker (Full CRUD)**
   - Log smoke-free check-ins or cigarette entries with exact date, time, timezone, trigger, mood, and notes
   - Edit or delete incorrect entries
   - Distinguishes `SMOKE_FREE`, `REDUCED`, `INCREASED`, and `NO_DATA` (missing days are never treated as zero)
   - Updating baseline preserves historical log snapshots
5. **Permanent "Get Professional Help"**
   - National Tobacco Quitline (India): **1800-11-2356**
   - NIMHANS Bengaluru Tobacco Quitline: **Tue–Sun, 8 AM–8 PM**
   - WHO evidence-based cessation guidance

---

## How to Run Locally

### 1. Configure Secrets (Never Commit `.env` or `google-services.json`)
```bash
cp .env.example .env
# Edit .env with your GROQ_API_KEY and GEMINI_API_KEY
```
For Android, copy your Firebase `google-services.json` into `android/app/google-services.json` (template at `android/app/google-services.example.json`).

### 2. Run Backend Tests & Start Spring Boot API
```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21
export PATH="$JAVA_HOME/bin:$PATH"

mvn test
mvn -pl backend spring-boot:run
```
Backend runs on `http://localhost:8080`.

### 3. Run JavaFX Desktop App
In a second terminal:
```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21
export PATH="$JAVA_HOME/bin:$PATH"

mvn -pl desktop javafx:run
```

### 4. Build Android App (after placing `google-services.json`)
```bash
cd android
gradle testDebugUnitTest assembleDebug
```

---

## Roadmap
- **Phase 1 (Complete):** Project setup, Welcome, Onboarding, Auth, DB, Live Dashboard, Smoking Tracker, Desktop + Android + Firebase setup
- **Phase 2:** Smart Timetable, Emotional Journal, Savings Goals & Charts
- **Phase 3:** Full Lumi AI Companion, Trigger Intelligence Engine, Weekly AI Reports
- **Phase 4:** Body & Mind (Fitness/Yoga/Meditation), Nutrition & Hydration, Book Library, Boredom Buster, Achievements
- **Phase 5:** Google Calendar OAuth sync, Notifications, PDF Export, Packaging
