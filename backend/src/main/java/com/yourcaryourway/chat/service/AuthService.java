package com.yourcaryourway.chat.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.yourcaryourway.chat.dto.LoginRequest;
import com.yourcaryourway.chat.dto.TokenResponse;
import com.yourcaryourway.chat.entity.Utilisateur;
import com.yourcaryourway.chat.exception.UnauthorizedException;
import com.yourcaryourway.chat.repository.UtilisateurRepository;
import com.yourcaryourway.chat.security.JwtService;

@Service
public class AuthService {

	private final UtilisateurRepository utilisateurs;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;

	public AuthService(UtilisateurRepository utilisateurs, PasswordEncoder passwordEncoder, JwtService jwtService) {
		this.utilisateurs = utilisateurs;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
	}

	/** Validates credentials and returns a signed JWT. Same 401 whether or not the email exists. */
	public TokenResponse login(LoginRequest request) {
		Utilisateur utilisateur = utilisateurs.findByEmailIgnoreCase(request.email().trim())
				.filter(u -> passwordEncoder.matches(request.password(), u.getMotDePasseHash()))
				.orElseThrow(() -> new UnauthorizedException("Email ou mot de passe incorrect"));

		String token = jwtService.generateToken(utilisateur.getId(),
				utilisateur.getPrenom() + " " + utilisateur.getNom(),
				utilisateur.getRole().name());
		return new TokenResponse(token, jwtService.getExpiresInSeconds());
	}
}
