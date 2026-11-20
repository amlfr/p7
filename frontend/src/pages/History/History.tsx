import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router";
import { ApiError } from "../../api/client";
import {
  listMyConversations,
  listQueue,
  openConversation,
  takeOverConversation,
  type Conversation,
} from "../../api/conversations";
import { Button, StatusBadge } from "../../components";
import { safeUnsubscribe, useStomp } from "../../hooks/useStomp";
import { useAuthStore } from "../../store/auth";
import { formatDateTime } from "../../utils/format";
import styles from "./History.module.css";

const LOAD_ERROR = "Impossible de charger les conversations, réessayez plus tard";

/** Who the row is about: the client for an agent, the agent for a client. */
function counterpart(conversation: Conversation, isAgent: boolean): string {
  if (isAgent) return conversation.clientName;
  return conversation.agentName ?? "En attente d'un agent";
}

export default function History() {
  const navigate = useNavigate();
  const token = useAuthStore((state) => state.token)!;
  const isAgent = useAuthStore((state) => state.role) === "AGENT";
  const { client, connected, generation } = useStomp(isAgent);

  const [conversations, setConversations] = useState<Conversation[]>([]);
  const [queue, setQueue] = useState<Conversation[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    let cancelled = false;
    listMyConversations(token)
      .then((list) => {
        if (!cancelled) setConversations(list);
      })
      .catch(() => {
        if (!cancelled) setError(LOAD_ERROR);
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [token]);

  // Agent queue: loaded once, reloaded on each reconnection, kept current by the live topic.
  useEffect(() => {
    if (!isAgent) return;
    let cancelled = false;
    listQueue(token)
      .then((list) => {
        if (!cancelled) setQueue(list);
      })
      .catch(() => {
        if (!cancelled) setError(LOAD_ERROR);
      });
    return () => {
      cancelled = true;
    };
  }, [isAgent, token, generation]);

  useEffect(() => {
    if (!client || !connected) return;
    const subscription = client.subscribe("/topic/queue", (frame) => {
      const changed = JSON.parse(frame.body) as Conversation;
      setQueue((current) => {
        const others = current.filter((c) => c.id !== changed.id);
        if (changed.status !== "WAITING") return others;
        return [...others, changed].sort((a, b) =>
          a.createdAt.localeCompare(b.createdAt),
        );
      });
    });
    return () => safeUnsubscribe(client, [subscription]);
  }, [client, connected, generation]);

  const startConversation = async () => {
    setError("");
    setBusy(true);
    try {
      const conversation = await openConversation(token);
      navigate(`/conversations/${conversation.id}`);
    } catch {
      setError("Impossible d'ouvrir la conversation, réessayez plus tard");
      setBusy(false);
    }
  };

  const takeOver = async (id: string) => {
    setError("");
    setBusy(true);
    try {
      await takeOverConversation(token, id);
      navigate(`/conversations/${id}`);
    } catch (err) {
      setError(
        err instanceof ApiError && err.status === 409
          ? "Cette conversation a déjà été prise en charge par un autre agent."
          : "Impossible de prendre en charge la conversation, réessayez plus tard",
      );
      setQueue((current) => current.filter((c) => c.id !== id));
      setBusy(false);
    }
  };

  const hasOpenConversation = conversations.some(
    (c) => c.status !== "CLOSED",
  );

  return (
    <div className={styles.page}>
      {error && (
        <p className={styles.error} role="alert">
          {error}
        </p>
      )}

      {isAgent && (
        <section aria-labelledby="queue-title">
          <h1 id="queue-title" className={styles.title}>
            File d'attente ({queue.length})
          </h1>
          {queue.length === 0 ? (
            <p className={styles.empty}>Aucune conversation en attente.</p>
          ) : (
            <ul className={styles.list}>
              {queue.map((c) => (
                <li key={c.id} className={styles.row}>
                  <div className={styles.details}>
                    <span className={styles.who}>{c.clientName}</span>
                    <span className={styles.date}>
                      Depuis le {formatDateTime(c.createdAt)}
                    </span>
                  </div>
                  <Button
                    type="button"
                    disabled={busy}
                    onClick={() => takeOver(c.id)}
                  >
                    Prendre en charge
                  </Button>
                </li>
              ))}
            </ul>
          )}
        </section>
      )}

      <section aria-labelledby="history-title">
        <div className={styles.heading}>
          {isAgent ? (
            <h2 id="history-title" className={styles.title}>
              Mes conversations
            </h2>
          ) : (
            <h1 id="history-title" className={styles.title}>
              Mes conversations
            </h1>
          )}
          {!isAgent && (
            <Button type="button" disabled={busy} onClick={startConversation}>
              {hasOpenConversation
                ? "Reprendre ma conversation"
                : "Contacter le service client"}
            </Button>
          )}
        </div>

        {loading ? (
          <p className={styles.empty}>Chargement…</p>
        ) : conversations.length === 0 ? (
          <p className={styles.empty}>Aucune conversation pour le moment.</p>
        ) : (
          <ul className={styles.list}>
            {conversations.map((c) => (
              <li key={c.id}>
                <Link to={`/conversations/${c.id}`} className={styles.link}>
                  <span className={styles.details}>
                    <span className={styles.who}>
                      {counterpart(c, isAgent)}
                    </span>
                    <span className={styles.date}>
                      {formatDateTime(c.createdAt)}
                    </span>
                  </span>
                  <StatusBadge status={c.status} />
                </Link>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  );
}
