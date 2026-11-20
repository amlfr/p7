import { apiFetch } from "./client";

export type ConversationStatus = "WAITING" | "IN_PROGRESS" | "CLOSED";
export type AuthorType = "CLIENT" | "AGENT" | "SYSTEM";

export interface Conversation {
  id: string;
  status: ConversationStatus;
  clientId: string;
  clientName: string;
  agentId: string | null;
  agentName: string | null;
  language: string;
  createdAt: string;
  takenOverAt: string | null;
  closedAt: string | null;
}

export interface Message {
  id: number;
  conversationId: string;
  number: number;
  authorType: AuthorType;
  authorId: string | null;
  content: string;
  clientMessageId: string | null;
  sentAt: string;
}

/** Error sent back on /user/queue/errors. */
export interface StompError {
  status: number;
  message: string;
  clientMessageId: string | null;
}

export const MESSAGE_MAX_LENGTH = 2000;

const BASE = "/api/conversations";

export function listMyConversations(token: string): Promise<Conversation[]> {
  return apiFetch<Conversation[]>(BASE, { token });
}

export function listQueue(token: string): Promise<Conversation[]> {
  return apiFetch<Conversation[]>(`${BASE}/queue`, { token });
}

export function getConversation(
  token: string,
  id: string,
): Promise<Conversation> {
  return apiFetch<Conversation>(`${BASE}/${id}`, { token });
}

/** Opens a conversation, or returns the one the client already has open. */
export function openConversation(token: string): Promise<Conversation> {
  return apiFetch<Conversation>(BASE, { method: "POST", token });
}

export function takeOverConversation(
  token: string,
  id: string,
): Promise<Conversation> {
  return apiFetch<Conversation>(`${BASE}/${id}/take-over`, {
    method: "POST",
    token,
  });
}

export function closeConversation(
  token: string,
  id: string,
): Promise<Conversation> {
  return apiFetch<Conversation>(`${BASE}/${id}/close`, {
    method: "POST",
    token,
  });
}

/** Messages numbered after `after`: the whole history with 0, a catch-up otherwise. */
export function listMessages(
  token: string,
  id: string,
  after: number,
): Promise<Message[]> {
  return apiFetch<Message[]>(`${BASE}/${id}/messages?after=${after}`, {
    token,
  });
}
