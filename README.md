<p align="center">
  <img src="assets/banner.svg" alt="Quitter — AI-Powered Smoking Cessation &amp; Wellness Companion" width="100%">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 21">
  <img src="https://img.shields.io/badge/Spring%20Boot-3.4.5-6DB33F?style=for-the-badge&logo=springboot&logoColor=white" alt="Spring Boot">
  <img src="https://img.shields.io/badge/JavaFX-21-4285F4?style=for-the-badge&logo=java&logoColor=white" alt="JavaFX">
  <img src="https://img.shields.io/badge/Android-Jetpack%20Compose-3DDC84?style=for-the-badge&logo=android&logoColor=black" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/Themes-Auto%20%7C%20Light%20%7C%20Dark-D88FB6?style=for-the-badge" alt="Adaptive Themes">
</p>

<p align="center">
  <em>"Your journey. Your pace. Your comeback. A little better, every single day."</em>
</p>

---

## Why Quitter?

Quitter is a full-stack smoking cessation and personal wellness companion built across **Spring Boot**, **JavaFX Desktop**, **Web**, and **Android (Jetpack Compose + Firebase)**.

Unlike rigid streak counters that punish slips, Quitter is designed around a compassionate, evidence-informed philosophy:

> **Never shame the user for smoking. Never erase past progress on a relapse. Replace cravings with healthier routines, awareness, and gentle momentum.**

- **Honest tracking** — Missing days are never treated as zero; every smoke-free check-in and cigarette entry preserves historical baselines and earned milestones.
- **Adaptive appearance** — Supports **System (Auto)**, **Pastel Light**, and **Soft Plum Dark** themes across Desktop, Android, and Web so every menu, form, and chart remains clear in any environment.
- **Privacy first** — Includes a **Local-Only mode** (disables external AI API calls), private journal AI-exclusion toggle, optional BCrypt PIN lock, JSON data backup, and full account deletion.

---

## Feature Showcase

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🌿 Smoking Tracker &amp; Dashboard</h3>
      <ul>
        <li>Quick <strong>Smoke-Free Check-In</strong> &amp; effortless <strong>Add Cigarettes</strong> counter (<code>−</code> / <code>+</code> steppers &amp; quick presets)</li>
        <li>Full log CRUD (date, time, count, trigger, mood, notes) with non-shaming supportive feedback</li>
        <li>Animated progress ring, consumption vs. avoided trend charts, and preserved streak history</li>
        <li>Editable baseline cigarettes &amp; price that never mutates historical calculations</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🆘 Emergency Craving Mode</h3>
      <ul>
        <li>Always-accessible <strong>"I WANT TO SMOKE"</strong> SOS action across Desktop, Android, and Web</li>
        <li>Customizable <strong>Urge-Surfing Countdown Timer</strong> (3 / 5 / 10 min)</li>
        <li>Guided <strong>4-4-6 slow breathing</strong> &amp; grounding prompts</li>
        <li>Pre/post urge intensity rating (1–10), trusted SOS contact reminder, and unlimited repeat rounds</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>✨ Lumi AI &amp; Trigger Intelligence</h3>
      <ul>
        <li>Multi-turn <strong>Talk to Lumi</strong> companion (Groq primary → Gemini fallback → offline fallback)</li>
        <li>Pattern detection across logged triggers, moods, and risky timetable windows</li>
        <li>Ready-to-use <strong>Social Trigger Refusal Scripts</strong> for peer pressure</li>
        <li>Weekly narrative reflection &amp; gentle next-week plan (strictly non-diagnostic)</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>📅 Smart Timetable &amp; Habits</h3>
      <ul>
        <li>Drag-and-drop schedule slot swapping on Desktop</li>
        <li>One-click <strong>8:15 AM – 4:15 PM College Routine</strong> loader &amp; missed-activity rescheduling</li>
        <li>Daily anchor habit streaks</li>
        <li><strong>Google Calendar OAuth 2.0</strong> sync &amp; universal <code>.ics</code> calendar export</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>📓 Emotional Journal &amp; Discover</h3>
      <ul>
        <li>8 guided daily prompts, anxiety slider (1–10), and free-text reflection</li>
        <li>Per-entry <strong>Exclude from Lumi AI</strong> privacy toggle</li>
        <li>Personality- &amp; energy-aware boredom busters (<em>"I'm bored. Surprise me!"</em>)</li>
        <li>Curated book library with verified links, reading progress, and notes</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🧘 Wellness, Savings &amp; Analytics</h3>
      <ul>
        <li>Fitness, yoga &amp; breathing routines (Beginner, Intermediate, Advanced) with stamina tracking</li>
        <li>Hydration tracker &amp; balanced Indian meal/grocery ideas (evidence-based, no false detox claims)</li>
        <li>Daily/weekly/monthly/total savings, cigarette cost calculator &amp; Reward Shop goals</li>
        <li>Permanent achievement badges &amp; downloadable <strong>PDF progress reports</strong></li>
      </ul>
    </td>
  </tr>
