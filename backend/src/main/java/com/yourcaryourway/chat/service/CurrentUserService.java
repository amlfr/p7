package com.yourcaryourway.chat.service;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.yourcaryourway.chat.entity.User;
import com.yourcaryourway.chat.exception.UnauthorizedException;
import com.yourcaryourway.chat.repository.UserRepository;

/**
 * Finds the user behind a valid token. A well-signed token whose user no longer exists is refused (401),
 * and the role that counts is the one in the database, not the one in the token.
 */
@Service
public class CurrentUserService {

	private final UserRepository users;

	public CurrentUserService(UserRepository users) {
		this.users = users;
	}

	public User resolve(String subject) {
		try {
			return users.findById(UUID.fromString(subject)).orElseThrow(CurrentUserService::unknownUser);
		} catch (IllegalArgumentException e) {
			throw unknownUser();
		}
	}

	private static UnauthorizedException unknownUser() {
		return new UnauthorizedException("Utilisateur inconnu");
	}
}
