package com.yourcaryourway.chat;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Vérifie le découpage en modules (monolithe modulaire) : pas de cycle,
 * pas d'accès aux classes internes d'un autre module. Ne nécessite pas de base de données.
 */
class ModularityTests {

	private final ApplicationModules modules = ApplicationModules.of(ChatPocApplication.class);

	@Test
	void verifieLeDecoupageEnModules() {
		modules.verify();
	}

}
