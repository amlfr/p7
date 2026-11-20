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

import com.yourcaryourway.chat.dto.ConversationView;
import com.yourcaryourway.chat.dto.MessageView;
import com.yourcaryourway.chat.entity.User;
import com.yourcaryourway.chat.service.CurrentUserService;
import com.yourcaryourway.chat.service.ConversationService;

@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

	private final ConversationService service;
	private final CurrentUserService currentUsers;

	public ConversationController(ConversationService service, CurrentUserService currentUsers) {
		this.service = service;
		this.currentUsers = currentUsers;
	}

	@PostMapping
	public ConversationView open(@AuthenticationPrincipal Jwt jwt) {
		return service.open(currentUser(jwt));
	}

	@GetMapping
	public List<ConversationView> listMine(@AuthenticationPrincipal Jwt jwt) {
		return service.listMine(currentUser(jwt));
	}

	@GetMapping("/queue")
	public List<ConversationView> queue(@AuthenticationPrincipal Jwt jwt) {
		return service.queue(currentUser(jwt));
	}

	@GetMapping("/{id}")
	public ConversationView get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
		return service.get(currentUser(jwt), id);
	}

	@PostMapping("/{id}/take-over")
	public ConversationView takeOver(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
		return service.takeOver(currentUser(jwt), id);
	}

	@PostMapping("/{id}/close")
	public ConversationView close(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
		return service.close(currentUser(jwt), id);
	}

	@GetMapping("/{id}/messages")
	public List<MessageView> messages(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
			@RequestParam(defaultValue = "0") int after) {
		return service.messages(currentUser(jwt), id, after);
	}

	private User currentUser(Jwt jwt) {
		return currentUsers.resolve(jwt.getSubject());
	}
}
