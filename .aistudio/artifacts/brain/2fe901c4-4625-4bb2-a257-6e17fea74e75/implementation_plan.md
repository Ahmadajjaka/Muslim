# Offline AI Voice Assistant — MAMO ISLAM

Integrate a shared, privacy-first **Offline AI Voice Assistant** across every screen of MAMO ISLAM so users can speak naturally in Arabic (MSA and common dialects, spoken numbers, and Islamic terms) to navigate screens, search the Quran and Hadith, fill inputs, control recitation and Tasbeeh counters, manage prayer reminders, and perform authorized admin actions without internet connectivity or cloud dependencies.

---

## User Review & Critical Decisions

> [!IMPORTANT]
> All four architectural and UX directions below were confirmed during planning and govern the implementation.

- **Confirmed Decision 1 — Hybrid On-Device Engine (On-Demand Weights + Arabic Rule NLU)**: Core speech recognition and Arabic command/intent understanding work out-of-the-box without bloating the APK, using a shared Arabic Rule/Domain Intent Engine + Android offline `SpeechRecognizer` / `AudioRecord` pipeline, paired with an optional one-time in-app Model Manager for Whisper / Sherpa-ONNX ASR weights and `llama.cpp` GGUF conversational models sized to device RAM.
- **Confirmed Decision 2 — Floating 3D Mic Orb + Per-Screen Inline Microphones**: Every screen shares one unified voice engine exposed through both a persistent 3D animated floating voice orb and context-aware inline microphone buttons inside screen toolbars and search/input fields.
- **Confirmed Decision 3 — Auto-Speak Arabic Replies & Confirmation Before Mutations**: Assistant responses and operation readouts are spoken automatically in Arabic via `TextToSpeech` (with instant Stop, Retry, Clear, and Replay controls), while any state-modifying or destructive voice action (editing settings, deleting bookmarks/downloads/invites, resetting counters, or admin mutations) displays an interactive confirmation prompt before execution.
- **Confirmed Decision 4 — Full App Scope with Role-Gated Access**: Voice context covers Home, Quran & Surah Reader, Audio Library, Prayer & Qibla, Adhkar & Tasbeeh, Electronic Counter, Hadith, Islamic Content, Pro Subscription, More Hub, Local/Hybrid AI Chat, and Admin Dashboard, strictly respecting verified admin/pro/guest account permissions.

---

## 1. Overview & Core Concept

- **What It Does**: Adds an embedded, offline-capable Arabic voice layer across the entire MAMO ISLAM Android application. Users can speak commands like *"افتح سورة الكهف صفحة ٢٩٣"* ("Open Surah Al-Kahf page 293"), *"ابحث عن آية الكرسي"* ("Search Ayat al-Kursi"), *"شغل تلاوة المنشاوي لسورة يوسف"* ("Play Al-Minshawi reciting Surah Yusuf"), *"سجل تسبيح عشر مرات"* ("Increment Tasbeeh 10 times"), *"غيّر المدينة إلى دمشق وفعل تنبيه الفجر"* ("Switch city to Damascus and enable Fajr alert"), or conversational Islamic/app questions.
- **Target Audience & Context**: Everyday users reading Quran, performing Adhkar, tracking prayer times in airplane mode or low-connectivity areas, plus verified app administrators managing announcements, reciters, and Pro settings hands-free.
- **Key Value**: Zero-latency, private hands-free control and search across 6,236 Quran verses, Sahih Hadith collections, Adhkar, audio recitations, and app forms without requiring external API keys, Firebase calls, or sending user voice recordings off-device.

---

## 2. User Experience & Visual Design

### Visual Identity & Theme
- **Aesthetic Direction**: Refined Islamic Luxury (`Emerald Deep` + `Champagne Gold` + translucent obsidian/parchment cards) seamlessly integrated with existing `MamoIslamTheme` dark/light mode tokens and full Arabic RTL layout.
- **3D Microphone Orb & Live Waveform**:
  - Custom Compose `Canvas` layered 3D metallic gold/emerald microphone sphere with specular highlights, soft ambient glow halo, spring press compression, and haptic feedback (`48dp+` minimum touch target).
  - Real-time reactive audio equalizer bars / concentric sound waves driven by live RMS microphone amplitude during listening, transitioning to an animated orbital ring while processing/thinking.
