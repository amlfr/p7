package com.yourcaryourway.chat.config;

import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.yourcaryourway.chat.entity.Role;
import com.yourcaryourway.chat.entity.Utilisateur;
import com.yourcaryourway.chat.repository.UtilisateurRepository;

/** Demo accounts, created at startup if missing. Dev profile only: the password is public. */
@Component
@Profile("dev")
public class DemoAccounts implements ApplicationRunner {

	private static final String PASSWORD = "demo1234";

	private record Account(String email, String prenom, String nom, Role role) {
	}

	private static final List<Account> ACCOUNTS = List.of(
			new Account("client@demo.fr", "Camille", "Martin", Role.CLIENT),
			new Account("client2@demo.fr", "Lucas", "Bernard", Role.CLIENT),
			new Account("agent1@demo.fr", "Sofia", "Léger", Role.AGENT),
			new Account("agent2@demo.fr", "Hugo", "Moreau", Role.AGENT));

	private final UtilisateurRepository utilisateurs;
	private final PasswordEncoder passwordEncoder;

	public DemoAccounts(UtilisateurRepository utilisateurs, PasswordEncoder passwordEncoder) {
		this.utilisateurs = utilisateurs;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	public void run(ApplicationArguments args) {
		for (Account account : ACCOUNTS) {
			if (!utilisateurs.existsByEmailIgnoreCase(account.email())) {
				utilisateurs.save(new Utilisateur(account.email(), passwordEncoder.encode(PASSWORD),
						account.prenom(), account.nom(), account.role()));
			}
		}
	}
}
