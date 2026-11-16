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
				@Index(name = "conversation_file_attente_idx", columnList = "statut, cree_le"),
				@Index(name = "conversation_client_idx", columnList = "client_id"),
				@Index(name = "conversation_agent_idx", columnList = "agent_id")
		},
		// une conversation prise en charge ou clôturée a forcément un agent
		check = @CheckConstraint(name = "conversation_agent_si_prise_en_charge",
				constraint = "statut = 'EN_ATTENTE' OR agent_id IS NOT NULL"))
public class Conversation {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "client_id", nullable = false)
	private Utilisateur client;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "agent_id")
	private Utilisateur agent;

	// rattachement à une réservation (US-24) : hors périmètre de la PoC, pas de table Reservation
	private UUID reservationId;

	@Column(nullable = false, columnDefinition = "char(2)")
	private String langue;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private StatutConversation statut;

	@CreationTimestamp
	@ColumnDefault("now()")
	@Column(nullable = false, updatable = false)
	private Instant creeLe;

	private Instant priseEnChargeLe;

	private Instant clotureeLe;

	// la prise en charge concurrente (POC-02) passe par une mise à jour conditionnelle : voir ConversationRepository
	@Version
	@ColumnDefault("0")
	@Column(nullable = false)
	private long version;

	protected Conversation() {
	}

	public Conversation(Utilisateur client, String langue) {
		this.client = client;
		this.langue = langue;
		this.statut = StatutConversation.EN_ATTENTE;
	}

	public void cloturer(Instant quand) {
		this.statut = StatutConversation.CLOTUREE;
		this.clotureeLe = quand;
	}

	public UUID getId() {
		return id;
	}

	public Utilisateur getClient() {
		return client;
	}

	public Utilisateur getAgent() {
		return agent;
	}

	public UUID getReservationId() {
		return reservationId;
	}

	public String getLangue() {
		return langue;
	}

	public StatutConversation getStatut() {
		return statut;
	}

	public Instant getCreeLe() {
		return creeLe;
	}

	public Instant getPriseEnChargeLe() {
		return priseEnChargeLe;
	}

	public Instant getClotureeLe() {
		return clotureeLe;
	}

	public long getVersion() {
		return version;
	}
}