- **Context-Aware Per-Screen Microphones**:
  - **Shared Global 3D Floating Orb**: Docked cleanly with `WindowInsets.navigationBars` awareness (auto-tucked/hidden inside Mushaf Focus Mode edge controls so Quran text is never occluded) to open or trigger the voice assistant anywhere.
  - **Inline Screen Microphones**: Integrated directly alongside search boxes and action bars (Quran search & page jump, Surah Reader quick command/tafsir lookup, Hadith search, Adhkar/Counter voice increment, Prayer city/method lookup, Audio Library reciter/surah play/download, Mamo AI prompt input, Pro code entry, and Admin forms).
- **Voice Assistant Sheet & Dedicated Hub UI**:
  - Live partial speech transcript banner updated while speaking (`عرض الكلام مباشرة`).
  - Clear four-state status pill: **Ready**, **Listening (جاري الاستماع)**, **Processing / Thinking (جاري الفهم والمعالجة)**, **Speaking Reply (جاري التحدث)**.
  - Scrollable RTL conversation history preserving session context, displaying structured action cards (e.g., search results, prayer times summary, field-fill preview) with one-tap **Read Aloud / Replay**, **Stop Audio/Recording**, **Retry**, and **Clear Session** controls.
  - Inline **Confirmation Card** before any write, edit, reset, or delete action with clear Arabic summary and **تأكيد التنفيذ** / **إلغاء** buttons (plus spoken confirmation prompt).
  - Offline Model & Resource Drawer showing device RAM tier, recommended model (`Rule NLU + Offline ASR`, `Tiny 39M / Base 74M ASR`, `Qwen/Llama 1B-3B Q4 GGUF`), required storage MB, one-tap download/verify/delete controls, audio recording privacy toggle (off by default—audio discarded immediately after transcription), and ASR quality/speed preset.

---

## 3. Key Product Decisions & Trade-Offs

- **Decision 1 — Hybrid Offline Speech & NLU Architecture**
  - *Chosen Approach*: Bundle a lightweight native inference bridge + high-precision Arabic Rule/Fuzzy Domain NLU engine (supporting MSA, common Levantine/Gulf/Egyptian colloquial phrasing, spoken Arabic numerals such as *"خمسة وعشرين"* / *"٢٥"*, and Islamic domain vocabulary) alongside an on-demand `ModelStorageManager` for local Whisper/Sherpa-ONNX ASR and `llama.cpp` GGUF weights.
  - *Why*: Keeps APK installation lean, guarantees immediate offline Arabic command execution even before large weights are downloaded, and respects Google Play integrity rules (only data model weights are downloaded at runtime—all native libraries ship inside the signed APK).
  - *Alternatives Considered*: Pre-bundling 500MB+ ASR and LLM weights inside APK assets (rejected due to excessive APK bloat and slow installs on mid-range phones) or cloud-only speech APIs (violates strict offline requirement).

- **Decision 2 — Non-Destructive Room SQLite Extension**
  - *Chosen Approach*: Keep all 14 existing Room tables (`cached_surahs`, `cached_ayahs`, `cached_hadiths`, `cached_adhkar`, `cached_prayers`, etc.) untouched, and add three dedicated Room entities (`voice_model_registry`, `voice_conversation_history`, `voice_activity_logs`) via a clean `MIGRATION_4_5` database migration plus DataStore preferences for TTS, privacy, and ASR speed settings.
  - *Why*: Preserves all existing offline Quran, Hadith, Adhkar, and Prayer caches with zero data loss while storing local assistant history, downloaded model checksums/sizes, and audited command logs offline in SQLite.

- **Decision 3 — Strict Tool-Execution Gateway (Zero Raw SQL / Shell)**
  - *Chosen Approach*: Both the Rule NLU parser and the local `llama.cpp` JSON extractor produce a typed `VoiceIntentEnvelope` (`actionId`, normalized typed parameters, confidence score, sensitivity level). An application-layer `VoiceCommandExecutor` validates parameter bounds, verifies current user/admin permissions, enforces confirmation for mutations/deletions, and invokes existing ViewModels/Repositories directly.
  - *Why*: Eliminates SQL injection, unintended data wipes, and unauthorized privilege escalation regardless of speech misrecognition or LLM hallucination.

