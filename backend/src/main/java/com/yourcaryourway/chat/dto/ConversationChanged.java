package com.yourcaryourway.chat.dto;

/** Published when a conversation opens or changes status; broadcast once the transaction commits. */
public record ConversationChanged(ConversationView conversation) {
}
