package com.yourcaryourway.chat.comptes;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "utilisateur")
public class Utilisateur {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(nullable = false, unique = true, length = 254)
	private String email;

	@Column(nullable = false, length = 100)
	private String motDePasseHash;

	@Column(nullable = false, length = 100)
	private String prenom;

	@Column(nullable = false, length = 100)
	private String nom;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private Role role;

	@ColumnDefault("'fr'")
	@Column(nullable = false, columnDefinition = "char(2)")
	private String languePreferee = "fr";

	@CreationTimestamp
	@ColumnDefault("now()")
	@Column(nullable = false, updatable = false)
	private Instant creeLe;

	protected Utilisateur() {
	}

	public Utilisateur(String email, String motDePasseHash, String prenom, String nom, Role role) {
		this.email = email;
		this.motDePasseHash = motDePasseHash;
		this.prenom = prenom;
		this.nom = nom;
		this.role = role;
	}

	public UUID getId() {
		return id;
	}

	public String getEmail() {
		return email;
	}

	public String getMotDePasseHash() {
		return motDePasseHash;
	}

	public String getPrenom() {
		return prenom;
	}

	public String getNom() {
		return nom;
	}

	public Role getRole() {
		return role;
	}

	public String getLanguePreferee() {
		return languePreferee;
	}

	public Instant getCreeLe() {
		return creeLe;
	}
}
