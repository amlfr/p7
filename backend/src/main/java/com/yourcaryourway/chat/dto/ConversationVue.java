package com.yourcaryourway.chat.dto;

import java.time.Instant;
import java.util.UUID;

import com.yourcaryourway.chat.entity.StatutConversation;

/** Conversation as exposed by the REST API and the real-time broadcasts. */
public record ConversationVue(
		UUID id,
		StatutConversation statut,
		UUID clientId,
		String clientNom,
		UUID agentId,
		String agentNom,
		String langue,
		Instant creeLe,
		Instant priseEnChargeLe,
		Instant clotureeLe) {
}
