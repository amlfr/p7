import { Link } from "react-router";
import { useAuthStore } from "../../store/auth";
import styles from "./Header.module.css";

export default function Header() {
  const name = useAuthStore((state) => state.name);
  const role = useAuthStore((state) => state.role);
  const logout = useAuthStore((state) => state.logout);

  return (
    <header className={styles.header}>
      <Link to="/conversations" className={styles.brand}>
        Your Car Your Way
      </Link>
      <div className={styles.user}>
        <span className={styles.name}>
          {name} ({role === "AGENT" ? "agent" : "client"})
        </span>
        <button type="button" className={styles.logout} onClick={logout}>
          Se déconnecter
        </button>
      </div>
    </header>
  );
}
