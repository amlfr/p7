package com.yourcaryourway.chat.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import com.yourcaryourway.chat.security.StompAuthInterceptor;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

	private static final long BATTEMENT_MS = 10_000;

	private final StompAuthInterceptor authentification;
	private final TaskScheduler planificateur;
	private final String[] originesAutorisees;

	public WebSocketConfig(StompAuthInterceptor authentification,
			@Lazy @Qualifier("messageBrokerTaskScheduler") TaskScheduler planificateur,
			@Value("${app.tchat.allowed-origins}") String[] originesAutorisees) {
		this.authentification = authentification;
		this.planificateur = planificateur;
		this.originesAutorisees = originesAutorisees;
	}

	@Override
	public void registerStompEndpoints(StompEndpointRegistry registry) {
		registry.addEndpoint("/ws").setAllowedOriginPatterns(originesAutorisees);
	}

	@Override
	public void configureMessageBroker(MessageBrokerRegistry registry) {
		registry.enableSimpleBroker("/topic", "/queue")
				.setHeartbeatValue(new long[] { BATTEMENT_MS, BATTEMENT_MS })
				.setTaskScheduler(planificateur);
		registry.setApplicationDestinationPrefixes("/app");
		registry.setUserDestinationPrefix("/user");
		registry.setPreservePublishOrder(true);
	}

	@Override
	public void configureClientInboundChannel(ChannelRegistration registration) {
		registration.interceptors(authentification);
	}
}
