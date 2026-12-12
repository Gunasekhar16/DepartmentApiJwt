package com.gunasekhar.departmentapi.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.ApplicationArguments;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.gunasekhar.departmentapi.config.AdminProperties;

@ExtendWith(MockitoExtension.class)
class AdminSeederTest {

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

    @Mock
    private UserRepository users;

    @Test
    void createsAnAdminWithABcryptPassword() {
        when(users.existsByUsername("admin")).thenReturn(false);
        when(users.existsByEmail("admin@localhost")).thenReturn(false);
        AdminSeeder seeder = seeder("Admin", "admin-password-123");

        seeder.run(mock(ApplicationArguments.class));

        ArgumentCaptor<UserAccount> saved = ArgumentCaptor.forClass(UserAccount.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getUsername()).isEqualTo("admin");
        assertThat(saved.getValue().getEmail()).isEqualTo("admin@localhost");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.ADMIN);
        assertThat(saved.getValue().getPassword()).isNotEqualTo("admin-password-123");
        assertThat(passwordEncoder.matches("admin-password-123", saved.getValue().getPassword())).isTrue();
    }

    @Test
    void skipsWhenBothValuesAreBlank() {
        seeder("  ", null).run(mock(ApplicationArguments.class));
        verifyNoInteractions(users);
    }

    @Test
    void skipsWhenOnlyOneValueIsSet() {
        seeder("admin", " ").run(mock(ApplicationArguments.class));
        verifyNoInteractions(users);
    }

    @Test
    void skipsWhenTheAdminAlreadyExists() {
        when(users.existsByUsername("admin")).thenReturn(true);

        seeder("admin", "admin-password-123").run(mock(ApplicationArguments.class));

        verify(users, never()).save(any());
    }

    @Test
    void rejectsAShortPassword() {
        assertThatThrownBy(() -> seeder("admin", "short").run(mock(ApplicationArguments.class)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("8");
        verify(users, never()).save(any());
    }

    @Test
    void rejectsAnInvalidUsername() {
        assertThatThrownBy(() -> seeder("bad name", "admin-password-123").run(mock(ApplicationArguments.class)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("APP_ADMIN_USERNAME");
        verifyNoInteractions(users);
    }

    private AdminSeeder seeder(String username, String password) {
        return new AdminSeeder(users, passwordEncoder, new AdminProperties(username, password));
    }
}
