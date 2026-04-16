package com.messenger;

import com.messenger.dto.*;
import com.messenger.entity.User;
import com.messenger.exception.AuthenticationException;
import com.messenger.exception.DuplicateUserException;
import com.messenger.repository.UserRepository;
import com.messenger.service.UserService;
import com.messenger.util.JwtUtil;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private BCryptPasswordEncoder passwordEncoder;
    @Mock private JwtUtil jwtUtil;

    @InjectMocks private UserService userService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = User.builder()
                .id(1L)
                .username("john")
                .email("john@example.com")
                .password("$2a$12$hashedpassword")
                .fullName("John Doe")
                .isActive(true)
                .build();
    }

    // ── Register ──────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Register: success returns AuthResponse with token")
    void register_success() {
        RegisterRequest req = new RegisterRequest("john", "john@example.com", "password123", "John Doe");
        when(userRepository.existsByUsername("john")).thenReturn(false);
        when(userRepository.existsByEmail("john@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("$2a$12$hashedpassword");
        when(userRepository.save(any(User.class))).thenReturn(sampleUser);
        when(jwtUtil.generateToken("john", 1L)).thenReturn("mock.jwt.token");

        AuthResponse response = userService.registerUser(req);

        assertThat(response.getUsername()).isEqualTo("john");
        assertThat(response.getToken()).isEqualTo("mock.jwt.token");
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("Register: duplicate username throws DuplicateUserException")
    void register_duplicateUsername_throws() {
        RegisterRequest req = new RegisterRequest("john", "john@example.com", "password123", "John");
        when(userRepository.existsByUsername("john")).thenReturn(true);

        assertThatThrownBy(() -> userService.registerUser(req))
                .isInstanceOf(DuplicateUserException.class)
                .hasMessageContaining("already taken");
    }

    @Test
    @DisplayName("Register: duplicate email throws DuplicateUserException")
    void register_duplicateEmail_throws() {
        RegisterRequest req = new RegisterRequest("john2", "john@example.com", "password123", "John");
        when(userRepository.existsByUsername("john2")).thenReturn(false);
        when(userRepository.existsByEmail("john@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.registerUser(req))
                .isInstanceOf(DuplicateUserException.class)
                .hasMessageContaining("already registered");
    }

    // ── Login ─────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Login: success returns AuthResponse with JWT")
    void login_success() {
        LoginRequest req = new LoginRequest("john", "password123");
        when(userRepository.findByUsernameOrEmail("john")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("password123", sampleUser.getPassword())).thenReturn(true);
        when(jwtUtil.generateToken("john", 1L)).thenReturn("mock.jwt.token");

        AuthResponse response = userService.loginUser(req);

        assertThat(response.getToken()).isEqualTo("mock.jwt.token");
        assertThat(response.getUsername()).isEqualTo("john");
    }

    @Test
    @DisplayName("Login: wrong password throws AuthenticationException")
    void login_wrongPassword_throws() {
        LoginRequest req = new LoginRequest("john", "wrongpass");
        when(userRepository.findByUsernameOrEmail("john")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("wrongpass", sampleUser.getPassword())).thenReturn(false);

        assertThatThrownBy(() -> userService.loginUser(req))
                .isInstanceOf(AuthenticationException.class);
    }

    @Test
    @DisplayName("Login: unknown user throws AuthenticationException")
    void login_unknownUser_throws() {
        LoginRequest req = new LoginRequest("nobody", "password");
        when(userRepository.findByUsernameOrEmail("nobody")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.loginUser(req))
                .isInstanceOf(AuthenticationException.class);
    }

    @Test
    @DisplayName("Login: inactive account throws AuthenticationException")
    void login_inactiveAccount_throws() {
        sampleUser.setIsActive(false);
        LoginRequest req = new LoginRequest("john", "password123");
        when(userRepository.findByUsernameOrEmail("john")).thenReturn(Optional.of(sampleUser));

        assertThatThrownBy(() -> userService.loginUser(req))
                .isInstanceOf(AuthenticationException.class)
                .hasMessageContaining("deactivated");
    }
}
