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

import com.yourcaryourway.chat.dto.EnvoiMessage;
import com.yourcaryourway.chat.dto.ErreurStomp;
import com.yourcaryourway.chat.exception.ChatException;
import com.yourcaryourway.chat.service.ActeurService;
import com.yourcaryourway.chat.service.ConversationService;

/**
 * Sends a message over STOMP. The confirmation is the message's broadcast (with its clientMessageId);
 * an error goes back to the sending session only, on /user/queue/erreurs.
 */
@Controller
public class MessageStompController {

	private static final Logger LOG = LoggerFactory.getLogger(MessageStompController.class);
	private static final String ERREURS = "/queue/erreurs";

	private final ConversationService service;
	private final ActeurService acteurs;

	public MessageStompController(ConversationService service, ActeurService acteurs) {
		this.service = service;
		this.acteurs = acteurs;
	}

	private static final class EnvoiRefuse extends RuntimeException {
		private final int status;
		private final UUID clientMessageId;

		EnvoiRefuse(ChatException cause, UUID clientMessageId) {
			super(cause.getMessage(), cause);
			this.status = cause.getStatus().value();
			this.clientMessageId = clientMessageId;
		}
	}

	@MessageMapping("/conversations/{id}/messages")
	public void envoyer(@DestinationVariable UUID id, @Payload EnvoiMessage envoi, Principal principal) {
		try {
			service.envoyer(acteurs.courant(principal.getName()), id, envoi);
		} catch (ChatException e) {
			throw new EnvoiRefuse(e, envoi.clientMessageId());
		}
	}

	@MessageExceptionHandler
	@SendToUser(destinations = ERREURS, broadcast = false)
	public ErreurStomp surRefus(EnvoiRefuse e) {
		return new ErreurStomp(e.status, e.getMessage(), e.clientMessageId);
	}

	/** Unreadable JSON: without this answer, the message would stay "sending" on the client forever. */
	@MessageExceptionHandler
	@SendToUser(destinations = ERREURS, broadcast = false)
	public ErreurStomp surMessageIllisible(MessageConversionException e) {
		return new ErreurStomp(400, "Message illisible", null);
	}

	@MessageExceptionHandler
	@SendToUser(destinations = ERREURS, broadcast = false)
	public ErreurStomp surErreur(Exception e) {
		LOG.error("Échec de l'envoi STOMP", e);
		return new ErreurStomp(500, "Erreur du serveur, réessayez", null);
	}
}
