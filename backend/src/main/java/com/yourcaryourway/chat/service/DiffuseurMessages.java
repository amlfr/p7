package com.yourcaryourway.chat.service;

import com.yourcaryourway.chat.dto.ConversationVue;
import com.yourcaryourway.chat.dto.MessageVue;

public interface DiffuseurMessages {

	void diffuser(MessageVue message);

	void diffuser(ConversationVue conversation);
}
