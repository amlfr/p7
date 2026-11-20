package com.yourcaryourway.chat.dto;

import java.util.UUID;

/** Error sent back to the sending session on /user/queue/errors. */
public record StompError(int status, String message, UUID clientMessageId) {
}
