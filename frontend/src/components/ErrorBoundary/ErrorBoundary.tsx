import { Component, type ReactNode } from "react";

interface ErrorBoundaryProps {
  children: ReactNode;
}

/** A crash in one screen shows a message instead of leaving a blank page. */
export default class ErrorBoundary extends Component<
  ErrorBoundaryProps,
  { failed: boolean }
> {
  state = { failed: false };

  static getDerivedStateFromError() {
    return { failed: true };
  }

  render() {
    if (this.state.failed) {
      return (
        <main style={{ padding: 24, textAlign: "center" }}>
          <h1>Une erreur est survenue</h1>
          <p>
            <a href="/conversations">Recharger l'application</a>
          </p>
        </main>
      );
    }
    return this.props.children;
  }
}
