package tn.esprit.tic.ssa.resourceservice.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.tic.ssa.resourceservice.dto.UserProfileDto;

import java.util.List;
import java.util.Locale;

@Service
public class KeycloakUserService {

    public UserProfileDto getCurrentUser() {

        var authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (!(authentication instanceof JwtAuthenticationToken token)
                || !token.isAuthenticated()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED);
        }

        var jwt = token.getToken();

        String role = List.of(
                        "admin", "specialist", "educator",
                        "parent", "child")
                .stream()
                .filter(r -> token.getAuthorities()
                        .stream()
                        .anyMatch(a -> a.getAuthority()
                                .equals("ROLE_" + r)))
                .findFirst()
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.FORBIDDEN));

        UserProfileDto user = new UserProfileDto();

        user.setKeycloakUserId(jwt.getSubject());
        user.setEmail(jwt.getClaimAsString("email"));
        user.setFirstName(jwt.getClaimAsString("given_name"));
        user.setLastName(jwt.getClaimAsString("family_name"));
        user.setRole(role.toUpperCase(Locale.ROOT));
        user.setActive(true);

        return user;
    }
}