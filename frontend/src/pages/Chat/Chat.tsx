import {
  useCallback,
  useEffect,
  useRef,
  useState,
  type FormEvent,
  type KeyboardEvent,
} from "react";
import { Link, useParams } from "react-router";
import { ApiError } from "../../api/client";
import {
  closeConversation,
  getConversation,
  listMessages,
  MESSAGE_MAX_LENGTH,
  type Conversation,
  type Message,
  type StompError,
} from "../../api/conversations";
import { Button, StatusBadge } from "../../components";
import { safeUnsubscribe, useStomp } from "../../hooks/useStomp";
import { useAuthStore } from "../../store/auth";
import { formatTime } from "../../utils/format";
import styles from "./Chat.module.css";

/** A message typed here and not yet confirmed by its broadcast. */
interface PendingMessage {
  id: string;
  content: string;
  failed: boolean;
  error?: string;
}

const ACK_TIMEOUT_MS = 10_000;
const COUNTER_FROM = MESSAGE_MAX_LENGTH - 200;

export default function Chat() {
  const { id = "" } = useParams();
  const token = useAuthStore((state) => state.token)!;
  const role = useAuthStore((state) => state.role);
  const isAgent = role === "AGENT";
  const { client, connected, generation } = useStomp();

  const [conversation, setConversation] = useState<Conversation | null>(null);
  const [messages, setMessages] = useState<Message[]>([]);
  const [pending, setPending] = useState<PendingMessage[]>([]);
  const [draft, setDraft] = useState("");
  const [loadError, setLoadError] = useState("");
  const [notice, setNotice] = useState("");
  const lastNumber = useRef(0);
  const bottom = useRef<HTMLDivElement>(null);

  const loaded = conversation !== null;
  const closed = conversation?.status === "CLOSED";

  /** Merges received messages by number (no duplicate, always in order) and confirms pending ones. */
  const merge = useCallback((incoming: Message[]) => {
    if (incoming.length === 0) return;
    lastNumber.current = Math.max(
      lastNumber.current,
      ...incoming.map((m) => m.number),
    );
    setMessages((current) => {
      const byNumber = new Map(current.map((m) => [m.number, m]));
      incoming.forEach((m) => byNumber.set(m.number, m));
      return [...byNumber.values()].sort((a, b) => a.number - b.number);
    });
    const confirmed = new Set(incoming.map((m) => m.clientMessageId));
    setPending((list) => list.filter((p) => !confirmed.has(p.id)));
  }, []);

  const markFailed = useCallback((pendingId: string, error: string) => {
    setPending((list) =>
      list.map((p) => (p.id === pendingId ? { ...p, failed: true, error } : p)),
    );
  }, []);

  // First load: the conversation, then its whole history.
  useEffect(() => {
    let cancelled = false;
    Promise.all([getConversation(token, id), listMessages(token, id, 0)])
      .then(([loadedConversation, history]) => {
        if (cancelled) return;
        setConversation(loadedConversation);
        merge(history);
      })
      .catch((err) => {
        if (cancelled) return;
        if (err instanceof ApiError && err.status === 403) {
          setLoadError("Vous n'avez pas accès à cette conversation.");
        } else if (err instanceof ApiError && err.status === 404) {
          setLoadError("Cette conversation n'existe pas.");
        } else {
          setLoadError(
            "Impossible de charger la conversation, réessayez plus tard.",
          );
        }
      });
    return () => {
      cancelled = true;
    };
  }, [token, id, merge]);

  // On each (re)connection: subscribe, then catch up on anything missed while disconnected.
  useEffect(() => {
    if (!client || !connected || !loaded) return;
    const subscriptions = [
      client.subscribe(`/topic/conversations/${id}/messages`, (frame) => {
        merge([JSON.parse(frame.body) as Message]);
      }),
      client.subscribe(`/topic/conversations/${id}/status`, (frame) => {
        setConversation(JSON.parse(frame.body) as Conversation);
      }),
      client.subscribe("/user/queue/errors", (frame) => {
        const error = JSON.parse(frame.body) as StompError;
        if (error.clientMessageId) {
          markFailed(error.clientMessageId, error.message);
        } else {
          setNotice(error.message);
        }
      }),
    ];
    if (generation > 1) {
      listMessages(token, id, lastNumber.current).then(merge, () => undefined);
      getConversation(token, id).then(setConversation, () => undefined);
    }
    return () => safeUnsubscribe(client, subscriptions);
  }, [client, connected, generation, loaded, token, id, merge, markFailed]);

  // Sends one message at a time and waits for its broadcast: this is what keeps a burst in order.
  // Runs again on reconnection, which resends the unconfirmed message (safe: sending is idempotent).
  const next = pending.find((p) => !p.failed);
  const nextId = next?.id;
  const nextContent = next?.content;
  useEffect(() => {
    if (!client || !connected || !nextId) return;
    client.publish({
      destination: `/app/conversations/${id}/messages`,
      body: JSON.stringify({ content: nextContent, clientMessageId: nextId }),
    });
    const timer = setTimeout(
      () => markFailed(nextId, "Pas de confirmation du serveur"),
      ACK_TIMEOUT_MS,
    );
    return () => clearTimeout(timer);
  }, [client, connected, generation, id, nextId, nextContent, markFailed]);

  useEffect(() => {
    bottom.current?.scrollIntoView({ block: "end" });
  }, [messages.length, pending.length]);

  const send = (event?: FormEvent) => {
    event?.preventDefault();
    const content = draft.trim();
    if (!content || content.length > MESSAGE_MAX_LENGTH || closed) return;
    setPending((list) => [
      ...list,
      { id: crypto.randomUUID(), content, failed: false },
    ]);
    setDraft("");
  };

  // Enter sends, Shift+Enter starts a new line.
  const handleKeyDown = (event: KeyboardEvent<HTMLTextAreaElement>) => {
    if (
      event.key === "Enter" &&
      !event.shiftKey &&
      !event.nativeEvent.isComposing
    ) {
      send(event);
    }
  };

  const retry = (pendingId: string) =>
    setPending((list) =>
      list.map((p) =>
        p.id === pendingId ? { ...p, failed: false, error: undefined } : p,
      ),
    );

  const discard = (pendingId: string) =>
    setPending((list) => list.filter((p) => p.id !== pendingId));

  const close = async () => {
    if (!window.confirm("Clôturer cette conversation ?")) return;
    setNotice("");
    try {
      setConversation(await closeConversation(token, id));
    } catch (err) {
      setNotice(
        err instanceof ApiError
          ? err.message
          : "Impossible de clôturer la conversation, réessayez plus tard",
      );
    }
  };

  if (loadError) {
    return (
      <div className={styles.message}>
        <p role="alert">{loadError}</p>
        <Link to="/conversations">Retour à mes conversations</Link>
      </div>
    );
  }
  if (!conversation) {
    return <p className={styles.message}>Chargement…</p>;
  }

  const title = isAgent
    ? conversation.clientName
    : (conversation.agentName ?? "En attente d'un agent");
  const tooLong = draft.trim().length > MESSAGE_MAX_LENGTH;

  return (
    <div className={styles.page}>
      <div className={styles.top}>
        <Link to="/conversations" className={styles.back}>
          ← Mes conversations
        </Link>
        <div className={styles.titleRow}>
          <h1 className={styles.title}>{title}</h1>
          <StatusBadge status={conversation.status} />
          {isAgent && conversation.status === "IN_PROGRESS" && (
            <Button type="button" className={styles.close} onClick={close}>
              Clôturer
            </Button>
          )}
        </div>
      </div>

      {!connected && !closed && (
        <p className={styles.offline} role="status">
          Connexion en cours… vos messages partiront dès le retour de la
          connexion.
        </p>
      )}
      {notice && (
        <p className={styles.notice} role="alert">
          {notice}
        </p>
      )}

      <div
        className={styles.thread}
        role="log"
        aria-live="polite"
        aria-label="Messages de la conversation"
        tabIndex={0}
      >
        {messages.length === 0 && pending.length === 0 && (
          <p className={styles.system}>
            Écrivez votre message, un agent vous répondra dès que possible.
          </p>
        )}
        {messages.map((m) =>
          m.authorType === "SYSTEM" ? (
            <p key={m.number} className={styles.system}>
              {m.content}
            </p>
          ) : (
            <div
              key={m.number}
              className={`${styles.bubble} ${
                m.authorType === role ? styles.mine : styles.theirs
              }`}
            >
              <span className={styles.text}>{m.content}</span>
              <span className={styles.meta}>{formatTime(m.sentAt)}</span>
            </div>
          ),
        )}
        {pending.map((p) => (
          <div
            key={p.id}
            className={`${styles.bubble} ${styles.mine} ${styles.pending} ${
              p.failed ? styles.failed : ""
            }`}
          >
            <span className={styles.text}>{p.content}</span>
            {p.failed ? (
              <span className={styles.meta}>
                Non envoyé : {p.error}.{" "}
                <button
                  type="button"
                  className={styles.inline}
                  onClick={() => retry(p.id)}
                >
                  Réessayer
                </button>{" "}
                <button
                  type="button"
                  className={styles.inline}
                  onClick={() => discard(p.id)}
                >
                  Supprimer
                </button>
              </span>
            ) : (
              <span className={styles.meta}>Envoi en cours…</span>
            )}
          </div>
        ))}
        <div ref={bottom} />
      </div>

      {closed ? (
        <p className={styles.closedNote}>Cette conversation est clôturée.</p>
      ) : (
        <form className={styles.composer} onSubmit={send}>
          <label htmlFor="message" className={styles.srOnly}>
            Votre message
          </label>
          <textarea
            id="message"
            className={styles.input}
            rows={2}
            placeholder="Écrivez votre message…"
            value={draft}
            onChange={(e) => setDraft(e.target.value)}
            onKeyDown={handleKeyDown}
            aria-describedby={
              draft.length > COUNTER_FROM ? "message-counter" : undefined
            }
          />
          <Button type="submit" disabled={!draft.trim() || tooLong}>
            Envoyer
          </Button>
          {draft.length > COUNTER_FROM && (
            <p
              id="message-counter"
              className={tooLong ? styles.counterOver : styles.counter}
            >
              {draft.trim().length} / {MESSAGE_MAX_LENGTH} caractères
            </p>
          )}
        </form>
      )}
    </div>
  );
}
