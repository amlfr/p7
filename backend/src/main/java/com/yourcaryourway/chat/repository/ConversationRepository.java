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
import com.yourcaryourway.chat.entity.ConversationStatus;
import com.yourcaryourway.chat.entity.User;

import jakarta.persistence.LockModeType;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> {

	/** Row lock: serializes message numbering and closing for one conversation. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Conversation c where c.id = :id")
	Optional<Conversation> findForUpdate(@Param("id") UUID id);

	@Query("""
			select c from Conversation c join fetch c.client left join fetch c.agent
			where c.id = :id""")
	Optional<Conversation> findWithParticipants(@Param("id") UUID id);

	@Query("""
			select c from Conversation c join fetch c.client left join fetch c.agent
			where c.client.id = :clientId order by c.createdAt desc""")
	List<Conversation> findByClient(@Param("clientId") UUID clientId);

	@Query("""
			select c from Conversation c join fetch c.client left join fetch c.agent
			where c.agent.id = :agentId order by c.createdAt desc""")
	List<Conversation> findByAgent(@Param("agentId") UUID agentId);

	@Query("""
			select c from Conversation c join fetch c.client
			where c.status = :status order by c.createdAt""")
	List<Conversation> findByStatusOldestFirst(@Param("status") ConversationStatus status);

	@Query("""
			select c from Conversation c join fetch c.client left join fetch c.agent
			where c.client.id = :clientId and c.status <> :closed""")
	Optional<Conversation> findOpenByClient(@Param("clientId") UUID clientId,
			@Param("closed") ConversationStatus closed);

	/** Atomic takeover: only one update can succeed, so only one agent wins. */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("""
			update Conversation c
			set c.agent = :agent, c.status = :next, c.takenOverAt = :at, c.version = c.version + 1
			where c.id = :id and c.status = :expected""")
	int takeOver(@Param("id") UUID id, @Param("agent") User agent, @Param("at") Instant at,
			@Param("expected") ConversationStatus expected, @Param("next") ConversationStatus next);
}
