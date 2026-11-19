package com.yourcaryourway.chat.dto;

import java.time.Instant;
import java.util.UUID;

import com.yourcaryourway.chat.entity.AuthorType;

/** Message as exposed by the REST API and the real-time broadcasts. */
public record MessageVue(
		long id,
		UUID conversationId,
		int numero,
		AuthorType typeAuteur,
		UUID auteurId,
		String contenu,
		UUID clientMessageId,
		Instant envoyeLe) {
}
