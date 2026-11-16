package com.yourcaryourway.chat.service;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.yourcaryourway.chat.entity.Utilisateur;
import com.yourcaryourway.chat.exception.UnauthorizedException;
import com.yourcaryourway.chat.repository.UtilisateurRepository;

/**
 * Finds the user behind a valid token. A well-signed token whose user no longer exists is refused (401),
 * and the role that counts is the one in the database, not the one in the token.
 */
@Service
public class ActeurService {

	private final UtilisateurRepository utilisateurs;

	public ActeurService(UtilisateurRepository utilisateurs) {
		this.utilisateurs = utilisateurs;
	}

	public Utilisateur courant(String sujet) {
		try {
			return utilisateurs.findById(UUID.fromString(sujet)).orElseThrow(ActeurService::inconnu);
		} catch (IllegalArgumentException e) {
			throw inconnu();
		}
	}

	private static UnauthorizedException inconnu() {
		return new UnauthorizedException("Utilisateur inconnu");
	}
}
