package com.yourcaryourway.chat.dto;

/** Published when a message is saved; broadcast once the transaction commits. */
public record MessageEnregistre(MessageVue message) {
}
