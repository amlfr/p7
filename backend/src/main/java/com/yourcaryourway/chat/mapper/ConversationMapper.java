package com.yourcaryourway.chat.mapper;

import org.springframework.stereotype.Component;

import com.yourcaryourway.chat.dto.ConversationVue;
import com.yourcaryourway.chat.dto.MessageVue;
import com.yourcaryourway.chat.entity.Conversation;
import com.yourcaryourway.chat.entity.Message;
import com.yourcaryourway.chat.entity.Utilisateur;

/** Turns entities into the DTOs the API returns. */
@Component
public class ConversationMapper {

	public ConversationVue toVue(Conversation c) {
		Utilisateur agent = c.getAgent();
		return new ConversationVue(c.getId(), c.getStatut(), c.getClient().getId(), nomComplet(c.getClient()),
				agent == null ? null : agent.getId(), agent == null ? null : nomComplet(agent),
				c.getLangue(), c.getCreeLe(), c.getPriseEnChargeLe(), c.getClotureeLe());
	}

	public MessageVue toVue(Message m) {
		return new MessageVue(m.getId(), m.getConversation().getId(), m.getNumero(), m.getTypeAuteur(),
				m.getAuteur() == null ? null : m.getAuteur().getId(), m.getContenu(), m.getClientMessageId(),
				m.getEnvoyeLe());
	}

	private String nomComplet(Utilisateur u) {
		return u.getPrenom() + " " + u.getNom();
	}
}
