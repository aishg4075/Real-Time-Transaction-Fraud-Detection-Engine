package com.frauddetect.controller;

import com.frauddetect.dto.LoginRequest;
import com.frauddetect.dto.LoginResponse;
import com.frauddetect.security.JwtTokenProvider;
import com.frauddetect.service.AuthService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    @Test
    void loginSuccessReturnsToken() {
        LoginResponse response = new LoginResponse("jwt-token", "admin", "ADMIN", "System Admin");
        when(authService.login(any())).thenReturn(response);

        ResponseEntity<LoginResponse> result = authController.login(new LoginRequest("admin", "admin123"));
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().token()).isEqualTo("jwt-token");
        assertThat(result.getBody().role()).isEqualTo("ADMIN");
    }

    @Test
    void loginWithWrongCredentialsThrows() {
        when(authService.login(any())).thenThrow(new UsernameNotFoundException("Invalid"));

        assertThatThrownBy(() -> authController.login(new LoginRequest("admin", "wrong")))
            .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    void loginResponseContainsAllFields() {
        LoginResponse response = new LoginResponse("token123", "analyst1", "ANALYST", "Jane Analyst");
        when(authService.login(any())).thenReturn(response);

        ResponseEntity<LoginResponse> result = authController.login(new LoginRequest("analyst1", "analyst123"));
        assertThat(result.getBody().username()).isEqualTo("analyst1");
        assertThat(result.getBody().displayName()).isEqualTo("Jane Analyst");
    }
}
