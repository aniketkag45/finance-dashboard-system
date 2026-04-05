package com.finance.dashboard.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.finance.dashboard.dto.LoginRequestDTO;
import com.finance.dashboard.dto.LoginResponseDTO;
import com.finance.dashboard.enums.Role;
import com.finance.dashboard.repository.UserRepository;
import com.finance.dashboard.security.DatabaseUserDetailsService;
import com.finance.dashboard.security.JwtService;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private DatabaseUserDetailsService userDetailsService;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthController authController;

    @Test
    void loginReturnsTokenForValidCredentials() {
        com.finance.dashboard.model.User appUser = new com.finance.dashboard.model.User(
                1L,
                "Admin User",
                "hashed-password",
                "admin@dashboard.com",
                Role.ADMIN,
                true);
        UserDetails userDetails = User.withUsername("admin@dashboard.com")
                .password("hashed-password")
                .authorities("ROLE_ADMIN")
                .build();

        when(userRepository.findByEmailIgnoreCase("admin@dashboard.com")).thenReturn(Optional.of(appUser));
        when(passwordEncoder.matches("Admin@123", "hashed-password")).thenReturn(true);
        when(userDetailsService.loadUserByUsername("admin@dashboard.com")).thenReturn(userDetails);
        when(jwtService.generateToken(eq(userDetails), eq("ADMIN"))).thenReturn("token-value");
        when(jwtService.getExpirationMs()).thenReturn(86400000L);

        LoginRequestDTO request = new LoginRequestDTO();
        request.setEmail("admin@dashboard.com");
        request.setPassword("Admin@123");

        ResponseEntity<LoginResponseDTO> response = authController.login(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("token-value", response.getBody().getToken());
        assertEquals("Bearer", response.getBody().getTokenType());
        assertEquals(86400000L, response.getBody().getExpiresIn());
        assertEquals("admin@dashboard.com", response.getBody().getEmail());
        assertEquals("ADMIN", response.getBody().getRole());
    }

    @Test
    void loginRejectsWrongPassword() {
        com.finance.dashboard.model.User appUser = new com.finance.dashboard.model.User(
                1L,
                "Admin User",
                "hashed-password",
                "admin@dashboard.com",
                Role.ADMIN,
                true);

        when(userRepository.findByEmailIgnoreCase("admin@dashboard.com")).thenReturn(Optional.of(appUser));
        when(passwordEncoder.matches("bad-password", "hashed-password")).thenReturn(false);

        LoginRequestDTO request = new LoginRequestDTO();
        request.setEmail("admin@dashboard.com");
        request.setPassword("bad-password");

        ResponseEntity<LoginResponseDTO> response = authController.login(request);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertNull(response.getBody());
    }

    @Test
    void loginRejectsInactiveUser() {
        com.finance.dashboard.model.User appUser = new com.finance.dashboard.model.User(
                1L,
                "Viewer User",
                "hashed-password",
                "viewer@dashboard.com",
                Role.VIEWER,
                false);

        when(userRepository.findByEmailIgnoreCase("viewer@dashboard.com")).thenReturn(Optional.of(appUser));

        LoginRequestDTO request = new LoginRequestDTO();
        request.setEmail("viewer@dashboard.com");
        request.setPassword("Viewer@123");

        ResponseEntity<LoginResponseDTO> response = authController.login(request);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertNull(response.getBody());
    }
}
