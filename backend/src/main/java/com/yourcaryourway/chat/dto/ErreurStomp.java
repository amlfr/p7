package com.yourcaryourway.chat.dto;

import java.util.UUID;

/** Error sent back to the sending session on /user/queue/erreurs. */
public record ErreurStomp(int status, String message, UUID clientMessageId) {
}
