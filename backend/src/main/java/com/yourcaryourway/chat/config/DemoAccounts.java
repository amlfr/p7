package com.yourcaryourway.chat.config;

import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.yourcaryourway.chat.entity.Role;
import com.yourcaryourway.chat.entity.User;
import com.yourcaryourway.chat.repository.UserRepository;

/** Demo accounts, created at startup if missing. Dev profile only: the password is public. */
@Component
@Profile("dev")
public class DemoAccounts implements ApplicationRunner {

	private static final String PASSWORD = "demo1234";

	private record Account(String email, String firstName, String lastName, Role role) {
	}

	private static final List<Account> ACCOUNTS = List.of(
			new Account("client@demo.fr", "Camille", "Martin", Role.CLIENT),
			new Account("client2@demo.fr", "Lucas", "Bernard", Role.CLIENT),
			new Account("agent1@demo.fr", "Sofia", "Léger", Role.AGENT),
			new Account("agent2@demo.fr", "Hugo", "Moreau", Role.AGENT));

	private final UserRepository users;
	private final PasswordEncoder passwordEncoder;

	public DemoAccounts(UserRepository users, PasswordEncoder passwordEncoder) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	public void run(ApplicationArguments args) {
		for (Account account : ACCOUNTS) {
			if (!users.existsByEmailIgnoreCase(account.email())) {
				users.save(new User(account.email(), passwordEncoder.encode(PASSWORD),
						account.firstName(), account.lastName(), account.role()));
			}
		}
	}
}