</table>

---

## Adaptive Theme Modes

Quitter automatically adapts to your OS appearance by default and lets you switch anytime between three modes on **Desktop**, **Android**, and **Web**:

| Mode | Behavior | Aesthetic |
| :--- | :--- | :--- |
| **System (Auto)** | Follows your macOS, Windows, Linux, Android, or browser Dark/Light setting dynamically | Adaptive |
| **Light** | Warm cream, pastel rose, and soft lavender cards with high-contrast plum typography | Pastel Daylight |
| **Dark** | Deep plum surfaces, muted lavender borders, and luminous soft-contrast controls | Soft Night |

---

## Architecture &amp; Tech Stack

```text
QUITTER/
├── pom.xml                     # Root Maven multi-module build (Java 21)
├── .env.example                # Environment template (Groq, Gemini, Google Calendar OAuth, DB, JWT)
├── assets/
│   └── banner.svg              # Project README banner
├── backend/                    # Spring Boot 3.4.5 REST API + Spring Security JWT + JPA + OpenPDF + Web UI
├── desktop/                    # JavaFX 21.0.6 Desktop Client (Scrollable 12-item Sidebar, Adaptive Themes)
└── android/                    # Kotlin + Jetpack Compose Android App (Material 3 Day/Night + Firebase Auth/Firestore)
```

| Layer | Technologies |
| :--- | :--- |
| **Backend &amp; Web** | Java 21, Spring Boot 3.4.5, Spring Security (JWT + BCrypt), Spring Data JPA (H2 / PostgreSQL), OpenPDF, Responsive HTML/CSS (`light-dark()`) |
| **Desktop Client** | JavaFX 21.0.6, Jackson, Virtual Threads, Native OS Appearance Detection (`System` / `Light` / `Dark`) |
| **Android Client** | Kotlin, Jetpack Compose, Material 3 (`isSystemInDarkTheme()` + Manual Override), Firebase Auth &amp; Cloud Firestore |
| **AI Integration** | Groq API (Primary) with automatic Gemini fallback and full offline/local-only deterministic fallback |

---

## Security &amp; Configuration

- **Never commit `.env`, `google-services.json`, or `local.properties`.** All sensitive files are excluded via `.gitignore`.
- Copy `.env.example` to `.env` and configure optional keys:
  - `GROQ_API_KEY` — Primary AI provider for Lumi
  - `GEMINI_API_KEY` — Automatic fallback AI provider
  - `GOOGLE_CALENDAR_CLIENT_ID` / `GOOGLE_CALENDAR_CLIENT_SECRET` — Optional Google Calendar OAuth 2.0 sync
- For Android, place your Firebase configuration at `android/app/google-services.json` (template available at `android/app/google-services.example.json`).

---

## Build &amp; Run Locally

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21
export PATH="$JAVA_HOME/bin:$PATH"

# 1. Run all backend & desktop tests + package JARs
mvn clean package

# 2. Start Spring Boot backend & Web UI (http://localhost:8080)
#    Add --spring.profiles.active=postgres to use PostgreSQL
mvn -pl backend spring-boot:run

# 3. Launch JavaFX Desktop application
mvn -pl desktop javafx:run

# 4. Run Android unit tests & build debug APK
cd android
gradle testDebugUnitTest assembleDebug
```

---

## Permanent Professional Help Resources

Quitter keeps verified cessation support permanently accessible across every platform:

- **National Tobacco Quitline (India):** `1800-11-2356` *(Toll-free)*
- **NIMHANS Bengaluru Tobacco Quitline:** Tuesday–Sunday, 8:00 AM – 8:00 PM *(English, Hindi, Kannada &amp; regional languages)*
- **WHO Guidance:** Recommends combining behavioral support with evidence-based cessation treatment rather than relying on willpower alone.
