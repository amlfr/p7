const TIME = new Intl.DateTimeFormat("fr-FR", {
  hour: "2-digit",
  minute: "2-digit",
});
const DATE_TIME = new Intl.DateTimeFormat("fr-FR", {
  day: "numeric",
  month: "short",
  year: "numeric",
  hour: "2-digit",
  minute: "2-digit",
});

/** "14:32" */
export function formatTime(iso: string): string {
  return TIME.format(new Date(iso));
}

/** "9 nov. 2026, 14:32" */
export function formatDateTime(iso: string): string {
  return DATE_TIME.format(new Date(iso));
}
