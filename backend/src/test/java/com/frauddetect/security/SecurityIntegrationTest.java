package com.frauddetect.security;

import com.frauddetect.model.UserAccount;
import com.frauddetect.repository.UserAccountRepository;
import com.frauddetect.service.AuthService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SecurityIntegrationTest {

    @Mock
    private UserAccountRepository userRepo;

    @Mock
    private JwtTokenProvider tokenProvider;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    @Test
    void loadUserByUsernameReturnsUserDetails() {
        UserAccount account = new UserAccount(
            UUID.randomUUID(), "admin", "admin@test.com", "$2b$12$hash",
            "Admin", "ADMIN", true, Instant.now(), Instant.now()
        );
        when(userRepo.findByUsername("admin")).thenReturn(Optional.of(account));

        UserDetails details = authService.loadUserByUsername("admin");
        assertThat(details.getUsername()).isEqualTo("admin");
        assertThat(details.getAuthorities()).hasSize(1);
    }

    @Test
    void loadUserByUsernameThrowsForUnknownUser() {
        when(userRepo.findByUsername("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.loadUserByUsername("unknown"))
            .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    void userPrincipalHasCorrectRole() {
        UserAccount account = new UserAccount(
            UUID.randomUUID(), "analyst", "a@test.com", "hash",
            "Analyst", "ANALYST", true, Instant.now(), Instant.now()
        );
        UserPrincipal principal = UserPrincipal.from(account);

        assertThat(principal.getAuthorities().iterator().next().getAuthority()).isEqualTo("ROLE_ANALYST");
        assertThat(principal.isEnabled()).isTrue();
    }

    @Test
    void roleEnumValues() {
        assertThat(Role.values()).hasSize(2);
        assertThat(Role.ADMIN.name()).isEqualTo("ADMIN");
        assertThat(Role.ANALYST.name()).isEqualTo("ANALYST");
    }

    @Test
    void registerChecksForDuplicateUsername() {
        when(userRepo.existsByUsername("existing")).thenReturn(true);

        assertThatThrownBy(() -> authService.register("existing", "e@test.com", "pass", "Name", "ANALYST"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Username already exists");
    }

    @Test
    void registerChecksForDuplicateEmail() {
        when(userRepo.existsByUsername("new")).thenReturn(false);
        when(userRepo.existsByEmail("existing@test.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register("new", "existing@test.com", "pass", "Name", "ANALYST"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Email already exists");
    }
}
