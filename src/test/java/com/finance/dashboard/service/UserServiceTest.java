package com.finance.dashboard.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.finance.dashboard.dto.CreateUserRequestDTO;
import com.finance.dashboard.enums.Role;
import com.finance.dashboard.exception.ConflictException;
import com.finance.dashboard.exception.ResourceNotFoundException;
import com.finance.dashboard.model.User;
import com.finance.dashboard.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void createUserEncodesPasswordAndReturnsResponse() {
        CreateUserRequestDTO request = new CreateUserRequestDTO();
        request.setName("Analyst User");
        request.setEmail("analyst@dashboard.com");
        request.setPassword("Analyst@123");
        request.setRole(Role.ANALYST);
        request.setIsActive(true);

        when(userRepository.existsByEmailIgnoreCase("analyst@dashboard.com")).thenReturn(false);
        when(passwordEncoder.encode("Analyst@123")).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(10L);
            return user;
        });

        var response = userService.createUser(request);

        assertEquals(10L, response.getId());
        assertEquals("Analyst User", response.getName());
        assertEquals("analyst@dashboard.com", response.getEmail());
        assertEquals(Role.ANALYST, response.getRole());
        assertEquals(true, response.getIsActive());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals("encoded-password", captor.getValue().getPassword());
    }

    @Test
    void createUserRejectsDuplicateEmail() {
        CreateUserRequestDTO request = new CreateUserRequestDTO();
        request.setName("Admin User");
        request.setEmail("admin@dashboard.com");
        request.setPassword("Admin@123");
        request.setRole(Role.ADMIN);
        request.setIsActive(true);

        when(userRepository.existsByEmailIgnoreCase("admin@dashboard.com")).thenReturn(true);

        assertThrows(ConflictException.class, () -> userService.createUser(request));
    }

    @Test
    void updateStatusChangesUserState() {
        User user = new User(5L, "Viewer User", "password", "viewer@dashboard.com", Role.VIEWER, true);
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = userService.updateStatus(5L, false);

        assertEquals(5L, response.getId());
        assertEquals(false, response.getIsActive());
    }

    @Test
    void updateStatusThrowsWhenUserMissing() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.updateStatus(99L, false));
    }
}
