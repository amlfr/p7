package com.yourcaryourway.chat.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.yourcaryourway.chat.entity.Message;

public interface MessageRepository extends JpaRepository<Message, Long> {

	@Query("select coalesce(max(m.number), 0) from Message m where m.conversation.id = :conversationId")
	int findLastNumber(@Param("conversationId") UUID conversationId);

	@Query("select m from Message m where m.conversation.id = :conversationId and m.clientMessageId = :clientMessageId")
	Optional<Message> findByClientMessageId(@Param("conversationId") UUID conversationId,
			@Param("clientMessageId") UUID clientMessageId);

	@Query("select m from Message m where m.conversation.id = :conversationId and m.number > :after order by m.number")
	List<Message> findAfter(@Param("conversationId") UUID conversationId, @Param("after") int after);
}
