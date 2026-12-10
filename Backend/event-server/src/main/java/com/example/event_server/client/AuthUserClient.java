package com.example.event_server.client;

import com.example.event_server.dto.AuthUserProfile;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class AuthUserClient {

    private static final String AUTH_USER_ME_URL =
            "http://auth-user-service/gestion-user/users/me";

    private final RestClient restClient;

    @Autowired
    public AuthUserClient(@LoadBalanced RestClient.Builder restClientBuilder) {
        this(restClientBuilder.build());
    }

    AuthUserClient(RestClient restClient) {
        this.restClient = restClient;
    }

    public boolean isAdmin(String authorizationHeader) {
        AuthUserProfile user = restClient.get()
                .uri(AUTH_USER_ME_URL)
                .header("Authorization", authorizationHeader)
                .retrieve()
                .body(AuthUserProfile.class);

        return user != null && "ADMIN".equals(user.role());
    }
}
