package com.frauddetect.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.UUID;

@Table("user_accounts")
public record UserAccount(
    @Id UUID id,
    String username,
    String email,
    @Column("password_hash") String passwordHash,
    @Column("display_name") String displayName,
    String role,
    boolean active,
    @Column("created_at") Instant createdAt,
    @Column("updated_at") Instant updatedAt
) {}
