package com.yourcaryourway.chat.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.yourcaryourway.chat.dto.ConversationChanged;
import com.yourcaryourway.chat.dto.ConversationView;
import com.yourcaryourway.chat.dto.SendMessageRequest;
import com.yourcaryourway.chat.dto.MessageSaved;
import com.yourcaryourway.chat.dto.MessageView;
import com.yourcaryourway.chat.entity.Conversation;
import com.yourcaryourway.chat.entity.Message;
import com.yourcaryourway.chat.entity.Role;
import com.yourcaryourway.chat.entity.ConversationStatus;
import com.yourcaryourway.chat.entity.AuthorType;
import com.yourcaryourway.chat.entity.User;
import com.yourcaryourway.chat.exception.ConflictException;
import com.yourcaryourway.chat.exception.ForbiddenException;
import com.yourcaryourway.chat.exception.ResourceNotFoundException;
import com.yourcaryourway.chat.exception.ValidationException;
import com.yourcaryourway.chat.mapper.ConversationMapper;
import com.yourcaryourway.chat.repository.ConversationRepository;
import com.yourcaryourway.chat.repository.MessageRepository;

@Service
public class ConversationService {

	private final ConversationRepository conversations;
	private final MessageRepository messages;
	private final ConversationMapper mapper;
	private final ApplicationEventPublisher events;
	private final TransactionTemplate transaction;
	private final int maxLength;

	public ConversationService(ConversationRepository conversations, MessageRepository messages,
			ConversationMapper mapper, ApplicationEventPublisher events, TransactionTemplate transaction,
			@Value("${app.chat.message-max-length}") int maxLength) {
		this.conversations = conversations;
		this.messages = messages;
		this.mapper = mapper;
		this.events = events;
		this.transaction = transaction;
		this.maxLength = maxLength;
	}

	/**
	 * Opens a conversation, or returns the one already open: a client has only one at a time.
	 * Two simultaneous opens are settled by the unique index conversation_open_unique.
	 */
	public ConversationView open(User client) {
		requireRole(client, Role.CLIENT);
		try {
			return transaction.execute(status -> conversations
					.findOpenByClient(client.getId(), ConversationStatus.CLOSED)
					.map(mapper::toView)
					.orElseGet(() -> create(client)));
		} catch (DataIntegrityViolationException lost) {
			return transaction.execute(status -> conversations
					.findOpenByClient(client.getId(), ConversationStatus.CLOSED)
					.map(mapper::toView)
					.orElseThrow(() -> lost));
		}
	}

	private ConversationView create(User client) {
		Conversation conversation = conversations.saveAndFlush(new Conversation(client, client.getPreferredLanguage()));
		ConversationView view = mapper.toView(conversation);
		events.publishEvent(new ConversationChanged(view));
		return view;
	}

	@Transactional(readOnly = true)
	public List<ConversationView> listMine(User user) {
		List<Conversation> list = user.getRole() == Role.AGENT
				? conversations.findByAgent(user.getId())
				: conversations.findByClient(user.getId());
		return list.stream().map(mapper::toView).toList();
	}

	@Transactional(readOnly = true)
	public List<ConversationView> queue(User agent) {
		requireRole(agent, Role.AGENT);
		return conversations.findByStatusOldestFirst(ConversationStatus.WAITING).stream()
				.map(mapper::toView).toList();
	}

	@Transactional(readOnly = true)
	public ConversationView get(User user, UUID id) {
		Conversation conversation = conversations.findWithParticipants(id).orElseThrow(this::notFound);
		requireParticipant(user, conversation);
		return mapper.toView(conversation);
	}

