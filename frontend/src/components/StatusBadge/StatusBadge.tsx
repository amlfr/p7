import type { ConversationStatus } from "../../api/conversations";
import styles from "./StatusBadge.module.css";

const LABELS: Record<ConversationStatus, string> = {
  WAITING: "En attente",
  IN_PROGRESS: "En cours",
  CLOSED: "Clôturée",
};

export default function StatusBadge({ status }: { status: ConversationStatus }) {
  return (
    <span className={`${styles.badge} ${styles[status]}`}>
      {LABELS[status]}
    </span>
  );
}
