import { useState, type FormEvent } from "react";
import { Link, useNavigate } from "react-router";
import { decodeToken, login } from "../../api/auth";
import { ApiError } from "../../api/client";
import { useAuthStore } from "../../store/auth";
import { AuthCard, Button, InputField } from "../../components";
import styles from "./Login.module.css";

const DEMO_ACCOUNTS = [
  { label: "Client démo", email: "client@demo.fr" },
  { label: "Agent démo", email: "agent1@demo.fr" },
];
const DEMO_PASSWORD = "demo1234";

export default function Login() {
  const navigate = useNavigate();
  const setSession = useAuthStore((state) => state.setSession);

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setError("");
    setSubmitting(true);
    try {
      const { token } = await login(email, password);
      const claims = decodeToken(token);
      setSession(token, claims.name ?? claims.sub, claims.role);
      navigate("/");
    } catch (err) {
      if (err instanceof ApiError && err.status === 401) {
        setError("Email ou mot de passe incorrect");
      } else {
        setError("Une erreur est survenue, réessayez plus tard");
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <AuthCard
      title="Connexion"
      error={error}
      onSubmit={handleSubmit}
      actions={
        <>
          <Button type="submit" disabled={submitting}>
            Se connecter
          </Button>
          <p className={styles.register}>
            Pas encore de compte ? <Link to="/register">Créer un compte</Link>
          </p>
          {import.meta.env.DEV && (
            <div className={styles.demo}>
              {DEMO_ACCOUNTS.map((account) => (
                <button
                  key={account.email}
                  type="button"
                  className={styles.demoButton}
                  onClick={() => {
                    setEmail(account.email);
                    setPassword(DEMO_PASSWORD);
                  }}
                >
                  {account.label}
                </button>
              ))}
            </div>
          )}
        </>
      }
    >
      <InputField
        label="Email"
        type="email"
        autoComplete="username"
        placeholder="Saisissez votre email..."
        value={email}
        onChange={(e) => setEmail(e.target.value)}
        required
      />
      <InputField
        label="Mot de passe"
        type="password"
        autoComplete="current-password"
        placeholder="Saisissez votre mot de passe..."
        value={password}
        onChange={(e) => setPassword(e.target.value)}
        required
      />
    </AuthCard>
  );
}
