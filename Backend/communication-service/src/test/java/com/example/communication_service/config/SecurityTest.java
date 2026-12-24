package com.example.communication_service.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.example.communication_service.client.EventClient;
import com.example.communication_service.messaging.CommunicationEventPublisher;
import com.example.communication_service.messaging.CommunicationEvents.RequestSentEvent;
import com.example.communication_service.messaging.MessagingConfig;
import feign.RequestTemplate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;

class SecurityTest {

    @AfterEach
    void deconnecter() {
        SecurityContextHolder.clearContext();
    }

    private static Jwt jeton(Map<String, Object> resourceAccess) {
        return Jwt.withTokenValue("abc").header("alg", "RS256").subject("user-1")
                .claim("resource_access", resourceAccess).build();
    }

    @Test
    void lesRolesDuClientGatewayDeviennentDesRolesSpring() {
        Jwt jwt = jeton(Map.of("gateway", Map.of("roles", List.of("specialist", "parent"))));
        assertThat(SecurityConfig.authorities(jwt)).extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_specialist", "ROLE_parent");
    }

    @Test
    void lesRolesDUnAutreClientSontIgnores() {
        Jwt jwt = jeton(Map.of("account", Map.of("roles", List.of("admin"))));
        assertThat(SecurityConfig.authorities(jwt)).isEmpty();
    }

    @Test
    void leJetonEstTransmisAuxAppelsFeign() {
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jeton(Map.of())));
        RequestTemplate appel = new RequestTemplate();
        new TokenRelay().bearerTokenInterceptor().apply(appel);
        assertThat(appel.headers().get("Authorization")).containsExactly("Bearer abc");
    }

    @Test
    void leJetonEstTransmisDansLesMessagesRabbitMQ() {
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jeton(Map.of())));
        RabbitTemplate rabbit = mock(RabbitTemplate.class);
        RequestSentEvent event = new RequestSentEvent("r1", "1", "b1", List.of("p1"));

        new CommunicationEventPublisher(rabbit).requestSent(event);

        ArgumentCaptor<MessagePostProcessor> enTete = ArgumentCaptor.forClass(MessagePostProcessor.class);
        verify(rabbit).convertAndSend(eq(MessagingConfig.EXCHANGE), eq(MessagingConfig.RK_REQUEST_SENT),
                eq((Object) event), enTete.capture());
        Message message = enTete.getValue().postProcessMessage(new Message(new byte[0], new MessageProperties()));
        assertThat(message.getMessageProperties().getHeaders()).containsEntry("Authorization", "Bearer abc");
    }

    @Test
    void sansUtilisateurAucunJetonNEstEnvoye() {
        RequestTemplate appel = new RequestTemplate();
        new TokenRelay().bearerTokenInterceptor().apply(appel);
        assertThat(appel.headers()).doesNotContainKey("Authorization");
    }

    @Test
    void leCheminDEventServerEstCeluiDeSonControleur() throws NoSuchMethodException {
        GetMapping mapping = EventClient.class.getMethod("getEvent", Long.class).getAnnotation(GetMapping.class);
        assertThat(mapping.value()).containsExactly("/events/events/{id}");
    }
}