- **Decision 4 — Adaptive Memory & Battery Lifecycle**
  - *Chosen Approach*: Inspect `ActivityManager.MemoryInfo` at startup to classify device RAM (`LOW <= 3GB`, `MEDIUM 4–6GB`, `HIGH >= 8GB`), recommend compatible quantized GGUF sizes, auto-unload heavy LLM contexts after idle timeout or `onTrimMemory`, and release `AudioRecord` / `SpeechRecognizer` / `TextToSpeech` locks immediately when stopped or backgrounded.
  - *Why*: Prevents OOM crashes and thermal drain on mid-range Android devices.

---

## 4. Technical Architecture & Data Strategy

### Architecture & Component Diagram

```text
┌─────────────────────────────────────────────────────────────────────────────┐
│                        MAMO ISLAM Compose UI Layer                          │
│  ┌──────────────────────┐   ┌────────────────────────────────────────────┐  │
│  │ Screen Inline Mics   │   │ Floating 3D Mic Orb + Assistant Sheet/Hub │  │
│  │ (Quran/Prayer/Hadith │   │ (Live Waveform, Partial Text, TTS Bar,    │  │
│  │  Adhkar/Counter/Admin)│   │  Confirm Action Card, Model Manager UI)   │  │
│  └──────────┬───────────┘   └─────────────────────┬──────────────────────┘  │
└─────────────┼─────────────────────────────────────┼─────────────────────────┘
              │ Active ScreenContext & Field Targets │ Shared VoiceUiState
              ▼                                     ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                   Shared OfflineVoiceAssistantCoordinator                   │
│  ┌──────────────────┐   ┌───────────────────┐   ┌────────────────────────┐  │
│  │ AudioCapture &   │   │ Local ASR Router  │   │ Arabic TextToSpeech    │  │
│  │ RMS Waveform     │──▶│ (Offline Whisper/ │   │ Engine (Numbers,       │  │
│  │ (16kHz PCM +     │   │  Sherpa-ONNX /    │◀──│ Results, Clarify,      │  │
│  │  VAD Chunking)   │   │  System Offline)  │   │  Stop/Replay)          │  │
│  └──────────────────┘   └─────────┬─────────┘   └────────────────────────┘  │
└───────────────────────────────────┼─────────────────────────────────────────┘
                                    │ Transcript + Conversation Context
                                    ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                    Hybrid Arabic NLU & Tool Dispatch Layer                  │
│  ┌───────────────────────────────┐   ┌───────────────────────────────────┐  │
│  │ Arabic Rule & Colloquial NLU  │   │ Optional llama.cpp GGUF Engine    │  │
│  │ (Spoken Numbers, Surah/Ayah,  │◀─▶│ (RAM-gated Context, JSON Intent   │  │
│  │  Islamic Terms, Screen Slots) │   │  Extraction & Natural Q&A)        │  │
│  └──────────────┬────────────────┘   └─────────────────┬─────────────────┘  │
│                 └──────────────────┬───────────────────┘                    │
│                                    ▼                                        │
│  ┌───────────────────────────────────────────────────────────────────────┐  │
│  │              Safe VoiceCommandExecutor (Tool Service Layer)           │  │
│  │ • Validates Intent Schema & Bounds (No Raw SQL / No Shell Exec)       │  │
│  │ • Enforces Role Guard (Admin / Pro / Guest Restrictions)              │  │
│  │ • Gates Edits/Deletes/Resets behind Confirmation Dialog               │  │
│  └──────┬───────────────────┬───────────────────┬───────────────────┬────┘  │
└─────────┼───────────────────┼───────────────────┼───────────────────┼───────┘
          ▼                   ▼                   ▼                   ▼
┌─────────────────┐ ┌──────────────────┐ ┌────────────────┐ ┌─────────────────┐
│ Existing Feature│ │ Room SQLite DB   │ │ Model Storage  │ │ Navigation &    │
│ ViewModels &    │ │ (+Voice Tables:  │ │ Manager        │ │ Screen Form     │
│ Repositories    │ │ Logs/History/Reg)│ │ (Internal App  │ │ Field Autofill  │
│ (Quran/Prayer/  │ │                  │ │ Files, SHA-256 │ │ Bus             │
│ Adhkar/Admin)   │ │                  │ │ Verified)      │ │                 │
└─────────────────┘ └──────────────────┘ └────────────────┘ └─────────────────┘
```

