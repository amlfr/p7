package com.yourcaryourway.chat.exception;

import org.springframework.http.HttpStatus;

/** Authenticated but not allowed: wrong role, or someone else's conversation → 403. */
public class ForbiddenException extends ChatException {

	public ForbiddenException(String message) {
		super(HttpStatus.FORBIDDEN, message);
	}
}
