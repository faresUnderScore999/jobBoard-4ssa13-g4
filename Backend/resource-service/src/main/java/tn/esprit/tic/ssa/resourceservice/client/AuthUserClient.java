package tn.esprit.tic.ssa.resourceservice.client;

import tn.esprit.tic.ssa.resourceservice.dto.UserProfileDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "auth-user-service")
public interface AuthUserClient {

    @GetMapping("/gestion-user/users/me")
    UserProfileDto getCurrentUser(
            @RequestHeader("Authorization") String authorization
    );
}