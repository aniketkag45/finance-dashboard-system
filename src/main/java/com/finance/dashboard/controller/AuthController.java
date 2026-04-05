package com.finance.dashboard.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.finance.dashboard.dto.LoginRequestDTO;
import com.finance.dashboard.dto.LoginResponseDTO;
import com.finance.dashboard.repository.UserRepository;
import com.finance.dashboard.security.DatabaseUserDetailsService;
import com.finance.dashboard.security.JwtService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final DatabaseUserDetailsService userDetailsService;
    private final JwtService jwtService;

    public AuthController(UserRepository userRepository, PasswordEncoder passwordEncoder,
            DatabaseUserDetailsService userDetailsService, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.userDetailsService = userDetailsService;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO request) {
        var appUser = userRepository.findByEmailIgnoreCase(request.getEmail()).orElse(null);

        if (appUser == null || Boolean.FALSE.equals(appUser.getIsActive())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (!passwordEncoder.matches(request.getPassword(), appUser.getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UserDetails userDetails = userDetailsService.loadUserByUsername(appUser.getEmail());
        String token = jwtService.generateToken(userDetails, appUser.getRole().name());

        LoginResponseDTO response = new LoginResponseDTO(
                token,
                jwtService.getExpirationMs(),
                appUser.getEmail(),
                appUser.getRole().name());

        return ResponseEntity.ok(response);
    }
}
