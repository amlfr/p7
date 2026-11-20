package com.yourcaryourway.chat.dto;

import java.time.Instant;
import java.util.UUID;

import com.yourcaryourway.chat.entity.ConversationStatus;

/** Conversation as exposed by the REST API and the real-time broadcasts. */
public record ConversationView(
		UUID id,
		ConversationStatus status,
		UUID clientId,
		String clientName,
		UUID agentId,
		String agentName,
		String language,
		Instant createdAt,
		Instant takenOverAt,
		Instant closedAt) {
}
