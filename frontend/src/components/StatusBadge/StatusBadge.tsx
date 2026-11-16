import type { Statut } from "../../api/conversations";
import styles from "./StatusBadge.module.css";

const LABELS: Record<Statut, string> = {
  EN_ATTENTE: "En attente",
  EN_COURS: "En cours",
  CLOTUREE: "Clôturée",
};

export default function StatusBadge({ statut }: { statut: Statut }) {
  return (
    <span className={`${styles.badge} ${styles[statut]}`}>
      {LABELS[statut]}
    </span>
  );
}
