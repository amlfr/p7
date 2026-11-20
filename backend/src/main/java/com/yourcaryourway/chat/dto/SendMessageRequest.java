package com.yourcaryourway.chat.dto;

import java.util.UUID;

/** Body of a message sent over STOMP. clientMessageId makes the send idempotent. */
public record SendMessageRequest(String content, UUID clientMessageId) {
}
