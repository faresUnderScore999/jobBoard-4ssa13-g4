package com.example.event_server.client;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class AuthUserClientTest {

    private static final String AUTH_USER_ME_URL =
            "http://auth-user-service/gestion-user/users/me";
    private static final String ADMIN_TOKEN = "Bearer admin-token";

    private MockRestServiceServer mockServer;

    @AfterEach
    void verifyRequests() {
        if (mockServer != null) {
            mockServer.verify();
        }
    }

    @Test
    void forwardsCallerTokenAndAcceptsAdminRoleFromAuthService() {
        AuthUserClient authUserClient = clientReturning("""
                {"role":"ADMIN"}
                """);

        assertTrue(authUserClient.isAdmin(ADMIN_TOKEN));
    }

    @Test
    void rejectsNonAdminRoleFromAuthService() {
        AuthUserClient authUserClient = clientReturning("""
                {"role":"PARENT"}
                """);

        assertFalse(authUserClient.isAdmin(ADMIN_TOKEN));
    }

    @Test
    void rejectsRoleThatDoesNotMatchAdminExactly() {
        AuthUserClient authUserClient = clientReturning("""
                {"role":"admin"}
                """);

        assertFalse(authUserClient.isAdmin(ADMIN_TOKEN));
    }

    private AuthUserClient clientReturning(String responseBody) {
        RestClient.Builder builder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(builder)
                .ignoreExpectOrder(true)
                .build();
        mockServer.expect(requestTo(AUTH_USER_ME_URL))
                .andExpect(method(GET))
                .andExpect(header(AUTHORIZATION, ADMIN_TOKEN))
                .andRespond(withSuccess(responseBody.trim(), org.springframework.http.MediaType.APPLICATION_JSON));
        return new AuthUserClient(builder.build());
    }
}
