package com.yourcaryourway.chat.security;

import java.security.Principal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;

import com.yourcaryourway.chat.entity.Role;
import com.yourcaryourway.chat.entity.Utilisateur;
import com.yourcaryourway.chat.exception.ChatException;
import com.yourcaryourway.chat.service.ActeurService;
import com.yourcaryourway.chat.service.ConversationService;

/**
 * Authenticates the CONNECT frame and authorises each SUBSCRIBE and SEND. A refusal produces an ERROR
 * frame, which closes the connection. Token expiry is checked on each frame: a session doesn't outlive it.
 */
@Component
public class StompAuthInterceptor implements ChannelInterceptor {

	private static final String EXPIRATION = "expiration-jeton";
	private static final String BEARER = "Bearer ";
	private static final Pattern TOPIC_CONVERSATION = Pattern
			.compile("^/topic/conversations/([0-9a-fA-F-]{36})/(messages|etat)$");
	private static final String TOPIC_FILE_ATTENTE = "/topic/file-attente";
	private static final String QUEUE_ERREURS = "/user/queue/erreurs";
	private static final String PREFIXE_APPLICATION = "/app/";

	private final JwtDecoder decodeur;
	private final ActeurService acteurs;
	private final ConversationService conversations;

	public StompAuthInterceptor(JwtDecoder decodeur, ActeurService acteurs, ConversationService conversations) {
		this.decodeur = decodeur;
		this.acteurs = acteurs;
		this.conversations = conversations;
	}

	private record Connecte(String name) implements Principal {
		@Override
		public String getName() {
			return name;
		}
	}

	@Override
	public Message<?> preSend(Message<?> message, MessageChannel channel) {
		StompHeaderAccessor entetes = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
		if (entetes == null || entetes.getCommand() == null) {
			return message;
		}
		StompCommand commande = entetes.getCommand();
		if (commande == StompCommand.CONNECT || commande == StompCommand.STOMP) {
			connecter(entetes);
		} else if (commande == StompCommand.SUBSCRIBE) {
			autoriserAbonnement(entetes, verifierSession(entetes));
		} else if (commande == StompCommand.SEND) {
			verifierSession(entetes);
			autoriserEnvoi(entetes);
		}
		return message;
	}

	private void connecter(StompHeaderAccessor entetes) {
		String autorisation = entetes.getFirstNativeHeader("Authorization");
		if (autorisation == null || !autorisation.startsWith(BEARER)) {
			throw new MessagingException("Jeton manquant");
		}
		Jwt jeton;
		try {
			jeton = decodeur.decode(autorisation.substring(BEARER.length()));
		} catch (JwtException e) {
			throw new MessagingException("Jeton invalide");
		}
		acteur(jeton.getSubject());
		attributs(entetes).put(EXPIRATION, jeton.getExpiresAt());
		entetes.setUser(new Connecte(jeton.getSubject()));
	}

	/** Re-checks the session on each frame: token still valid and user still exists. */
	private Utilisateur verifierSession(StompHeaderAccessor entetes) {
		if (entetes.getUser() == null) {
			throw new MessagingException("Session non authentifiée");
		}
		Instant expiration = (Instant) attributs(entetes).get(EXPIRATION);
		if (expiration == null || !Instant.now().isBefore(expiration)) {
			throw new MessagingException("Jeton expiré");
		}
		return acteur(entetes.getUser().getName());
	}

	private void autoriserAbonnement(StompHeaderAccessor entetes, Utilisateur utilisateur) {
		String destination = String.valueOf(entetes.getDestination());
		if (QUEUE_ERREURS.equals(destination)) {
			return;
		}
		if (TOPIC_FILE_ATTENTE.equals(destination)) {
			if (utilisateur.getRole() != Role.AGENT) {
				throw new MessagingException("File d'attente réservée aux agents");
			}
			return;
		}
		Matcher topic = TOPIC_CONVERSATION.matcher(destination);
		if (!topic.matches()) {
			throw new MessagingException("Destination non autorisée");
		}
		try {
			conversations.verifierAcces(utilisateur, UUID.fromString(topic.group(1)));
		} catch (ChatException | IllegalArgumentException e) {
			throw new MessagingException("Accès refusé à cette conversation");
		}
	}

	/** Only the controller may publish: a direct SEND to /topic would impersonate the server to subscribers. */
	private void autoriserEnvoi(StompHeaderAccessor entetes) {
		String destination = entetes.getDestination();
		if (destination == null || !destination.startsWith(PREFIXE_APPLICATION)) {
			throw new MessagingException("Destination non autorisée");
		}
	}

	private Utilisateur acteur(String sujet) {
		try {
			return acteurs.courant(sujet);
		} catch (ChatException e) {
			throw new MessagingException("Utilisateur inconnu");
		}
	}

	private Map<String, Object> attributs(StompHeaderAccessor entetes) {
		Map<String, Object> attributs = entetes.getSessionAttributes();
		if (attributs == null) {
			throw new MessagingException("Session WebSocket absente");
		}
		return attributs;
	}
}
