package com.yourcaryourway.chat.exception;

import org.springframework.http.HttpStatus;

/** Unknown conversation → 404. */
public class ResourceNotFoundException extends ChatException {

	public ResourceNotFoundException(String message) {
		super(HttpStatus.NOT_FOUND, message);
	}
}
