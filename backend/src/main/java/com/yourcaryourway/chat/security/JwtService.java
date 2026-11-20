package com.yourcaryourway.chat.security;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

	private final JwtEncoder encoder;
	private final Duration validity;

	public JwtService(JwtEncoder encoder, @Value("${app.jwt.validity}") Duration validity) {
		this.encoder = encoder;
		this.validity = validity;
	}

	public String generateToken(UUID userId, String name, String role) {
		Instant now = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.subject(userId.toString())
				.claim("name", name)
				.claim("role", role)
				.issuedAt(now)
				.expiresAt(now.plus(validity))
				.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
	}

	public long getExpiresInSeconds() {
		return validity.toSeconds();
	}
}
