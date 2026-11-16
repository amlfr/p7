package com.yourcaryourway.chat.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.yourcaryourway.chat.entity.Conversation;
import com.yourcaryourway.chat.entity.StatutConversation;
import com.yourcaryourway.chat.entity.Utilisateur;

import jakarta.persistence.LockModeType;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> {

	/** Verrou de ligne : sérialise la numérotation des messages et la clôture d'une conversation. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Conversation c where c.id = :id")
	Optional<Conversation> findForUpdate(@Param("id") UUID id);

	@Query("""
			select c from Conversation c join fetch c.client left join fetch c.agent
			where c.id = :id""")
	Optional<Conversation> findWithParticipants(@Param("id") UUID id);

	@Query("""
			select c from Conversation c join fetch c.client left join fetch c.agent
			where c.client.id = :clientId order by c.creeLe desc""")
	List<Conversation> findByClient(@Param("clientId") UUID clientId);

	@Query("""
			select c from Conversation c join fetch c.client left join fetch c.agent
			where c.agent.id = :agentId order by c.creeLe desc""")
	List<Conversation> findByAgent(@Param("agentId") UUID agentId);

	@Query("""
			select c from Conversation c join fetch c.client
			where c.statut = :statut order by c.creeLe""")
	List<Conversation> findByStatutOldestFirst(@Param("statut") StatutConversation statut);

	@Query("""
			select c from Conversation c join fetch c.client left join fetch c.agent
			where c.client.id = :clientId and c.statut <> :statut""")
	Optional<Conversation> findOpenByClient(@Param("clientId") UUID clientId,
			@Param("statut") StatutConversation cloturee);

	/** Prise en charge atomique : une seule mise à jour peut réussir, donc un seul agent gagne. */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("""
			update Conversation c
			set c.agent = :agent, c.statut = :nouveau, c.priseEnChargeLe = :quand, c.version = c.version + 1
			where c.id = :id and c.statut = :attendu""")
	int prendreEnCharge(@Param("id") UUID id, @Param("agent") Utilisateur agent, @Param("quand") Instant quand,
			@Param("attendu") StatutConversation attendu, @Param("nouveau") StatutConversation nouveau);
}
