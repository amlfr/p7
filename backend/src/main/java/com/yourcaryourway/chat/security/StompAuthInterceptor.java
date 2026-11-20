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
import com.yourcaryourway.chat.entity.User;
import com.yourcaryourway.chat.exception.ChatException;
import com.yourcaryourway.chat.service.CurrentUserService;
import com.yourcaryourway.chat.service.ConversationService;

/**
 * Authenticates the CONNECT frame and authorises each SUBSCRIBE and SEND. A refusal produces an ERROR
 * frame, which closes the connection. Token expiry is checked on each frame: a session doesn't outlive it.
 */
@Component
public class StompAuthInterceptor implements ChannelInterceptor {

	private static final String EXPIRATION = "token-expiry";
	private static final String BEARER = "Bearer ";
	private static final Pattern TOPIC_CONVERSATION = Pattern
			.compile("^/topic/conversations/([0-9a-fA-F-]{36})/(messages|status)$");
	private static final String TOPIC_QUEUE = "/topic/queue";
	private static final String QUEUE_ERRORS = "/user/queue/errors";
	private static final String APP_PREFIX = "/app/";

	private final JwtDecoder decoder;
	private final CurrentUserService currentUsers;
	private final ConversationService conversations;

	public StompAuthInterceptor(JwtDecoder decoder, CurrentUserService currentUsers, ConversationService conversations) {
		this.decoder = decoder;
		this.currentUsers = currentUsers;
		this.conversations = conversations;
	}

	private record AuthenticatedUser(String name) implements Principal {
		@Override
		public String getName() {
			return name;
		}
	}

	@Override
	public Message<?> preSend(Message<?> message, MessageChannel channel) {
		StompHeaderAccessor headers = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
		if (headers == null || headers.getCommand() == null) {
			return message;
		}
		StompCommand command = headers.getCommand();
		if (command == StompCommand.CONNECT || command == StompCommand.STOMP) {
			connect(headers);
		} else if (command == StompCommand.SUBSCRIBE) {
			authorizeSubscribe(headers, checkSession(headers));
		} else if (command == StompCommand.SEND) {
			checkSession(headers);
			authorizeSend(headers);
		}
		return message;
	}

	private void connect(StompHeaderAccessor headers) {
		String authorization = headers.getFirstNativeHeader("Authorization");
		if (authorization == null || !authorization.startsWith(BEARER)) {
			throw new MessagingException("Jeton manquant");
		}
		Jwt jwt;
		try {
			jwt = decoder.decode(authorization.substring(BEARER.length()));
		} catch (JwtException e) {
			throw new MessagingException("Jeton invalide");
		}
		resolveUser(jwt.getSubject());
		sessionAttributes(headers).put(EXPIRATION, jwt.getExpiresAt());
		headers.setUser(new AuthenticatedUser(jwt.getSubject()));
	}

	/** Re-checks the session on each frame: token still valid and user still exists. */
	private User checkSession(StompHeaderAccessor headers) {
		if (headers.getUser() == null) {
			throw new MessagingException("Session non authentifiée");
		}
		Instant expiration = (Instant) sessionAttributes(headers).get(EXPIRATION);
		if (expiration == null || !Instant.now().isBefore(expiration)) {
			throw new MessagingException("Jeton expiré");
		}
		return resolveUser(headers.getUser().getName());
	}

	private void authorizeSubscribe(StompHeaderAccessor headers, User user) {
		String destination = String.valueOf(headers.getDestination());
		if (QUEUE_ERRORS.equals(destination)) {
			return;
		}
		if (TOPIC_QUEUE.equals(destination)) {
			if (user.getRole() != Role.AGENT) {
				throw new MessagingException("File d'attente réservée aux agents");
			}
			return;
		}
		Matcher topic = TOPIC_CONVERSATION.matcher(destination);
		if (!topic.matches()) {
			throw new MessagingException("Destination non autorisée");
		}
		try {
			conversations.checkAccess(user, UUID.fromString(topic.group(1)));
		} catch (ChatException | IllegalArgumentException e) {
			throw new MessagingException("Accès refusé à cette conversation");
		}
	}

	/** Only the controller may publish: a direct SEND to /topic would impersonate the server to subscribers. */
	private void authorizeSend(StompHeaderAccessor headers) {
		String destination = headers.getDestination();
		if (destination == null || !destination.startsWith(APP_PREFIX)) {
			throw new MessagingException("Destination non autorisée");
		}
	}

	private User resolveUser(String subject) {
		try {
			return currentUsers.resolve(subject);
		} catch (ChatException e) {
			throw new MessagingException("Utilisateur inconnu");
		}
	}

	private Map<String, Object> sessionAttributes(StompHeaderAccessor headers) {
		Map<String, Object> attributes = headers.getSessionAttributes();
		if (attributes == null) {
			throw new MessagingException("Session WebSocket absente");
		}
		return attributes;
	}
}
