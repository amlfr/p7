package com.yourcaryourway.chat.service;

import com.yourcaryourway.chat.dto.ConversationView;
import com.yourcaryourway.chat.dto.MessageView;

public interface MessageBroadcaster {

	void broadcast(MessageView message);

	void broadcast(ConversationView conversation);
}
