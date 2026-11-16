import { apiFetch } from "./client";

export type Statut = "EN_ATTENTE" | "EN_COURS" | "CLOTUREE";
export type TypeAuteur = "CLIENT" | "AGENT" | "SYSTEME";

export interface Conversation {
  id: string;
  statut: Statut;
  clientId: string;
  clientNom: string;
  agentId: string | null;
  agentNom: string | null;
  langue: string;
  creeLe: string;
  priseEnChargeLe: string | null;
  clotureeLe: string | null;
}

export interface Message {
  id: number;
  conversationId: string;
  numero: number;
  typeAuteur: TypeAuteur;
  auteurId: string | null;
  contenu: string;
  clientMessageId: string | null;
  envoyeLe: string;
}

/** Error sent back on /user/queue/erreurs. */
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
  return apiFetch<Conversation[]>(`${BASE}/file-attente`, { token });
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
  return apiFetch<Conversation>(`${BASE}/${id}/prise-en-charge`, {
    method: "POST",
    token,
  });
}

export function closeConversation(
  token: string,
  id: string,
): Promise<Conversation> {
  return apiFetch<Conversation>(`${BASE}/${id}/cloture`, {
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
  return apiFetch<Message[]>(`${BASE}/${id}/messages?apres=${after}`, {
    token,
  });
}
