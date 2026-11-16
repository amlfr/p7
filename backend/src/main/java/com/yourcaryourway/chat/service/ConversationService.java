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

import com.yourcaryourway.chat.dto.ConversationChangee;
import com.yourcaryourway.chat.dto.ConversationVue;
import com.yourcaryourway.chat.dto.EnvoiMessage;
import com.yourcaryourway.chat.dto.MessageEnregistre;
import com.yourcaryourway.chat.dto.MessageVue;
import com.yourcaryourway.chat.entity.Conversation;
import com.yourcaryourway.chat.entity.Message;
import com.yourcaryourway.chat.entity.Role;
import com.yourcaryourway.chat.entity.StatutConversation;
import com.yourcaryourway.chat.entity.TypeAuteur;
import com.yourcaryourway.chat.entity.Utilisateur;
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
	private final ApplicationEventPublisher evenements;
	private final TransactionTemplate transaction;
	private final int longueurMax;

	public ConversationService(ConversationRepository conversations, MessageRepository messages,
			ConversationMapper mapper, ApplicationEventPublisher evenements, TransactionTemplate transaction,
			@Value("${app.tchat.message-max-length}") int longueurMax) {
		this.conversations = conversations;
		this.messages = messages;
		this.mapper = mapper;
		this.evenements = evenements;
		this.transaction = transaction;
		this.longueurMax = longueurMax;
	}

	/**
	 * Opens a conversation, or returns the one already open: a client has only one at a time.
	 * Two simultaneous opens are settled by the unique index conversation_ouverte_unique.
	 */
	public ConversationVue ouvrir(Utilisateur client) {
		exigerRole(client, Role.CLIENT);
		try {
			return transaction.execute(status -> conversations
					.findOpenByClient(client.getId(), StatutConversation.CLOTUREE)
					.map(mapper::toVue)
					.orElseGet(() -> creer(client)));
		} catch (DataIntegrityViolationException perdue) {
			return transaction.execute(status -> conversations
					.findOpenByClient(client.getId(), StatutConversation.CLOTUREE)
					.map(mapper::toVue)
					.orElseThrow(() -> perdue));
		}
	}

	private ConversationVue creer(Utilisateur client) {
		Conversation conversation = conversations.saveAndFlush(new Conversation(client, client.getLanguePreferee()));
		ConversationVue vue = mapper.toVue(conversation);
		evenements.publishEvent(new ConversationChangee(vue));
		return vue;
	}

	@Transactional(readOnly = true)
	public List<ConversationVue> mesConversations(Utilisateur utilisateur) {
		List<Conversation> liste = utilisateur.getRole() == Role.AGENT
				? conversations.findByAgent(utilisateur.getId())
				: conversations.findByClient(utilisateur.getId());
		return liste.stream().map(mapper::toVue).toList();
	}

	@Transactional(readOnly = true)
	public List<ConversationVue> fileAttente(Utilisateur agent) {
		exigerRole(agent, Role.AGENT);
		return conversations.findByStatutOldestFirst(StatutConversation.EN_ATTENTE).stream()
				.map(mapper::toVue).toList();
	}

	@Transactional(readOnly = true)
	public ConversationVue detail(Utilisateur utilisateur, UUID id) {
		Conversation conversation = conversations.findWithParticipants(id).orElseThrow(this::introuvable);
		exigerParticipant(utilisateur, conversation);
		return mapper.toVue(conversation);
	}

	@Transactional
	public ConversationVue prendreEnCharge(Utilisateur agent, UUID id) {
		exigerRole(agent, Role.AGENT);
		int modifiees = conversations.prendreEnCharge(id, agent, Instant.now(),
				StatutConversation.EN_ATTENTE, StatutConversation.EN_COURS);
		if (modifiees == 0) {
			if (!conversations.existsById(id)) {
				throw introuvable();
			}
			throw new ConflictException("Conversation déjà prise en charge ou clôturée");
		}
		Conversation conversation = conversations.findWithParticipants(id).orElseThrow(this::introuvable);
		ajouterMessageSysteme(conversation, "Un agent a rejoint la conversation.");
		ConversationVue vue = mapper.toVue(conversation);
		evenements.publishEvent(new ConversationChangee(vue));
		return vue;
	}

	@Transactional
	public ConversationVue cloturer(Utilisateur agent, UUID id) {
		exigerRole(agent, Role.AGENT);
		Conversation conversation = conversations.findForUpdate(id).orElseThrow(this::introuvable);
		exigerParticipant(agent, conversation);
		if (conversation.getStatut() == StatutConversation.CLOTUREE) {
			throw new ConflictException("Conversation déjà clôturée");
		}
		conversation.cloturer(Instant.now());
		ajouterMessageSysteme(conversation, "La conversation est clôturée.");
		ConversationVue vue = mapper.toVue(conversation);
		evenements.publishEvent(new ConversationChangee(vue));
		return vue;
	}

	@Transactional(readOnly = true)
	public List<MessageVue> messages(Utilisateur utilisateur, UUID id, int apres) {
		verifierAcces(utilisateur, id);
		return messages.findAfter(id, apres).stream().map(mapper::toVue).toList();
	}

	/** The lock on the conversation guarantees numbering with no gap or duplicate. */
	@Transactional
	public MessageVue envoyer(Utilisateur auteur, UUID id, EnvoiMessage envoi) {
		String contenu = valider(envoi);
		Conversation conversation = conversations.findForUpdate(id).orElseThrow(this::introuvable);
		exigerParticipant(auteur, conversation);

		// Resend after a lost ack: re-broadcast the existing message instead of creating a second one.
		if (envoi.clientMessageId() != null) {
			var existant = messages.findByClientMessageId(id, envoi.clientMessageId());
			if (existant.isPresent()) {
				MessageVue vue = mapper.toVue(existant.get());
				evenements.publishEvent(new MessageEnregistre(vue));
				return vue;
			}
		}
		if (conversation.getStatut() == StatutConversation.CLOTUREE) {
			throw new ConflictException("Conversation clôturée");
		}

		TypeAuteur type = auteur.getRole() == Role.AGENT ? TypeAuteur.AGENT : TypeAuteur.CLIENT;
		return enregistrer(conversation, auteur, type, MasqueCarte.masquer(contenu), envoi.clientMessageId());
	}

	/** Allows reading and subscribing: the conversation's client or the agent who took it over. */
	@Transactional(readOnly = true)
	public void verifierAcces(Utilisateur utilisateur, UUID id) {
		exigerParticipant(utilisateur, conversations.findById(id).orElseThrow(this::introuvable));
	}

	private void ajouterMessageSysteme(Conversation conversation, String contenu) {
		enregistrer(conversation, null, TypeAuteur.SYSTEME, contenu, null);
	}

	private MessageVue enregistrer(Conversation conversation, Utilisateur auteur, TypeAuteur type, String contenu,
			UUID clientMessageId) {
		int numero = messages.findLastNumero(conversation.getId()) + 1;
		Message message = messages.save(new Message(conversation, numero, auteur, type, contenu, clientMessageId));
		MessageVue vue = mapper.toVue(message);
		evenements.publishEvent(new MessageEnregistre(vue));
		return vue;
	}

	private String valider(EnvoiMessage envoi) {
		String contenu = envoi.contenu() == null ? "" : envoi.contenu().strip();
		if (contenu.isEmpty()) {
			throw new ValidationException("Le message est vide");
		}
		if (contenu.length() > longueurMax) {
			throw new ValidationException("Le message dépasse " + longueurMax + " caractères");
		}
		return contenu;
	}

	private void exigerRole(Utilisateur utilisateur, Role role) {
		if (utilisateur.getRole() != role) {
			throw new ForbiddenException("Action non autorisée pour ce rôle");
		}
	}

	private void exigerParticipant(Utilisateur utilisateur, Conversation conversation) {
		boolean client = conversation.getClient().getId().equals(utilisateur.getId());
		boolean agent = conversation.getAgent() != null && conversation.getAgent().getId().equals(utilisateur.getId());
		if (!client && !agent) {
			throw new ForbiddenException("Accès refusé à cette conversation");
		}
	}

	private ResourceNotFoundException introuvable() {
		return new ResourceNotFoundException("Conversation introuvable");
	}
}
