import type { Statut } from "../../api/conversations";
import styles from "./StatusBadge.module.css";

const LABELS: Record<Statut, string> = {
  WAITING: "En attente",
  IN_PROGRESS: "En cours",
  CLOSED: "Clôturée",
};

export default function StatusBadge({ statut }: { statut: Statut }) {
  return (
    <span className={`${styles.badge} ${styles[statut]}`}>
      {LABELS[statut]}
    </span>
  );
}
