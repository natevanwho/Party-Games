import {
  applyRoomCommand,
  createInitialRoomState,
  generateRoomCode,
  joinOrReconnectSeat,
  projectRoomForSeat
} from "./room-engine.js";

const ROOM_TTL_MS = 4 * 60 * 60 * 1000;

function corsHeaders(extra = {}) {
  return {
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type",
    ...extra
  };
}

function jsonResponse(payload, status = 200) {
  return new Response(JSON.stringify(payload), {
    status,
    headers: corsHeaders({ "Content-Type": "application/json" })
  });
}

export class PartyRoomDurableObject {
  constructor(state, env) {
    this.state = state;
    this.env = env;
    this.room = null;
  }

  async loadRoom() {
    if (!this.room) {
      this.room = (await this.state.storage.get("room")) ?? null;
    }
    return this.room;
  }

  async saveRoom() {
    if (this.room) {
      await this.state.storage.put("room", this.room);
      await this.state.storage.setAlarm(Date.now() + ROOM_TTL_MS);
    }
  }

  async alarm() {
    const room = await this.loadRoom();
    if (!room) return;
    if (Date.now() - (room.lastActivityAt || 0) >= ROOM_TTL_MS - 1000) {
      for (const ws of this.state.getWebSockets()) {
        try {
          ws.close(1000, "Room expired after inactivity");
        } catch {
          // Ignore closed socket
        }
      }
      await this.state.storage.deleteAll();
      this.room = null;
    }
  }

  broadcastState() {
    if (!this.room) return;
    for (const ws of this.state.getWebSockets()) {
      const meta = ws.deserializeAttachment() || {};
      if (!meta.playerId) continue;
      try {
        const projection = projectRoomForSeat(this.room, meta.playerId);
        ws.send(JSON.stringify({ type: "ROOM_STATE", state: projection }));
      } catch {
        // Ignore broken sockets; webSocketClose handles cleanup
      }
    }
  }

  sendError(ws, message, code = "BAD_REQUEST") {
    try {
      ws.send(JSON.stringify({ type: "ERROR", message, code }));
    } catch {
      // Ignore closed socket
    }
  }

