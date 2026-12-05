// Cloudflare Workers + Durable Objects WebSocket Room Client for Web PWA

export const DEFAULT_ROOM_RELAY_URL = "https://party-games-relay.natevanwho.workers.dev";
export const DEFAULT_GUEST_PWA_BASE_URL = "https://natevanwho.github.io/Party-Games/";
export const ROOM_SESSION_STORAGE_KEY = "party_games_room_session_v1";

export function normalizeRelayHttpUrl(raw) {
  const trimmed = String(raw ?? "").trim().replace(/\/+$/, "");
  if (!trimmed) return "";
  if (/^wss:\/\//i.test(trimmed)) return "https://" + trimmed.slice(6);
  if (/^ws:\/\//i.test(trimmed)) return "http://" + trimmed.slice(5);
  if (/^https?:\/\//i.test(trimmed)) return trimmed;
  if (/^(localhost|127\.0\.0\.1|10\.|192\.168\.)/i.test(trimmed)) return `http://${trimmed}`;
  return `https://${trimmed}`;
}

export function relayHttpToWsUrl(httpBase) {
  const clean = normalizeRelayHttpUrl(httpBase);
  if (!clean) return "";
  return clean.replace(/^http:/i, "ws:").replace(/^https:/i, "wss:");
}

export function compactRelayParam(relayUrl) {
  const clean = normalizeRelayHttpUrl(relayUrl);
  if (!clean) return "";
  return clean.replace(/^https:\/\//i, "");
}

export function buildGuestJoinUrl({ guestBaseUrl, roomCode, relayUrl }) {
  const fallbackBase =
    typeof window !== "undefined" && /^https?:$/i.test(window.location.protocol)
      ? `${window.location.origin}${window.location.pathname}`
      : DEFAULT_GUEST_PWA_BASE_URL;
  const baseRaw = String(guestBaseUrl || "").trim() || fallbackBase;
  const cleanBase = baseRaw.split("?")[0].split("#")[0];
  const params = new URLSearchParams();
  params.set("room", String(roomCode || "").toUpperCase());
  const compactRelay = compactRelayParam(relayUrl);
  if (compactRelay) {
    params.set("r", compactRelay);
  }
  return `${cleanBase}?${params.toString()}`;
}

export function saveRoomSession(session) {
  try {
    if (typeof sessionStorage === "undefined") return;
    if (!session || !session.roomCode || !session.token) {
      sessionStorage.removeItem(ROOM_SESSION_STORAGE_KEY);
      return;
    }
    sessionStorage.setItem(ROOM_SESSION_STORAGE_KEY, JSON.stringify(session));
  } catch {
    // Ignore storage unavailability
  }
}

export function loadRoomSession() {
  try {
    if (typeof sessionStorage === "undefined") return null;
    const raw = sessionStorage.getItem(ROOM_SESSION_STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw);
    if (!parsed?.roomCode || !parsed?.token) return null;
    return parsed;
  } catch {
    return null;
  }
}

export function clearRoomSession() {
  try {
    if (typeof sessionStorage === "undefined") return;
    sessionStorage.removeItem(ROOM_SESSION_STORAGE_KEY);
  } catch {
    // Ignore
  }
}

export async function createCloudflareRoom({ relayUrl, gameType, hostName }) {
  const httpBase = normalizeRelayHttpUrl(relayUrl);
  if (!httpBase) {
    throw new Error("Enter your Cloudflare Worker URL in Room Relay Settings first.");
  }
  const response = await fetch(`${httpBase}/rooms`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ gameType, hostName })
  });
  const payload = await response.json().catch(() => ({}));
  if (!response.ok) {
    throw new Error(payload?.error || `Could not create room (HTTP ${response.status}).`);
  }
  return payload; // { roomCode, hostToken, hostPlayerId }
}

export async function lookupCloudflareRoom({ relayUrl, roomCode }) {
  const httpBase = normalizeRelayHttpUrl(relayUrl);
  const code = String(roomCode || "").trim().toUpperCase();
  if (!httpBase) {
    throw new Error("Room Relay URL is missing. Ask the Host to share the QR link or configure it in Relay Settings.");
  }
  if (!code) {
    throw new Error("Enter the 4-letter room code first.");
  }
  const response = await fetch(`${httpBase}/rooms/${encodeURIComponent(code)}`);
  if (response.status === 404) {
    throw new Error(`Room "${code}" was not found or has ended.`);
  }
  const data = await response.json().catch(() => null);
  if (!response.ok || !data?.exists) {
    throw new Error(`Room "${code}" is unavailable.`);
  }
  return data;
}

export class PartyRoomSocketClient {
  constructor({ onStatusChange, onWelcome, onState, onError, onRoomEnded }) {
    this.onStatusChange = onStatusChange;
    this.onWelcome = onWelcome;
    this.onState = onState;
    this.onError = onError;
    this.onRoomEnded = onRoomEnded;
    this.ws = null;
    this.pingTimer = null;
    this.reconnectTimer = null;
    this.intentionalClose = false;
    this.params = null;
    this.reconnectAttempt = 0;
  }

  connect({ relayUrl, roomCode, token = null, joinName = null, reclaim = false }) {
    this.disconnect({ keepIntentional: false });
    this.intentionalClose = false;
    this.params = {
      relayUrl: normalizeRelayHttpUrl(relayUrl),
      roomCode: String(roomCode || "").trim().toUpperCase(),
      token,
      joinName,
      reclaim
    };
    this._openSocket();
  }

  _openSocket() {
    if (!this.params || this.intentionalClose) return;
    const wsBase = relayHttpToWsUrl(this.params.relayUrl);
    if (!wsBase) {
      this.onStatusChange?.("error", "Relay URL missing.");
      return;
    }

    const q = new URLSearchParams({ room: this.params.roomCode });
    if (this.params.token) {
      q.set("token", this.params.token);
    }

    this.onStatusChange?.(this.reconnectAttempt > 0 ? "reconnecting" : "connecting", "");

    const ws = new WebSocket(`${wsBase}/ws?${q.toString()}`);
    this.ws = ws;

    ws.addEventListener("open", () => {
      if (this.ws !== ws) return;
      this.reconnectAttempt = 0;
      this.onStatusChange?.("connected", "");
      if (!this.params.token && this.params.joinName) {
        this.send({
          type: "JOIN",
          name: this.params.joinName,
          reclaim: Boolean(this.params.reclaim)
        });
      }
      this.pingTimer = setInterval(() => {
        if (this.ws?.readyState === WebSocket.OPEN) {
          this.send({ type: "PING" });
        }
      }, 25000);
    });

    ws.addEventListener("message", (event) => {
      if (this.ws !== ws) return;
      let msg;
      try {
        msg = JSON.parse(event.data);
      } catch {
        return;
      }
      if (msg.type === "WELCOME") {
        this.params.token = msg.token;
        this.onWelcome?.(msg);
      } else if (msg.type === "ROOM_STATE") {
        this.onState?.(msg.state);
      } else if (msg.type === "ERROR") {
        this.onError?.(msg.message || "Room error", msg.code || "");
      } else if (msg.type === "ROOM_ENDED") {
        this.intentionalClose = true;
        this.onRoomEnded?.(msg.reason || "Room ended.");
      }
    });

    ws.addEventListener("close", () => {
      if (this.pingTimer) {
        clearInterval(this.pingTimer);
        this.pingTimer = null;
      }
      if (this.ws !== ws || this.intentionalClose) return;
      this.onStatusChange?.("reconnecting", "Reconnecting to room...");
      const delay = Math.min(6000, 750 * Math.pow(1.6, this.reconnectAttempt));
      this.reconnectAttempt += 1;
      this.reconnectTimer = setTimeout(() => this._openSocket(), delay);
    });

    ws.addEventListener("error", () => {
      // close event handles reconnect messaging
    });
  }

  reconnectNowIfNeeded() {
    if (!this.params || this.intentionalClose) return;
    if (this.ws && this.ws.readyState === WebSocket.OPEN) {
      this.send({ type: "PING" });
      return;
    }
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer);
      this.reconnectTimer = null;
    }
    this._openSocket();
  }

  send(payload) {
    if (!this.ws || this.ws.readyState !== WebSocket.OPEN) return false;
    this.ws.send(JSON.stringify(payload));
    return true;
  }

  disconnect({ keepIntentional = true } = {}) {
    if (keepIntentional) {
      this.intentionalClose = true;
      this.params = null;
    }
    if (this.pingTimer) {
      clearInterval(this.pingTimer);
      this.pingTimer = null;
    }
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer);
      this.reconnectTimer = null;
    }
    if (this.ws) {
      try {
        this.ws.close(1000, "Client closed");
      } catch {
        // Ignore
      }
      this.ws = null;
    }
  }
}
