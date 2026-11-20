package com.yourcaryourway.chat.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** 200 body of POST /api/auth/login. */
public record TokenResponse(
		String token,
		@JsonProperty("expires_in") long expiresIn) {
}
