package tn.esprit.tic.ssa.resourceservice.dto;

import lombok.Data;
import java.util.UUID;

@Data
public class UserProfileDto {

    private UUID id;
    private String keycloakUserId;
    private String email;
    private String firstName;
    private String lastName;
    private String role;
    private UUID parentId;
    private boolean active;
}