### Data Model & State Strategy
- **Room SQLite Extensions (Additive `MIGRATION_4_5`)**:
  - `voice_model_registry`: Tracks installed ASR and GGUF models (`modelId`, `kind`, `displayNameAr`, `sizeBytes`, `requiredRamMb`, `localPath`, `sha256`, `isDownloaded`, `isActive`, `updatedAtMillis`).
  - `voice_conversation_history`: Persists multi-turn session transcripts, detected screen context, structured JSON intent metadata, and spoken response text.
  - `voice_activity_logs`: Immutable local audit trail of voice commands (`timestampMillis`, `screenContext`, `actionType`, `summaryAr`, `executionStatus`, `confirmedByUser`) viewable inside the assistant log drawer.
- **DataStore Voice Preferences**: Stores `voiceAutoSpeakEnabled`, `voiceTtsSpeechRate`, `voiceAsrQualityPreset` (`FAST`, `BALANCED`, `ACCURATE`), `voiceSaveAudioRecordings` (`false` by default for privacy), `activeAsrModelId`, and `activeLlmModelId`.
- **Voice UI State Machine**: Sealed/structured state representing `IDLE`, `LISTENING(rmsDb, partialText, durationSec)`, `THINKING(stageLabel)`, `AWAITING_CONFIRMATION(pendingAction)`, `SPEAKING(replyText)`, and `ERROR(reason, retryAction)`.

### Interactive Component & State Mapping
- **Permissions & Audio Pipeline**: Requests `RECORD_AUDIO` at runtime using Jetpack Compose `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())` before opening `AudioRecord` / offline `SpeechRecognizer`. Streams 16kHz mono PCM frames in chunks with Voice Activity Detection (silence segmentation for long recordings) and computes normalized RMS energy to animate the 3D orb waveform without blocking the Main thread. Audio buffers remain ephemeral in memory unless the user explicitly enables saving recordings.
- **Arabic Normalization, Spoken Numbers & Screen Slot Filling**: Normalizes Arabic diacritics, Alef/Ta-Marbuta/Ya variants, converts spoken Arabic numerals (e.g., *"واحد وعشرين"*, *"ثلاثمئة"*, *"مية وخمسة"*) to integers, maps colloquial phrases (*"وديني على"*, *"شغلي"*, *"دورلي على"*, *"اقرالي"*) to canonical intents, and populates active screen text inputs (e.g., `quran_search_field`, `hadith_search_field`, `pro_code_input`, `admin_invite_email_input`, `mamo_ai_input`, page jump input) cleanly via a shared screen-context state channel.
- **Role & Confirmation Safeguards**:
  - Read/search/navigation/play actions (open Surah/Page, search Hadith, switch reciter, read today's prayer times or daily advice, scroll/next page) run immediately after intent verification and speak clear Arabic confirmations/results.
  - Mutations, edits, resets, and deletions (resetting Tasbeeh/Quran counter, toggling/clearing bookmarks, changing prayer city/calculation method, toggling notifications, creating/deleting Admin invites, toggling Pro users, publishing announcements, deleting downloaded audio/models) require an explicit user tap/confirmation on the Confirmation Card and log every execution into `voice_activity_logs`.
- **On-Device Model Manager & APK Verification**: Supports downloading, verifying storage headroom, pausing/canceling, and activating quantized local ASR/LLM models in `filesDir/voice_models` with automatic memory-pressure unloading, plus full unit and Robolectric tests covering Arabic NLU parsing, spoken number conversion, screen-context field filling, confirmation/permission gates, offline airplane-mode simulation, Room migration 4->5, TTS/ASR lifecycle, and debug APK compilation.
