package com.yourcaryourway.chat.mapper;

import org.springframework.stereotype.Component;

import com.yourcaryourway.chat.dto.ConversationView;
import com.yourcaryourway.chat.dto.MessageView;
import com.yourcaryourway.chat.entity.Conversation;
import com.yourcaryourway.chat.entity.Message;
import com.yourcaryourway.chat.entity.User;

/** Turns entities into the DTOs the API returns. */
@Component
public class ConversationMapper {

	public ConversationView toView(Conversation c) {
		User agent = c.getAgent();
		return new ConversationView(c.getId(), c.getStatus(), c.getClient().getId(), fullName(c.getClient()),
				agent == null ? null : agent.getId(), agent == null ? null : fullName(agent),
				c.getLanguage(), c.getCreatedAt(), c.getTakenOverAt(), c.getClosedAt());
	}

	public MessageView toView(Message m) {
		return new MessageView(m.getId(), m.getConversation().getId(), m.getNumber(), m.getAuthorType(),
				m.getAuthor() == null ? null : m.getAuthor().getId(), m.getContent(), m.getClientMessageId(),
				m.getSentAt());
	}

	private String fullName(User u) {
		return u.getFirstName() + " " + u.getLastName();
	}
}
