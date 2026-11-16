package com.yourcaryourway.chat.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.yourcaryourway.chat.entity.Message;

public interface MessageRepository extends JpaRepository<Message, Long> {

	@Query("select coalesce(max(m.numero), 0) from Message m where m.conversation.id = :conversationId")
	int findLastNumero(@Param("conversationId") UUID conversationId);

	@Query("select m from Message m where m.conversation.id = :conversationId and m.clientMessageId = :clientMessageId")
	Optional<Message> findByClientMessageId(@Param("conversationId") UUID conversationId,
			@Param("clientMessageId") UUID clientMessageId);

	@Query("select m from Message m where m.conversation.id = :conversationId and m.numero > :apres order by m.numero")
	List<Message> findAfter(@Param("conversationId") UUID conversationId, @Param("apres") int apres);
}
