package com.example.event_server.security;

import com.example.event_server.client.AuthUserClient;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AdminRegistrationReadInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(AdminRegistrationReadInterceptor.class);

    private final AuthUserClient authUserClient;

    public AdminRegistrationReadInterceptor(AuthUserClient authUserClient) {
        this.authUserClient = authUserClient;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if (!HttpMethod.GET.matches(request.getMethod())) {
            return true;
        }

        String authorizationHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")
                || authorizationHeader.substring(7).isBlank()) {
            return deny(response);
        }

        try {
            if (authUserClient.isAdmin(authorizationHeader)) {
                return true;
            }
        } catch (RestClientException exception) {
            log.warn("Unable to verify ADMIN role with auth-user-service: {}", exception.getMessage());
        }

        return deny(response);
    }

    private boolean deny(HttpServletResponse response) throws Exception {
        response.sendError(HttpServletResponse.SC_FORBIDDEN, "ADMIN role required");
        return false;
    }
}
