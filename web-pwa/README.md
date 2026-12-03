# Party Games — iOS Safari Companion PWA

This folder contains a self-contained Progressive Web App (PWA) version of **Party Games** with 1:1 feature parity across all 5 pass-and-play games (**Imposter**, **Just One**, **Empire**, **Mafia**, and **Act Your Age**) tailored for **iPhone / iPad Safari**.

## What's Included
- **Imposter**: Circle seating order, Words & Questions modes, iOS-safe Press & Hold reveal, starter highlighting, discussion timer, voting, and in-game rules menu.
- **Just One**: Separate single-word deck, dynamic deck length (`Auto 13 / 2× if 8+`, `Classic 13`, `2 Turns Each`), official 3-player 2-clue mode, typo-tolerant duplicate clue cancellation, Paper & Pass-and-Play modes, and non-penalizing scoring.
- **Empire**: Player-given name entry with privacy mask toggle, 3 host fake names, shuffled read-out board with distinct coral fake-name highlights, and tap-to-mark-off tracking.
- **Mafia**: 4+ players + dedicated Moderator Console, Doctor & Detective core roles, Godfather/Jester/Mayor add-ins, Day timer, and full role reveal + round timeline.
- **Act Your Age**: 1–100 non-repeating secret age deck, 5-card question hands, secret question pick before group Q&A read-out, 1–100 keypad guessing, tie & exact-age bonus scoring, and 160 built-in questions.
- **Zero-Key GitHub Catalog Sync**: Automatically syncs weekly Friday drops (`catalog.json`) directly from `natevanwho/Party-Games` (or any custom `owner/repo` / `https://` URL configured in Packs).

## Deploy Free to GitHub Pages & Install on iPhone

1. In your GitHub repo (`natevanwho/Party-Games`), go to **Settings -> Pages -> Build and deployment** and set **Source** to **GitHub Actions**.
2. Push to `main` (or trigger **Deploy Party Games PWA to GitHub Pages** under **Actions**).
3. Open `https://natevanwho.github.io/Party-Games/` in **Safari on iPhone**.
4. Tap the **Share** button (`□↑`) -> **Add to Home Screen**.

## Local Preview & Tests

```bash
# Run logic unit tests
node --test web-pwa/tests/game-logic.test.mjs

# Preview locally over http://localhost:4173
npx serve web-pwa -p 4173
```
