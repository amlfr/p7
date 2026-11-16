package com.yourcaryourway.chat.exception;

import org.springframework.http.HttpStatus;

/** Invalid message content: empty or too long → 400. */
public class ValidationException extends ChatException {

	public ValidationException(String message) {
		super(HttpStatus.BAD_REQUEST, message);
	}
}
