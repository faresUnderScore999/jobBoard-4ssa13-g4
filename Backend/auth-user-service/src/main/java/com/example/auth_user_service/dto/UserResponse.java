package com.example.auth_user_service.dto;

import com.example.auth_user_service.entity.Role;

import java.util.UUID;

public class UserResponse {

    private UUID id;
    private String keycloakUserId;
    private String email;
    private String firstName;
    private String lastName;
    private Role role;
    private UUID parentId;
    private boolean active;

    public UserResponse() {
    }

    public UserResponse(UUID id, String keycloakUserId, String email, String firstName, String lastName, Role role, UUID parentId, boolean active) {
        this.id = id;
        this.keycloakUserId = keycloakUserId;
        this.email = email;
        this.firstName = firstName;
        this.lastName = lastName;
        this.role = role;
        this.parentId = parentId;
        this.active = active;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getKeycloakUserId() { return keycloakUserId; }
    public void setKeycloakUserId(String keycloakUserId) { this.keycloakUserId = keycloakUserId; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public UUID getParentId() { return parentId; }
    public void setParentId(UUID parentId) { this.parentId = parentId; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}