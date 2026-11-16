package com.yourcaryourway.chat.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.yourcaryourway.chat.entity.Utilisateur;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, UUID> {

	Optional<Utilisateur> findByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCase(String email);
}
