package com.yourcaryourway.chat.exception;

import org.springframework.http.HttpStatus;

/** The conversation's state forbids the action: already taken over, or already closed → 409. */
public class ConflictException extends ChatException {

	public ConflictException(String message) {
		super(HttpStatus.CONFLICT, message);
	}
}
