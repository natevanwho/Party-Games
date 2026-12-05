# Party Games — Free Cloudflare Workers + Durable Objects Relay

This lightweight WebSocket relay powers **Own-Device QR Room Mode** for **Just One** and **Act Your Age** across Android and the Web PWA on Cloudflare's `$0/month` Free plan (with SQLite-backed Durable Objects and WebSocket Hibernation).

## One-Time Setup (~2 Minutes)

1. Install dependencies / log in to your free Cloudflare account:
   ```bash
   npx wrangler login
   ```
2. Deploy the Worker + Durable Object from this `cloudflare-relay/` folder:
   ```bash
   npx wrangler deploy
   ```
3. Copy the printed URL (for example `https://party-games-relay.<your-subdomain>.workers.dev`).
4. Paste that URL once into **Room Relay Settings** inside the Android app or Web PWA (on Just One / Act Your Age setup or Join Room). Every Host and Guest can then open and join QR rooms immediately with zero accounts or logins.

## Run Relay Logic Tests Locally

```bash
npm test
```
