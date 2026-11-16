package com.yourcaryourway.chat.service;

import java.util.regex.Pattern;

/**
 * Masque les numéros de carte bancaire dans les messages, en gardant les 4 derniers chiffres.
 * Le contrôle de Luhn et la plage de 13 à 19 chiffres évitent de masquer les numéros de réservation,
 * de téléphone ou les IBAN.
 */
public final class MasqueCarte {

	/** Une suite complète de chiffres, éventuellement séparés par une espace ou un tiret, sans lettre collée. */
	private static final Pattern SUITE = Pattern.compile("(?<![\\p{L}\\p{N}])\\d(?:[ -]?\\d)*+(?![\\p{L}\\p{N}])");

	private MasqueCarte() {
	}

	public static String masquer(String texte) {
		return SUITE.matcher(texte).replaceAll(m -> java.util.regex.Matcher.quoteReplacement(masquerSuite(m.group())));
	}

	private static String masquerSuite(String suite) {
		String chiffres = suite.replaceAll("\\D", "");
		if (chiffres.length() < 13 || chiffres.length() > 19 || !luhn(chiffres)) {
			return suite;
		}
		StringBuilder resultat = new StringBuilder(suite);
		int aMasquer = chiffres.length() - 4;
		for (int i = 0; i < resultat.length() && aMasquer > 0; i++) {
			if (Character.isDigit(resultat.charAt(i))) {
				resultat.setCharAt(i, '*');
				aMasquer--;
			}
		}
		return resultat.toString();
	}

	private static boolean luhn(String chiffres) {
		int somme = 0;
		boolean doubler = false;
		for (int i = chiffres.length() - 1; i >= 0; i--) {
			int chiffre = chiffres.charAt(i) - '0';
			if (doubler) {
				chiffre = chiffre * 2 > 9 ? chiffre * 2 - 9 : chiffre * 2;
			}
			somme += chiffre;
			doubler = !doubler;
		}
		return somme % 10 == 0;
	}
}
