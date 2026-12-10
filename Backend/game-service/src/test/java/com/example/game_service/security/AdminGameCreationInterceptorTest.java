package com.example.game_service.security;

import com.example.game_service.client.AuthUserClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.client.ResourceAccessException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminGameCreationInterceptorTest {

    private static final String ADMIN_TOKEN = "Bearer valid-admin-token";

    @Mock
    private AuthUserClient authUserClient;

    private AdminGameCreationInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new AdminGameCreationInterceptor(authUserClient);
    }

    @Test
    void allowsGameCreationWhenAuthServiceConfirmsAdmin() throws Exception {
        MockHttpServletRequest request = request("POST", "/games/games", ADMIN_TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(authUserClient.isAdmin(ADMIN_TOKEN)).thenReturn(true);

        assertTrue(interceptor.preHandle(request, response, new Object()));
        verify(authUserClient).isAdmin(ADMIN_TOKEN);
    }

    @Test
    void deniesGameCreationForNonAdmin() throws Exception {
        String parentToken = "Bearer valid-parent-token";
        MockHttpServletRequest request = request("POST", "/games/games", parentToken);
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(authUserClient.isAdmin(parentToken)).thenReturn(false);

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(403, response.getStatus());
    }

    @Test
    void deniesGameCreationWithoutBearerToken() throws Exception {
        MockHttpServletRequest request = request("POST", "/games/games", null);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(403, response.getStatus());
        verify(authUserClient, never()).isAdmin(anyString());
    }

    @Test
    void deniesGameCreationWhenAuthServiceIsUnavailable() throws Exception {
        MockHttpServletRequest request = request("POST", "/games/games", ADMIN_TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(authUserClient.isAdmin(ADMIN_TOKEN))
                .thenThrow(new ResourceAccessException("auth-user-service unavailable"));

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(403, response.getStatus());
    }

    @Test
    void leavesActivationAndOtherMethodsUnchanged() throws Exception {
        MockHttpServletRequest activationRequest = request("POST", "/games/games/activate", null);
        MockHttpServletResponse activationResponse = new MockHttpServletResponse();
        MockHttpServletRequest updateRequest = request("PUT", "/games/games", null);
        MockHttpServletResponse updateResponse = new MockHttpServletResponse();

        assertTrue(interceptor.preHandle(activationRequest, activationResponse, new Object()));
        assertTrue(interceptor.preHandle(updateRequest, updateResponse, new Object()));
        verify(authUserClient, never()).isAdmin(anyString());
    }

    private MockHttpServletRequest request(String method, String path, String token) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setServletPath(path);
        if (token != null) {
            request.addHeader("Authorization", token);
        }
        return request;
    }
}
