package com.example.event_server.security;

import com.example.event_server.client.AuthUserClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminRegistrationReadInterceptorTest {

    private static final String ADMIN_TOKEN = "Bearer valid-admin-token";

    @Mock
    private AuthUserClient authUserClient;

    private AdminRegistrationReadInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new AdminRegistrationReadInterceptor(authUserClient);
    }

    @Test
    void allowsGetWhenAuthUserServiceConfirmsAdmin() throws Exception {
        MockHttpServletRequest request = request("GET", ADMIN_TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(authUserClient.isAdmin(ADMIN_TOKEN)).thenReturn(true);

        assertTrue(interceptor.preHandle(request, response, new Object()));
        verify(authUserClient).isAdmin(ADMIN_TOKEN);
    }

    @Test
    void deniesGetWhenCallerIsNotAdmin() throws Exception {
        MockHttpServletRequest request = request("GET", "Bearer valid-user-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(authUserClient.isAdmin("Bearer valid-user-token")).thenReturn(false);

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEqualsForbidden(response);
    }

    @Test
    void deniesGetWithoutBearerTokenWithoutCallingAuthService() throws Exception {
        MockHttpServletRequest request = request("GET", null);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEqualsForbidden(response);
        verify(authUserClient, never()).isAdmin(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void deniesGetWhenAuthUserServiceIsUnavailable() throws Exception {
        MockHttpServletRequest request = request("GET", ADMIN_TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(authUserClient.isAdmin(ADMIN_TOKEN))
                .thenThrow(new ResourceAccessException("auth-user-service unavailable"));

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEqualsForbidden(response);
    }

    @Test
    void doesNotRestrictRegistrationWrites() throws Exception {
        MockHttpServletRequest request = request("POST", null);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertTrue(interceptor.preHandle(request, response, new Object()));
        verify(authUserClient, never()).isAdmin(org.mockito.ArgumentMatchers.anyString());
    }

    private MockHttpServletRequest request(String method, String token) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, "/events/registrations");
        if (token != null) {
            request.addHeader("Authorization", token);
        }
        return request;
    }

    private void assertEqualsForbidden(MockHttpServletResponse response) {
        org.junit.jupiter.api.Assertions.assertEquals(403, response.getStatus());
    }
}
