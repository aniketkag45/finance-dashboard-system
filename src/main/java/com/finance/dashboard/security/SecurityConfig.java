package com.finance.dashboard.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

        @Autowired
        private RateLimitFilter rateLimitFilter;

        @Autowired
        private JwtAuthenticationFilter jwtAuthenticationFilter;

        @Bean
        public PasswordEncoder passwordEncoder() {
                return new BCryptPasswordEncoder();
        }

        @Bean
        public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
                http
                                .csrf(csrf -> csrf.disable())
                                .headers(headers -> headers.frameOptions(frameOptions -> frameOptions.disable()))
                                .sessionManagement(session -> session
                                                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                                .authorizeHttpRequests(auth -> auth
                                                .requestMatchers("/auth/**").permitAll()
                                                .requestMatchers("/swagger-ui/**", "/swagger-ui.html",
                                                                "/v3/api-docs/**")
                                                .permitAll()
                                                .requestMatchers("/h2-console/**").permitAll()
                                                .requestMatchers("/users/**").hasRole("ADMIN")
                                                .requestMatchers(HttpMethod.GET, "/records/**")
                                                .hasAnyRole("ADMIN", "ANALYST")
                                                .requestMatchers(HttpMethod.POST, "/records/**").hasRole("ADMIN")
                                                .requestMatchers(HttpMethod.PUT, "/records/**").hasRole("ADMIN")
                                                .requestMatchers(HttpMethod.PATCH, "/records/**").hasRole("ADMIN")
                                                .requestMatchers(HttpMethod.DELETE, "/records/**").hasRole("ADMIN")
                                                .requestMatchers("/dashboard/**")
                                                .hasAnyRole("ADMIN", "ANALYST", "VIEWER")
                                                .anyRequest().authenticated())
                                .httpBasic(httpBasic -> httpBasic.disable());
                http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
                http.addFilterBefore(rateLimitFilter, UsernamePasswordAuthenticationFilter.class);

                return http.build();
        }
}