package com.yourcaryourway.chat.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.yourcaryourway.chat.dto.LoginRequest;
import com.yourcaryourway.chat.dto.TokenResponse;
import com.yourcaryourway.chat.entity.User;
import com.yourcaryourway.chat.exception.UnauthorizedException;
import com.yourcaryourway.chat.repository.UserRepository;
import com.yourcaryourway.chat.security.JwtService;

@Service
public class AuthService {

	private final UserRepository users;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;

	public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
	}

	/** Validates credentials and returns a signed JWT. Same 401 whether or not the email exists. */
	public TokenResponse login(LoginRequest request) {
		User user = users.findByEmailIgnoreCase(request.email().trim())
				.filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
				.orElseThrow(() -> new UnauthorizedException("Email ou mot de passe incorrect"));

		String token = jwtService.generateToken(user.getId(),
				user.getFirstName() + " " + user.getLastName(),
				user.getRole().name());
		return new TokenResponse(token, jwtService.getExpiresInSeconds());
	}
}
