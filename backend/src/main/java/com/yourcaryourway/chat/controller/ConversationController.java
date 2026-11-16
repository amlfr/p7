package com.yourcaryourway.chat.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.yourcaryourway.chat.dto.ConversationVue;
import com.yourcaryourway.chat.dto.MessageVue;
import com.yourcaryourway.chat.entity.Utilisateur;
import com.yourcaryourway.chat.service.ActeurService;
import com.yourcaryourway.chat.service.ConversationService;

@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

	private final ConversationService service;
	private final ActeurService acteurs;

	public ConversationController(ConversationService service, ActeurService acteurs) {
		this.service = service;
		this.acteurs = acteurs;
	}

	@PostMapping
	public ConversationVue ouvrir(@AuthenticationPrincipal Jwt jwt) {
		return service.ouvrir(acteur(jwt));
	}

	@GetMapping
	public List<ConversationVue> mesConversations(@AuthenticationPrincipal Jwt jwt) {
		return service.mesConversations(acteur(jwt));
	}

	@GetMapping("/file-attente")
	public List<ConversationVue> fileAttente(@AuthenticationPrincipal Jwt jwt) {
		return service.fileAttente(acteur(jwt));
	}

	@GetMapping("/{id}")
	public ConversationVue detail(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
		return service.detail(acteur(jwt), id);
	}

	@PostMapping("/{id}/prise-en-charge")
	public ConversationVue prendreEnCharge(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
		return service.prendreEnCharge(acteur(jwt), id);
	}

	@PostMapping("/{id}/cloture")
	public ConversationVue cloturer(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
		return service.cloturer(acteur(jwt), id);
	}

	@GetMapping("/{id}/messages")
	public List<MessageVue> messages(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
			@RequestParam(defaultValue = "0") int apres) {
		return service.messages(acteur(jwt), id, apres);
	}

	private Utilisateur acteur(Jwt jwt) {
		return acteurs.courant(jwt.getSubject());
	}
}
