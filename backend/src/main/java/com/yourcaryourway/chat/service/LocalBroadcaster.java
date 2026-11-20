package com.yourcaryourway.chat.service;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import com.yourcaryourway.chat.dto.ConversationView;
import com.yourcaryourway.chat.dto.MessageView;

/** Broadcast through Spring's in-memory STOMP broker: a single backend instance. */
@Component
public class LocalBroadcaster implements MessageBroadcaster {

	private final SimpMessagingTemplate broker;

	public LocalBroadcaster(SimpMessagingTemplate broker) {
		this.broker = broker;
	}

	@Override
	public void broadcast(MessageView message) {
		broker.convertAndSend("/topic/conversations/" + message.conversationId() + "/messages", message);
	}

	@Override
	public void broadcast(ConversationView conversation) {
		broker.convertAndSend("/topic/conversations/" + conversation.id() + "/status", conversation);
		broker.convertAndSend("/topic/queue", conversation);
	}
}
