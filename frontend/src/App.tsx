import { Link, Navigate, Route, Routes } from "react-router";
import { Login } from "./pages";
import { useAuthStore } from "./store/auth";
import styles from "./App.module.css";

/** Placeholder until the client and agent screens exist. */
function Home() {
  const token = useAuthStore((state) => state.token);
  const name = useAuthStore((state) => state.name);
  const logout = useAuthStore((state) => state.logout);

  if (!token) return <Navigate to="/login" replace />;
  return (
    <p>
      Connecté : {name}{" "}
      <button type="button" onClick={logout}>
        Se déconnecter
      </button>
    </p>
  );
}

/** Placeholder until the registration page exists. */
function Register() {
  return (
    <p>
      Inscription à venir. <Link to="/login">Retour à la connexion</Link>
    </p>
  );
}

function App() {
  return (
    <main className={styles.main}>
      <p className={styles.brand}>Your Car Your Way</p>
      <Routes>
        <Route path="/" element={<Home />} />
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </main>
  );
}

export default App;
