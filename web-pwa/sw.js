const CACHE_NAME = "party-games-pwa-__PWA_CACHE_VERSION__";
const PRECACHE_URLS = [
  "./",
  "./index.html",
  "./styles.css",
  "./manifest.webmanifest",
  "./icons/apple-touch-icon-180.png",
  "./icons/icon-192.png",
  "./icons/icon-512.png",
  "./icons/icon-maskable-512.png",
  "./src/app.js",
  "./src/catalog.js",
  "./src/logic.js",
  "./src/qr.js",
  "./src/game-stings.js",
  "./src/room-chime.js",
  "./src/room-client.js",
  "./src/storage.js",
  "./src/sync.js",
  "./src/werewolf-voice.js",
  "./src/icons.js",
  "./src/views/components.js",
  "./src/views/home.js",
  "./src/views/imposter.js",
  "./src/views/just-one.js",
  "./src/views/empire.js",
  "./src/views/mafia.js",
  "./src/views/act-your-age.js",
  "./src/views/herd-mentality.js",
  "./src/views/blank-slate.js",
  "./src/views/werewolf.js",
  "./src/views/scorecard.js",
  "./src/views/grouping-tool.js",
  "./src/views/packs.js",
  "./src/views/room.js"
];

self.addEventListener("install", (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => cache.addAll(PRECACHE_URLS))
  );
  self.skipWaiting();
});

self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(
        keys.map((key) => (key === CACHE_NAME ? Promise.resolve() : caches.delete(key)))
      )
    )
  );
  self.clients.claim();
});

async function networkFirstWithTimeout(request, cacheKeyOverride = null, timeoutMs = 4500) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    const response = await fetch(request.url, {
      cache: "no-store",
      signal: controller.signal
    });
    clearTimeout(timer);
    if (response && response.ok) {
      const copy = response.clone();
      caches.open(CACHE_NAME).then((cache) => cache.put(cacheKeyOverride || request, copy));
      return response;
    }
  } catch {
    clearTimeout(timer);
  }
  const cached =
    (await caches.match(request)) ||
    (cacheKeyOverride ? await caches.match(cacheKeyOverride) : null);
  if (cached) return cached;
  return fetch(request);
}

self.addEventListener("fetch", (event) => {
  const { request } = event;
  if (request.method !== "GET") return;
  const url = new URL(request.url);

  // Never intercept cross-origin requests (e.g. raw.githubusercontent.com)
  if (url.origin !== self.location.origin) {
    return;
  }

  // Navigation requests & app shell/code/catalog use network-first with fast offline fallback
  if (request.mode === "navigate") {
    event.respondWith(networkFirstWithTimeout(request, "./index.html"));
    return;
  }

  if (
    url.pathname.endsWith("/catalog.json") ||
    url.pathname.endsWith(".js") ||
    url.pathname.endsWith(".css") ||
    url.pathname.endsWith(".webmanifest") ||
    url.pathname.endsWith(".html")
  ) {
    event.respondWith(networkFirstWithTimeout(request));
    return;
  }

  // Stale-while-revalidate for static icon images
  event.respondWith(
    caches.match(request).then((cached) => {
      const networkFetch = fetch(request)
        .then((response) => {
          if (response && response.ok) {
            const copy = response.clone();
            caches.open(CACHE_NAME).then((cache) => cache.put(request, copy));
          }
          return response;
        })
        .catch(() => cached);
      return cached || networkFetch;
    })
  );
});