	@Transactional
	public ConversationView takeOver(User agent, UUID id) {
		requireRole(agent, Role.AGENT);
		int updated = conversations.takeOver(id, agent, Instant.now(),
				ConversationStatus.WAITING, ConversationStatus.IN_PROGRESS);
		if (updated == 0) {
			if (!conversations.existsById(id)) {
				throw notFound();
			}
			throw new ConflictException("Conversation déjà prise en charge ou clôturée");
		}
		Conversation conversation = conversations.findWithParticipants(id).orElseThrow(this::notFound);
		addSystemMessage(conversation, "Un agent a rejoint la conversation.");
		ConversationView view = mapper.toView(conversation);
		events.publishEvent(new ConversationChanged(view));
		return view;
	}

	@Transactional
	public ConversationView close(User agent, UUID id) {
		requireRole(agent, Role.AGENT);
		Conversation conversation = conversations.findForUpdate(id).orElseThrow(this::notFound);
		requireParticipant(agent, conversation);
		if (conversation.getStatus() == ConversationStatus.CLOSED) {
			throw new ConflictException("Conversation déjà clôturée");
		}
		conversation.close(Instant.now());
		addSystemMessage(conversation, "La conversation est clôturée.");
		ConversationView view = mapper.toView(conversation);
		events.publishEvent(new ConversationChanged(view));
		return view;
	}

	@Transactional(readOnly = true)
	public List<MessageView> messages(User user, UUID id, int after) {
		checkAccess(user, id);
		return messages.findAfter(id, after).stream().map(mapper::toView).toList();
	}

	/** The lock on the conversation guarantees numbering with no gap or duplicate. */
	@Transactional
	public MessageView send(User author, UUID id, SendMessageRequest request) {
		String content = validate(request);
		Conversation conversation = conversations.findForUpdate(id).orElseThrow(this::notFound);
		requireParticipant(author, conversation);

		// Resend after a lost ack: re-broadcast the existing message instead of creating a second one.
		if (request.clientMessageId() != null) {
			var existing = messages.findByClientMessageId(id, request.clientMessageId());
			if (existing.isPresent()) {
				MessageView view = mapper.toView(existing.get());
				events.publishEvent(new MessageSaved(view));
				return view;
			}
		}
		if (conversation.getStatus() == ConversationStatus.CLOSED) {
			throw new ConflictException("Conversation clôturée");
		}

		AuthorType type = author.getRole() == Role.AGENT ? AuthorType.AGENT : AuthorType.CLIENT;
		return save(conversation, author, type, CardMasker.mask(content), request.clientMessageId());
	}

	/** Allows reading and subscribing: the conversation's client or the agent who took it over. */
	@Transactional(readOnly = true)
	public void checkAccess(User user, UUID id) {
		requireParticipant(user, conversations.findById(id).orElseThrow(this::notFound));
	}

	private void addSystemMessage(Conversation conversation, String content) {
		save(conversation, null, AuthorType.SYSTEM, content, null);
	}

	private MessageView save(Conversation conversation, User author, AuthorType type, String content,
			UUID clientMessageId) {
		int number = messages.findLastNumber(conversation.getId()) + 1;
		Message message = messages.save(new Message(conversation, number, author, type, content, clientMessageId));
		MessageView view = mapper.toView(message);
		events.publishEvent(new MessageSaved(view));
		return view;
	}

	private String validate(SendMessageRequest request) {
		String content = request.content() == null ? "" : request.content().strip();
		if (content.isEmpty()) {
			throw new ValidationException("Le message est vide");
		}
		if (content.length() > maxLength) {
			throw new ValidationException("Le message dépasse " + maxLength + " caractères");
		}
		return content;
	}

	private void requireRole(User user, Role role) {
		if (user.getRole() != role) {
			throw new ForbiddenException("Action non autorisée pour ce rôle");
		}
	}

	private void requireParticipant(User user, Conversation conversation) {
		boolean client = conversation.getClient().getId().equals(user.getId());
		boolean agent = conversation.getAgent() != null && conversation.getAgent().getId().equals(user.getId());
		if (!client && !agent) {
			throw new ForbiddenException("Accès refusé à cette conversation");
		}
	}

	private ResourceNotFoundException notFound() {
		return new ResourceNotFoundException("Conversation introuvable");
	}
}
