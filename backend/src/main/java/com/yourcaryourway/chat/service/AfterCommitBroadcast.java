package com.yourcaryourway.chat.service;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.yourcaryourway.chat.dto.ConversationChanged;
import com.yourcaryourway.chat.dto.MessageSaved;

/** Broadcasts only once the database has committed: a subscriber never sees a message that is then rolled back. */
@Component
public class AfterCommitBroadcast {

	private final MessageBroadcaster broadcaster;

	public AfterCommitBroadcast(MessageBroadcaster broadcaster) {
		this.broadcaster = broadcaster;
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onMessage(MessageSaved event) {
		broadcaster.broadcast(event.message());
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void onConversation(ConversationChanged event) {
		broadcaster.broadcast(event.conversation());
	}
}
