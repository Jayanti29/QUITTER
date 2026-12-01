# Quitter (`quitter`)

> *Your journey. Your pace. Your comeback.*  
> *A little better, every single day.*

Quitter is a full-stack AI-powered smoking cessation and personal wellness companion built across **Spring Boot**, **JavaFX**, and **Android (Jetpack Compose + Firebase)** with a warm, supportive philosophy: **never shame the user for smoking, never erase past progress on a relapse, and combine evidence-based cessation support with healthier daily routines.**

---

## Architecture

```
QUITTER/
├── pom.xml                     # Root Maven multi-module build (Java 21)
├── .env.example                # Environment variable template (Groq, Gemini, Google Calendar OAuth, DB, JWT)
├── backend/                    # Spring Boot 3.4.5 REST API + JPA + OpenPDF
├── desktop/                    # JavaFX 21.0.6 Desktop Client (12-item Sidebar, Pastel & Dark Themes)
└── android/                    # Kotlin + Jetpack Compose Android App (Firebase Auth/Firestore, com.jayanti.mindmaze)
```

---

## Implemented Modules (Phases 1–5 Complete)

1. **Welcome & 5-Step Interactive Onboarding** — Profile, routine, smoking baseline, triggers, personality, interests, goals, AI consent.
2. **My Dashboard** — Real-time DB metrics, animated `ProgressRing`, consumption vs. avoided `BarChart`, Today's Timetable, Lumi daily note & mood check-in.
3. **Smoking Tracker** — Full CRUD (`SMOKE_FREE`, `REDUCED`, `INCREASED`, `NO_DATA`), historical baseline/price snapshots, non-shaming relapse support.
4. **Emergency Craving Mode ("I WANT TO SMOKE")** — Calming full-screen urge-surfing timer, 1–10 intensity before/after, grounding breathwork, SOS contact reminder, repeatable rounds.
5. **Talk to Lumi & Trigger Intelligence Engine** — Multi-turn Lumi chat (`Groq` primary → `Gemini` fallback → offline fallback), timetable risky-slot interventions, social refusal scripts, weekly AI report (never diagnoses mental health conditions).
6. **Smart Timetable & Habits** — Drag-and-drop time-slot swapping, 8:15 AM–4:15 PM College routine loader, missed-activity rescheduling, habit streaks, Google Calendar OAuth 2.0 sync & `.ics` export.
7. **Emotional Journal** — 8 daily guided prompts, anxiety 1–10 slider, free text, and private `excludeFromAi` toggle.
8. **Discover Yourself & Book Library** — Personality/time/energy-aware daily picks, *"I'm bored. Surprise me!"*, searchable book library with verified URLs, reading progress, and notes.
9. **Fitness, Yoga & Mindful Recovery** — Beginner (5–10m), Intermediate (15–25m), Advanced (30–45m) routines, breathing/meditation, stamina tracking.
10. **Nutrition & Hydration** — Water tracker, lemon mint / cucumber / watermelon drinks, fruit bowls, balanced Indian meals, grocery list (no detox/supplement claims).
11. **My Savings & Achievements** — Daily/weekly/monthly/total savings, cigarette expense calculator, Reward Shop goals, and permanent milestone badges preserved across relapses.
12. **Analytics, Notifications & Privacy** — Weekly/monthly charts, PDF report export, configurable reminders with quiet hours, Local-only mode, BCrypt PIN lock, JSON backup export, and account deletion.
13. **Permanent Get Professional Help** — National Tobacco Quitline (`1800-11-2356`), NIMHANS Bengaluru Quitline (`Tue–Sun, 8 AM–8 PM`), and WHO cessation guidance.

---

## Security & API Keys

- **Never commit `.env`, `google-services.json`, or `local.properties`.** They are listed in `.gitignore`.
- Configure local keys via `.env` (copied from `.env.example`):
  - `GROQ_API_KEY` (primary AI provider)
  - `GEMINI_API_KEY` (automatic fallback AI provider)
  - `GOOGLE_CALENDAR_CLIENT_ID` / `GOOGLE_CALENDAR_CLIENT_SECRET` (optional OAuth 2.0 sync)
- For Android, place your Firebase config at `android/app/google-services.json` (template at `android/app/google-services.example.json`).

---

## Build, Test & Package Locally

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21
export PATH="$JAVA_HOME/bin:$PATH"

# 1. Run all backend & desktop tests + package JARs
mvn clean package

# 2. Run Spring Boot backend (port 8080; add --spring.profiles.active=postgres for PostgreSQL)
mvn -pl backend spring-boot:run

# 3. Launch JavaFX Desktop application
mvn -pl desktop javafx:run

# 4. Run Android unit tests & assemble debug APK
cd android
gradle testDebugUnitTest assembleDebug
```
