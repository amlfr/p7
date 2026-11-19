package com.yourcaryourway.chat.entity;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.CheckConstraint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "message",
		uniqueConstraints = {
				@UniqueConstraint(name = "message_number_unique",
						columnNames = { "conversation_id", "number" }),
				@UniqueConstraint(name = "message_idempotency_unique",
						columnNames = { "conversation_id", "client_message_id" })
		},
		check = {
				@CheckConstraint(name = "message_content_not_empty",
						constraint = "length(content) > 0"),
				@CheckConstraint(name = "message_author_consistent",
						constraint = "(author_type = 'SYSTEM') = (author_id IS NULL)")
		})
public class Message {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "conversation_id", nullable = false)
	private Conversation conversation;

	@Column(nullable = false)
	private int number;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "author_id")
	private User author;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private AuthorType authorType;

	@Column(nullable = false, length = 2000)
	private String content;

	private UUID clientMessageId;

	@CreationTimestamp
	@ColumnDefault("now()")
	@Column(nullable = false, updatable = false)
	private Instant sentAt;

	protected Message() {
	}

	public Message(Conversation conversation, int number, User author, AuthorType authorType,
			String content, UUID clientMessageId) {
		this.conversation = conversation;
		this.number = number;
		this.author = author;
		this.authorType = authorType;
		this.content = content;
		this.clientMessageId = clientMessageId;
	}

	public Long getId() {
		return id;
	}

	public Conversation getConversation() {
		return conversation;
	}

	public int getNumber() {
		return number;
	}

	public User getAuthor() {
		return author;
	}

	public AuthorType getAuthorType() {
		return authorType;
	}

	public String getContent() {
		return content;
	}

	public UUID getClientMessageId() {
		return clientMessageId;
	}

	public Instant getSentAt() {
		return sentAt;
	}
}