  async fetch(request) {
    const url = new URL(request.url);

    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: corsHeaders() });
    }

    if (request.method === "POST" && url.pathname === "/init") {
      const body = await request.json().catch(() => ({}));
      const roomCode = String(body.roomCode || "").toUpperCase();
      if (!roomCode) return jsonResponse({ error: "Missing roomCode" }, 400);

      const existing = await this.loadRoom();
      if (existing && existing.status !== "ENDED" && Date.now() - existing.createdAt < ROOM_TTL_MS) {
        return jsonResponse({ error: "Room code collision", collision: true }, 409);
      }

      this.room = createInitialRoomState({
        roomCode,
        gameType: body.gameType,
        hostName: body.hostName
      });
      await this.saveRoom();
      return jsonResponse({
        roomCode: this.room.roomCode,
        hostToken: this.room.hostToken,
        hostPlayerId: this.room.hostPlayerId
      });
    }

    if (request.method === "GET" && url.pathname === "/info") {
      const room = await this.loadRoom();
      if (!room || room.status === "ENDED") {
        return jsonResponse({ exists: false }, 404);
      }
      return jsonResponse({
        exists: true,
        roomCode: room.roomCode,
        gameType: room.gameType,
        status: room.status,
        playerCount: room.seats.length,
        hostName: room.seats[0]?.playerName ?? "Host"
      });
    }

    if (request.headers.get("Upgrade")?.toLowerCase() === "websocket") {
      const room = await this.loadRoom();
      if (!room || room.status === "ENDED") {
        return new Response("Room not found or ended", { status: 404, headers: corsHeaders() });
      }

      const pair = new WebSocketPair();
      const [client, server] = Object.values(pair);
      const token = url.searchParams.get("token") || "";
      let attached = { playerId: null, token: null };

      if (token) {
        const matchedSeat = room.seats.find((s) => s.playerToken === token);
        if (matchedSeat) {
          matchedSeat.connected = true;
          attached = { playerId: matchedSeat.playerId, token: matchedSeat.playerToken };
          await this.saveRoom();
        }
      }

      this.state.acceptWebSocket(server);
      server.serializeAttachment(attached);

      if (attached.playerId) {
        const seat = room.seats.find((s) => s.playerId === attached.playerId);
        server.send(
          JSON.stringify({
            type: "WELCOME",
            roomCode: room.roomCode,
            playerId: seat.playerId,
            token: seat.playerToken,
            isHost: seat.isHost
          })
        );
        this.broadcastState();
      }

      return new Response(null, { status: 101, webSocket: client });
    }

    return jsonResponse({ error: "Not found" }, 404);
  }

  async webSocketMessage(ws, raw) {
    const room = await this.loadRoom();
    if (!room) {
      this.sendError(ws, "Room not found or expired.", "ROOM_NOT_FOUND");
      return;
    }

    let message;
    try {
      message = JSON.parse(typeof raw === "string" ? raw : new TextDecoder().decode(raw));
    } catch {
      this.sendError(ws, "Malformed JSON payload.");
      return;
    }

    if (message?.type === "PING") {
      try {
        ws.send(JSON.stringify({ type: "PONG", ts: Date.now() }));
      } catch {
        // Ignore
      }
      return;
    }

    if (message?.type === "JOIN") {
      try {
        const { seat } = joinOrReconnectSeat(room, {
          name: message.name,
          token: message.token,
          reclaim: Boolean(message.reclaim)
        });
        ws.serializeAttachment({ playerId: seat.playerId, token: seat.playerToken });
        await this.saveRoom();
        ws.send(
          JSON.stringify({
            type: "WELCOME",
            roomCode: room.roomCode,
            playerId: seat.playerId,
            token: seat.playerToken,
            isHost: seat.isHost
          })
        );
        this.broadcastState();
      } catch (err) {
        this.sendError(ws, err?.message || "Could not join room.", "JOIN_FAILED");
      }
      return;
    }

    const meta = ws.deserializeAttachment() || {};
    const token = meta.token || message?.token;
    if (!token) {
      this.sendError(ws, "Join the room first.", "UNAUTHORIZED");
      return;
    }

    try {
      const kickedTargetId = message?.type === "KICK_SEAT" ? String(message.playerId ?? "") : null;
      applyRoomCommand(room, token, message);
      await this.saveRoom();

      if (kickedTargetId) {
        for (const sock of this.state.getWebSockets()) {
          const sockMeta = sock.deserializeAttachment() || {};
          if (sockMeta.playerId === kickedTargetId) {
            try {
              sock.send(JSON.stringify({ type: "ROOM_ENDED", reason: "You were removed by the Host." }));
              sock.close(1000, "Removed by Host");
            } catch {
              // Ignore
            }
          }
        }
      }

      if (room.status === "ENDED") {
        for (const sock of this.state.getWebSockets()) {
          try {
            sock.send(JSON.stringify({ type: "ROOM_ENDED", reason: "Host ended the room." }));
          } catch {
            // Ignore
          }
        }
      }

      this.broadcastState();
    } catch (err) {
      this.sendError(ws, err?.message || "Action failed.");
    }
  }

  async webSocketClose(ws) {
    const room = await this.loadRoom();
    if (!room) return;
    const meta = ws.deserializeAttachment() || {};
    if (meta.playerId) {
      const stillOpen = this.state.getWebSockets().some((other) => {
        if (other === ws) return false;
        return (other.deserializeAttachment() || {}).playerId === meta.playerId;
      });
      if (!stillOpen) {
        const seat = room.seats.find((s) => s.playerId === meta.playerId);
        if (seat) {
          seat.connected = false;
          await this.saveRoom();
          this.broadcastState();
        }
      }
    }
  }
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: corsHeaders() });
    }

    if (url.pathname === "/health" || url.pathname === "/") {
      return jsonResponse({ ok: true, service: "party-games-relay" });
    }

    if (request.method === "POST" && url.pathname === "/rooms") {
      const body = await request.json().catch(() => ({}));
      for (let attempt = 0; attempt < 6; attempt++) {
        const code = generateRoomCode();
        const stub = env.PARTY_ROOM.get(env.PARTY_ROOM.idFromName(code));
        const initRes = await stub.fetch("https://room/init", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            roomCode: code,
            gameType: body.gameType,
            hostName: body.hostName
          })
        });
        if (initRes.status === 409) continue;
        const data = await initRes.json();
        return jsonResponse(data, initRes.status);
      }
      return jsonResponse({ error: "Could not allocate room code. Try again." }, 503);
    }

    const roomInfoMatch = /^\/rooms\/([A-Za-z0-9]{4,8})$/.exec(url.pathname);
    if (request.method === "GET" && roomInfoMatch) {
      const code = roomInfoMatch[1].toUpperCase();
      const stub = env.PARTY_ROOM.get(env.PARTY_ROOM.idFromName(code));
      return stub.fetch("https://room/info");
    }

    if (url.pathname === "/ws") {
      const code = String(url.searchParams.get("room") || "").trim().toUpperCase();
      if (!code) {
        return jsonResponse({ error: "Missing room query parameter" }, 400);
      }
      const stub = env.PARTY_ROOM.get(env.PARTY_ROOM.idFromName(code));
      return stub.fetch(request);
    }

    return jsonResponse({ error: "Not found" }, 404);
  }
};
