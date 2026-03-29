package com.frauddetect.security;

import com.frauddetect.model.UserAccount;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public record UserPrincipal(
    UUID id,
    String username,
    String passwordHash,
    String displayName,
    String role,
    boolean active
) implements UserDetails {

    public static UserPrincipal from(UserAccount account) {
        return new UserPrincipal(
            account.id(), account.username(), account.passwordHash(),
            account.displayName(), account.role(), account.active()
        );
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }
}
