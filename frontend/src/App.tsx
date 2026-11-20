import { Link, Navigate, Outlet, Route, Routes } from "react-router";
import { ErrorBoundary, Header } from "./components";
import RequireAuth from "./guards/RequireAuth";
import { Chat, History, Login } from "./pages";
import styles from "./App.module.css";

/** Login and registration: centred card under the brand name. */
function AuthLayout() {
  return (
    <main className={styles.authMain}>
      <p className={styles.brand}>Your Car Your Way</p>
      <Outlet />
    </main>
  );
}

/** Screens of a connected user: header, then the page fills the rest of the window. */
function AppLayout() {
  return (
    <div className={styles.app}>
      <Header />
      <main className={styles.appMain}>
        <Outlet />
      </main>
    </div>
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
    <ErrorBoundary>
      <Routes>
        <Route element={<AuthLayout />}>
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />
        </Route>
        <Route element={<RequireAuth />}>
          <Route element={<AppLayout />}>
            <Route path="/conversations" element={<History />} />
            <Route path="/conversations/:id" element={<Chat />} />
          </Route>
        </Route>
        <Route path="*" element={<Navigate to="/conversations" replace />} />
      </Routes>
    </ErrorBoundary>
  );
}

export default App;
