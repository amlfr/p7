package com.yourcaryourway.chat.service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Masks credit card numbers in messages, keeping the last 4 digits.
 * The Luhn check and the 13 to 19 digit range avoid masking booking numbers, phone numbers or IBANs.
 */
public final class CardMasker {

	/** A whole run of digits, optionally separated by a space or a dash, with no letter attached. */
	private static final Pattern DIGIT_RUN = Pattern.compile("(?<![\\p{L}\\p{N}])\\d(?:[ -]?\\d)*+(?![\\p{L}\\p{N}])");

	private CardMasker() {
	}

	public static String mask(String text) {
		return DIGIT_RUN.matcher(text).replaceAll(m -> Matcher.quoteReplacement(maskRun(m.group())));
	}

	private static String maskRun(String run) {
		String digits = run.replaceAll("\\D", "");
		if (digits.length() < 13 || digits.length() > 19 || !luhn(digits)) {
			return run;
		}
		StringBuilder result = new StringBuilder(run);
		int toMask = digits.length() - 4;
		for (int i = 0; i < result.length() && toMask > 0; i++) {
			if (Character.isDigit(result.charAt(i))) {
				result.setCharAt(i, '*');
				toMask--;
			}
		}
		return result.toString();
	}

	private static boolean luhn(String digits) {
		int sum = 0;
		boolean doubled = false;
		for (int i = digits.length() - 1; i >= 0; i--) {
			int digit = digits.charAt(i) - '0';
			if (doubled) {
				digit = digit * 2 > 9 ? digit * 2 - 9 : digit * 2;
			}
			sum += digit;
			doubled = !doubled;
		}
		return sum % 10 == 0;
	}
}
