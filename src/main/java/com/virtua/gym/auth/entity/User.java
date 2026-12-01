package com.virtua.gym.auth.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private Role role;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    protected User() {

    }

    public static User create(String email, String passwordHash, Role role) {
        User user = new User();

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is mandatory.");
        }

        user.email = email.trim().toLowerCase(Locale.ROOT);
        user.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash is mandatory.");
        user.role = Objects.requireNonNull(role, "role is mandatory.");

        return user;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
