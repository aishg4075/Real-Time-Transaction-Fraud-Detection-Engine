package com.frauddetect.service;

import com.frauddetect.dto.LoginRequest;
import com.frauddetect.dto.LoginResponse;
import com.frauddetect.model.UserAccount;
import com.frauddetect.repository.UserAccountRepository;
import com.frauddetect.security.JwtTokenProvider;
import com.frauddetect.security.UserPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService implements UserDetailsService {

    private final UserAccountRepository userRepo;
    private final JwtTokenProvider tokenProvider;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserAccountRepository userRepo, JwtTokenProvider tokenProvider,
                       PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.tokenProvider = tokenProvider;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        UserAccount account = userRepo.findByUsername(username)
            .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
        return UserPrincipal.from(account);
    }

    public LoginResponse login(LoginRequest request) {
        UserAccount account = userRepo.findByUsername(request.username())
            .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));

        if (!passwordEncoder.matches(request.password(), account.passwordHash())) {
            throw new UsernameNotFoundException("Invalid credentials");
        }

        String token = tokenProvider.generateToken(account.username(), account.role());
        return new LoginResponse(token, account.username(), account.role(), account.displayName());
    }

    public UserAccount register(String username, String email, String password, String displayName, String role) {
        if (userRepo.existsByUsername(username)) {
            throw new IllegalArgumentException("Username already exists");
        }
        if (userRepo.existsByEmail(email)) {
            throw new IllegalArgumentException("Email already exists");
        }

        UserAccount account = new UserAccount(
            null, username, email, passwordEncoder.encode(password),
            displayName, role, true, null, null
        );
        return userRepo.save(account);
    }
}
