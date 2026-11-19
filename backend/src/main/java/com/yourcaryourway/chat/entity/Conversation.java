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
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "conversation",
		indexes = {
				@Index(name = "conversation_queue_idx", columnList = "status, created_at"),
				@Index(name = "conversation_client_idx", columnList = "client_id"),
				@Index(name = "conversation_agent_idx", columnList = "agent_id")
		},
		// a conversation that was taken over or closed always has an agent
		check = @CheckConstraint(name = "conversation_agent_once_taken",
				constraint = "status = 'WAITING' OR agent_id IS NOT NULL"))
public class Conversation {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "client_id", nullable = false)
	private User client;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "agent_id")
	private User agent;

	@Column(nullable = false, columnDefinition = "char(2)")
	private String language;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ConversationStatus status;

	@CreationTimestamp
	@ColumnDefault("now()")
	@Column(nullable = false, updatable = false)
	private Instant createdAt;

	private Instant takenOverAt;

	private Instant closedAt;

	@Version
	@ColumnDefault("0")
	@Column(nullable = false)
	private long version;

	protected Conversation() {
	}

	public Conversation(User client, String language) {
		this.client = client;
		this.language = language;
		this.status = ConversationStatus.WAITING;
	}

	public void close(Instant at) {
		this.status = ConversationStatus.CLOSED;
		this.closedAt = at;
	}

	public UUID getId() {
		return id;
	}

	public User getClient() {
		return client;
	}

	public User getAgent() {
		return agent;
	}

	public UUID getReservationId() {
		return reservationId;
	}

	public String getLanguage() {
		return language;
	}

	public ConversationStatus getStatus() {
		return status;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getTakenOverAt() {
		return takenOverAt;
	}

	public Instant getClosedAt() {
		return closedAt;
	}

	public long getVersion() {
		return version;
	}
}
