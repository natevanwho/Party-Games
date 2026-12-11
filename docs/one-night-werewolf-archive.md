# One Night Ultimate Werewolf — Archived Design & Code Inventory

> **Status:** Hidden from the Android and Web PWA Home screens as of **2026-12-11**.  
> **Reason:** The current single-device pass-around + voice narrator design introduces setup/audio friction for users (especially voice setup/playback requirements in the Web PWA and TTS pacing during single-phone pass-and-play). All logic, UI screens, voice helpers, and unit tests remain preserved in the codebase for future iteration.

---

## 1. Preserved Implementation Overview

### Core Rules & Game Mechanics
- **Deck Sizing:** Always `N + 3` total cards (`3–10` players + `3` center cards), with `recommendedWerewolfCounts(playerCount)` presets and `validateWerewolfSetup`.
- **Canonical Night Wake Order:**  
  `WEREWOLF` -> `MINION` -> `SEER` -> `ROBBER` -> `TROUBLEMAKER` -> `DRUNK` -> `INSOMNIAC`.
- **Pass-Around Night Architecture:**
  - Two-stage Night loop so players without active powers (`Villager`, `Tanner`, `Hunter`, `Insomniac` during Pass 1) still tap two face-down decoy seals so nobody can tell by tap sounds who has a real action.
  - Pass 2 (`MORNING_CHECK`) gives the `Insomniac` a real final-role check while other players tap a quick morning check.
- **Deterministic Swap Resolution (`resolveCanonicalNightSwaps`):**
  Applies `Robber -> Troublemaker -> Drunk` swaps in canonical order regardless of table seating order so final `currentRole` and `centerCards` always stay accurate.
- **Day Timer, Role Reference Drawer & Secret Voting:**
  - Configurable Day discussion timer (`3–10 min` presets).
  - Majority vote (`2+` votes required; tied top players all die; if everyone gets 1 vote, nobody dies).
  - **Hunter chain:** Eliminated Hunter drags their vote target down with them.
  - **Win conditions:** `VILLAGE` (Werewolf dies, or no Werewolves in player hands and nobody dies), `TANNER_SOLO` (Tanner dies without Werewolf dying), `TANNER_AND_VILLAGE` (both Tanner and Werewolf die), `WEREWOLF` (Werewolf survives and Tanner doesn't win alone).

### Voice Narrator Implementation (Why It Was Friction-Heavy)
- **Android (`app/src/main/java/com/example/audio/WerewolfVoiceHost.kt`):**
  - Uses Firebase AI Logic (`gemini-3.1-flash-tts-preview`, Charon voice) with disk/memory PCM caching and automatic fallback to system `TextToSpeech` (made lazy in `speakFallbackAndWait` while archived so it doesn't initialize TTS on app launch).
- **Web PWA (`web-pwa/src/werewolf-voice.js`):**
  - Requires users to supply their own Gemini API key in browser storage for Charon voice synthesis (`gemini-3.1-flash-tts-preview`), falling back to browser `speechSynthesis` + silent pause countdown. Requiring an API key or relying on inconsistent browser `speechSynthesis` voices creates friction for casual party hosts.

---

## 2. Preserved Files in Repo

### Android (Kotlin / Jetpack Compose)
- `app/src/main/java/com/example/data/model/WerewolfModels.kt` — Roles, presets, swap resolver, voting & win evaluator
- `app/src/main/java/com/example/audio/WerewolfVoiceHost.kt` — Gemini Charon TTS + lazy Android TTS fallback
- `app/src/main/java/com/example/ui/viewmodel/OneNightWerewolfViewModel.kt` — Setup, night cue timers, swaps, day timer, voting
- `app/src/main/java/com/example/ui/screens/OneNightWerewolfSetupScreen.kt` — Player circle, deck builder, voice/cue settings
- `app/src/main/java/com/example/ui/screens/OneNightWerewolfPlayScreen.kt` — Role reveal, day debate, secret voting, results reveal
- `app/src/main/java/com/example/ui/screens/OneNightWerewolfNightScreen.kt` — Interactive table night turns + decoy seals
- `app/src/main/java/com/example/ui/ImposterPartyApp.kt` — Preserved `AppRoutes.WEREWOLF_SETUP` and `AppRoutes.WEREWOLF_PLAY` composables
- `app/src/test/java/com/example/GameLogicTest.kt` — Active unit tests covering N+3 deck math, swap order, Hunter chain, and Tanner win conditions

### Web PWA (JavaScript)
- `web-pwa/src/logic.js` — `WerewolfRole`, `WerewolfWinningSide`, `dealWerewolfGame`, `resolveCanonicalNightSwaps`, `evaluateWerewolfGameResult`
- `web-pwa/src/werewolf-voice.js` — Gemini Charon audio synthesis/decoding, prewarm cue builder, Web Speech fallback
- `web-pwa/src/storage.js` — Persisted `werewolfVoiceConfig` defaults
- `web-pwa/src/views/werewolf.js` — Setup, reveal, night pass, day debate, voting, results screens
- `web-pwa/src/views/components.js` — Preserved `GUIDE_COPY.werewolf` How-to-Play guide
- `web-pwa/src/icons.js` & `web-pwa/styles.css` — Preserved `badgeWerewolf` and `.game-badge.werewolf` styling
- `web-pwa/tests/game-logic.test.mjs` — Active unit tests for presets, swap chains, wins, and voice helpers

---

## 3. How to Re-Enable or Redesign Later

### Quick Re-Enable (Current Version As-Is)
1. **Android:** Add `onOpenWerewolf: () -> Unit` + the `DashboardGameCard` back in `HomeDashboardScreen.kt` and pass `onOpenWerewolf = { navController.navigate(AppRoutes.WEREWOLF_SETUP) }` in `ImposterPartyApp.kt`.
2. **Web PWA:** Restore the `<div class="card clickable" data-open-game="werewolf">` card in `web-pwa/src/views/home.js` (`badgeWerewolf`) and remove the `route === "werewolf" ? "home" : route` guard in `web-pwa/src/app.js`.

### Recommended Redesign Ideas for Future V2
1. **Replace user-key TTS with pre-recorded MP3/OGG narration cues or pure Silent Mode:** Bundle static narrator audio files locally in `res/raw/` and `web-pwa/audio/` instead of asking players for a Gemini API key or fighting inconsistent device TTS voices.
2. **QR Room / Simultaneous Own-Device Night Mode:** Using the existing Cloudflare Worker room architecture, every player uses their own phone at Night (`Eyes closed, phone face-down until your screen buzzes/flashes`) or plays via silent room prompts—eliminating single-phone passing noise and decoy delays completely!
