import { Client, type StompSubscription } from "@stomp/stompjs";
import { useEffect, useState } from "react";
import { useAuthStore } from "../store/auth";

export interface StompState {
  client: Client | null;
  connected: boolean;
  /** Goes up on each (re)connection: pages subscribe again and catch up on what they missed. */
  generation: number;
}

const RECONNECT_DELAY_MS = 2000;
const HEARTBEAT_MS = 10_000;

/** ERROR frames meaning the session itself is over, as opposed to one refused action. */
const SESSION_ERRORS = [
  "Jeton manquant",
  "Jeton invalide",
  "Jeton expiré",
  "Utilisateur inconnu",
  "Session non authentifiée",
];

/**
 * After a socket drop, unsubscribe() throws because the socket is closed. Inside an effect cleanup that
 * would unmount the whole app, so only unsubscribe on a live connection: a closed socket's subscriptions
 * are gone anyway.
 */
export function safeUnsubscribe(
  client: Client,
  subscriptions: StompSubscription[],
) {
  if (!client.connected) return;
  for (const subscription of subscriptions) {
    try {
      subscription.unsubscribe();
    } catch {
      // Socket closed in the meantime.
    }
  }
}

/** One authenticated STOMP connection, with automatic reconnection. Pass false to stay disconnected. */
export function useStomp(enabled = true): StompState {
  const token = useAuthStore((state) => state.token);
  const [state, setState] = useState<StompState>({
    client: null,
    connected: false,
    generation: 0,
  });

  useEffect(() => {
    if (!token || !enabled) return;

    const protocol = window.location.protocol === "https:" ? "wss" : "ws";
    const client = new Client({
      brokerURL: `${protocol}://${window.location.host}/ws`,
      connectHeaders: { Authorization: `Bearer ${token}` },
      reconnectDelay: RECONNECT_DELAY_MS,
      heartbeatIncoming: HEARTBEAT_MS,
      heartbeatOutgoing: HEARTBEAT_MS,
    });
    client.onConnect = () =>
      setState((s) => ({
        client,
        connected: true,
        generation: s.generation + 1,
      }));
    client.onWebSocketClose = () =>
      setState((s) => ({ ...s, connected: false }));
    client.onStompError = (frame) => {
      if (SESSION_ERRORS.includes(frame.headers.message)) {
        useAuthStore.getState().logout();
      } else {
        console.warn("Erreur STOMP :", frame.headers.message);
      }
    };
    client.activate();

    return () => {
      void client.deactivate();
    };
  }, [token, enabled]);

  return state;
}
