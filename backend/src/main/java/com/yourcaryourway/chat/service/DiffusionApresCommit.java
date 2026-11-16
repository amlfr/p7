package com.yourcaryourway.chat.service;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.yourcaryourway.chat.dto.ConversationChangee;
import com.yourcaryourway.chat.dto.MessageEnregistre;

/** Ne diffuse qu'après validation en base : un abonné ne voit jamais un message qui serait ensuite annulé. */
@Component
public class DiffusionApresCommit {

	private final DiffuseurMessages diffuseur;

	public DiffusionApresCommit(DiffuseurMessages diffuseur) {
		this.diffuseur = diffuseur;
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void surMessage(MessageEnregistre evenement) {
		diffuseur.diffuser(evenement.message());
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void surConversation(ConversationChangee evenement) {
		diffuseur.diffuser(evenement.conversation());
	}
}
