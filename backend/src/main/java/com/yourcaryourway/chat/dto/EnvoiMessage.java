package com.yourcaryourway.chat.dto;

import java.util.UUID;

/** Body of a message sent over STOMP. clientMessageId makes the send idempotent. */
public record EnvoiMessage(String contenu, UUID clientMessageId) {
}
