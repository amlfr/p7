package com.yourcaryourway.chat.service;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import com.yourcaryourway.chat.dto.ConversationVue;
import com.yourcaryourway.chat.dto.MessageVue;

/** Diffusion par le broker STOMP en mémoire de Spring : une seule instance du backend. */
@Component
public class DiffuseurLocal implements DiffuseurMessages {

	private final SimpMessagingTemplate broker;

	public DiffuseurLocal(SimpMessagingTemplate broker) {
		this.broker = broker;
	}

	@Override
	public void diffuser(MessageVue message) {
		broker.convertAndSend("/topic/conversations/" + message.conversationId() + "/messages", message);
	}

	@Override
	public void diffuser(ConversationVue conversation) {
		broker.convertAndSend("/topic/conversations/" + conversation.id() + "/etat", conversation);
		broker.convertAndSend("/topic/file-attente", conversation);
	}
}
