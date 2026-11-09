package com.yourcaryourway.chat.tchat;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;

import com.yourcaryourway.chat.comptes.Utilisateur;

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
				@UniqueConstraint(name = "message_numero_unique",
						columnNames = { "conversation_id", "numero" }),
				@UniqueConstraint(name = "message_idempotence_unique",
						columnNames = { "conversation_id", "client_message_id" })
		},
		check = {
				@CheckConstraint(name = "message_contenu_non_vide",
						constraint = "length(contenu) > 0"),
				@CheckConstraint(name = "message_auteur_coherent",
						constraint = "(type_auteur = 'SYSTEME') = (auteur_id IS NULL)")
		})
public class Message {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "conversation_id", nullable = false)
	private Conversation conversation;

	// numéro d'ordre dans la conversation : 1, 2, 3…
	@Column(nullable = false)
	private int numero;

	// NULL pour un message système
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "auteur_id")
	private Utilisateur auteur;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private TypeAuteur typeAuteur;

	@Column(nullable = false, length = 2000)
	private String contenu;

	// généré par le frontend : rend l'envoi idempotent
	private UUID clientMessageId;

	@CreationTimestamp
	@ColumnDefault("now()")
	@Column(nullable = false, updatable = false)
	private Instant envoyeLe;

	protected Message() {
	}

	public Message(Conversation conversation, int numero, Utilisateur auteur, TypeAuteur typeAuteur,
			String contenu, UUID clientMessageId) {
		this.conversation = conversation;
		this.numero = numero;
		this.auteur = auteur;
		this.typeAuteur = typeAuteur;
		this.contenu = contenu;
		this.clientMessageId = clientMessageId;
	}

	public Long getId() {
		return id;
	}

	public Conversation getConversation() {
		return conversation;
	}

	public int getNumero() {
		return numero;
	}

	public Utilisateur getAuteur() {
		return auteur;
	}

	public TypeAuteur getTypeAuteur() {
		return typeAuteur;
	}

	public String getContenu() {
		return contenu;
	}

	public UUID getClientMessageId() {
		return clientMessageId;
	}

	public Instant getEnvoyeLe() {
		return envoyeLe;
	}
}
