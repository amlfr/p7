import { useAuthStore } from "../store/auth";

export class ApiError extends Error {
  status: number;

  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

/** Builds an ApiError from a failed response, keeping the backend's message. */
async function toApiError(response: Response): Promise<ApiError> {
  let message = `Erreur ${response.status}`;
  try {
    const data = (await response.json()) as { message?: string };
    if (data.message) message = data.message;
  } catch {
    // Non-JSON error body; keep the generic message.
  }
  return new ApiError(response.status, message);
}

interface ApiFetchOptions {
  method?: string;
  /** Adds an Authorization: Bearer header when set. */
  token?: string | null;
  /** JSON body — also sets the Content-Type header. */
  json?: unknown;
}

/** The one fetch used by the API layer: throws an ApiError on any non-OK response. */
export async function apiFetch<T>(
  path: string,
  options: ApiFetchOptions = {},
): Promise<T> {
  const { method = "GET", token, json } = options;

  const headers: Record<string, string> = {};
  if (token) headers.Authorization = `Bearer ${token}`;
  if (json !== undefined) headers["Content-Type"] = "application/json";

  const response = await fetch(path, {
    method,
    headers,
    body: json !== undefined ? JSON.stringify(json) : undefined,
  });

  if (!response.ok) {
    // A refused token means the session is over: RequireAuth sends the user back to the login page.
    if (token && response.status === 401) useAuthStore.getState().logout();
    throw await toApiError(response);
  }
  return response.json();
}
