package com.yourcaryourway.chat.exception;

import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.yourcaryourway.chat.dto.ErrorResponse;

@RestControllerAdvice
public class GlobalExceptionHandler {

	/** @Valid failures → 400 in the ErrorResponse shape. */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public ErrorResponse handleValidation(MethodArgumentNotValidException ex) {
		String message = ex.getBindingResult().getFieldErrors().stream()
				.map(error -> error.getField() + " : " + error.getDefaultMessage())
				.collect(Collectors.joining("; "));
		return ErrorResponse.of(HttpStatus.BAD_REQUEST, message);
	}

	/** Business exceptions → the status the exception carries, in the ErrorResponse shape. */
	@ExceptionHandler(ChatException.class)
	public ResponseEntity<ErrorResponse> handleChat(ChatException ex) {
		return ResponseEntity.status(ex.getStatus()).body(ErrorResponse.of(ex.getStatus(), ex.getMessage()));
	}
}
