package com.yourcaryourway.chat.controller;

import java.security.Principal;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.converter.MessageConversionException;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;

import com.yourcaryourway.chat.dto.SendMessageRequest;
import com.yourcaryourway.chat.dto.StompError;
import com.yourcaryourway.chat.exception.ChatException;
import com.yourcaryourway.chat.service.CurrentUserService;
import com.yourcaryourway.chat.service.ConversationService;

/**
 * Sends a message over STOMP. The confirmation is the message's broadcast (with its clientMessageId);
 * an error goes back to the sending session only, on /user/queue/errors.
 */
@Controller
public class MessageStompController {

	private static final Logger LOG = LoggerFactory.getLogger(MessageStompController.class);
	private static final String ERRORS = "/queue/errors";

	private final ConversationService service;
	private final CurrentUserService currentUsers;

	public MessageStompController(ConversationService service, CurrentUserService currentUsers) {
		this.service = service;
		this.currentUsers = currentUsers;
	}

	private static final class SendRefused extends RuntimeException {
		private final int status;
		private final UUID clientMessageId;

		SendRefused(ChatException cause, UUID clientMessageId) {
			super(cause.getMessage(), cause);
			this.status = cause.getStatus().value();
			this.clientMessageId = clientMessageId;
		}
	}

	@MessageMapping("/conversations/{id}/messages")
	public void send(@DestinationVariable UUID id, @Payload SendMessageRequest request, Principal principal) {
		try {
			service.send(currentUsers.resolve(principal.getName()), id, request);
		} catch (ChatException e) {
			throw new SendRefused(e, request.clientMessageId());
		}
	}

	@MessageExceptionHandler
	@SendToUser(destinations = ERRORS, broadcast = false)
	public StompError onRefused(SendRefused e) {
		return new StompError(e.status, e.getMessage(), e.clientMessageId);
	}

	/** Unreadable JSON: without this answer, the message would stay "sending" on the client forever. */
	@MessageExceptionHandler
	@SendToUser(destinations = ERRORS, broadcast = false)
	public StompError onUnreadable(MessageConversionException e) {
		return new StompError(400, "Message illisible", null);
	}

	@MessageExceptionHandler
	@SendToUser(destinations = ERRORS, broadcast = false)
	public StompError onError(Exception e) {
		LOG.error("Échec de l'request STOMP", e);
		return new StompError(500, "Erreur du serveur, réessayez", null);
	}
}
