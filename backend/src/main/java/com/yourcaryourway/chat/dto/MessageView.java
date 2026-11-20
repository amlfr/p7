package com.yourcaryourway.chat.dto;

import java.time.Instant;
import java.util.UUID;

import com.yourcaryourway.chat.entity.AuthorType;

/** Message as exposed by the REST API and the real-time broadcasts. */
public record MessageView(
		long id,
		UUID conversationId,
		int number,
		AuthorType authorType,
		UUID authorId,
		String content,
		UUID clientMessageId,
		Instant sentAt) {
}
