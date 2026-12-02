# Party Games — iOS Safari Companion PWA

This folder contains a self-contained Progressive Web App (PWA) version of **Party Games** (**Imposter**, **Just One**, and **Empire**) tailored for **iPhone / iPad Safari**, while leaving the native Android project untouched.

## What's Included
- **Imposter**: Circle seating order, Words & Questions modes, iOS-safe Press & Hold reveal, starter highlighting, discussion timer, voting, and results.
- **Just One**: Separate single-word deck, dynamic deck length (`Auto 13 / 2× if 8+`, `Classic 13`, `2 Turns Each`), typo-tolerant duplicate clue cancellation, Paper & Pass-and-Play modes, and non-penalizing Correct / Skipped / Wrong counting.
- **Empire**: Player-given name entry with privacy mask toggle, 3 host fake names, shuffled read-out board with distinct coral fake-name highlights, and tap-to-mark-off tracking.
- **Offline Built-In Packs + Manual AI Refresh**: All 18 built-in packs and custom packs are stored offline via Service Worker + IndexedDB. Manual AI pack creation/refresh works with either:
  1. Deploying `/web-pwa` to Vercel with `GEMINI_API_KEY` set in project environment variables (handled by `api/gemini.js`), OR
  2. Entering your Gemini API key locally in **Packs -> AI Settings** when using static hosting (Netlify Drop, Cloudflare Pages, GitHub Pages).

## Deploy & Install on iPhone (iOS Safari)

1. Host the `web-pwa/` folder over **HTTPS** (required by iOS Safari for Service Workers and offline Home Screen PWAs):
   - **Vercel**: Set Root Directory to `web-pwa`, optionally add `GEMINI_API_KEY` in Environment Variables, and deploy.
   - **Netlify / Cloudflare Pages / GitHub Pages**: Publish the `web-pwa/` directory directly.
2. Open the deployed HTTPS URL in **Safari on iPhone**.
3. Tap the **Share** button (`□↑`) -> **Add to Home Screen**.
4. Launch **Party Games** from your Home Screen for full-screen, offline-ready pass-and-play!

## Local Preview & Tests

```bash
# Run logic unit tests
node --test web-pwa/tests/game-logic.test.mjs

# Preview locally over http://localhost:4173
npx serve web-pwa -p 4173
```
