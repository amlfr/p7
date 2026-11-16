package com.yourcaryourway.chat.exception;

import org.springframework.http.HttpStatus;

/** Wrong credentials, or a token whose user no longer exists → 401. */
public class UnauthorizedException extends ChatException {

	public UnauthorizedException(String message) {
		super(HttpStatus.UNAUTHORIZED, message);
	}
}
