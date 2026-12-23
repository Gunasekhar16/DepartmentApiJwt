package com.gunasekhar.departmentapi.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.gunasekhar.departmentapi.auth.dto.LoginRequest;
import com.gunasekhar.departmentapi.auth.dto.RegisterRequest;
import com.gunasekhar.departmentapi.exception.ConflictException;
import com.gunasekhar.departmentapi.security.JwtService;
import com.gunasekhar.departmentapi.security.UserPrincipal;
import com.gunasekhar.departmentapi.user.Role;
import com.gunasekhar.departmentapi.user.UserAccount;
import com.gunasekhar.departmentapi.user.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository users;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerStoresAUserWithAnEncodedPassword() {
        when(users.existsByUsername("ada")).thenReturn(false);
        when(users.existsByEmail("ada@example.com")).thenReturn(false);
        when(passwordEncoder.encode("correct-horse")).thenReturn("encoded");
        when(users.save(any(UserAccount.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtService.generateToken(any(UserAccount.class))).thenReturn("token");
        when(jwtService.expiresInMs()).thenReturn(3_600_000L);

        var response = authService.register(new RegisterRequest("Ada", "Ada@Example.com", "correct-horse"));

        ArgumentCaptor<UserAccount> saved = ArgumentCaptor.forClass(UserAccount.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getUsername()).isEqualTo("ada");
        assertThat(saved.getValue().getEmail()).isEqualTo("ada@example.com");
        assertThat(saved.getValue().getPassword()).isEqualTo("encoded");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.USER);
        assertThat(response.token()).isEqualTo("token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.username()).isEqualTo("ada");
        assertThat(response.role()).isEqualTo(Role.USER);
    }

    @Test
    void registerRejectsADuplicateUsernameBeforeEncoding() {
        when(users.existsByUsername("ada")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("ada", "ada@example.com", "correct-horse")))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Username is already taken");
        verify(passwordEncoder, never()).encode(any());
        verify(users, never()).save(any());
    }

    @Test
    void registerRejectsADuplicateEmail() {
        when(users.existsByUsername("ada")).thenReturn(false);
        when(users.existsByEmail("ada@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("ada", "ADA@example.com", "correct-horse")))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Email is already registered");
        verify(users, never()).save(any());
    }

    @Test
    void loginReturnsATokenForTheAuthenticatedUser() {
        UserAccount user = UserAccount.create("ada", "ada@example.com", "encoded", Role.USER);
        when(authenticationManager.authenticate(any())).thenReturn(
                new UsernamePasswordAuthenticationToken(new UserPrincipal(user), null, new UserPrincipal(user).getAuthorities()));
        when(jwtService.generateToken(user)).thenReturn("token");
        when(jwtService.expiresInMs()).thenReturn(3_600_000L);

        var response = authService.login(new LoginRequest(" Ada ", "correct-horse"));

        ArgumentCaptor<UsernamePasswordAuthenticationToken> attempt =
                ArgumentCaptor.forClass(UsernamePasswordAuthenticationToken.class);
        verify(authenticationManager).authenticate(attempt.capture());
        assertThat(attempt.getValue().getName()).isEqualTo("ada");
        assertThat(attempt.getValue().getCredentials()).isEqualTo("correct-horse");
        assertThat(response.token()).isEqualTo("token");
        assertThat(response.role()).isEqualTo(Role.USER);
    }

    @Test
    void loginPropagatesBadCredentials() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

        assertThatThrownBy(() -> authService.login(new LoginRequest("ada", "wrong-password")))
                .isInstanceOf(BadCredentialsException.class);
        verify(jwtService, never()).generateToken(any());
    }
}
