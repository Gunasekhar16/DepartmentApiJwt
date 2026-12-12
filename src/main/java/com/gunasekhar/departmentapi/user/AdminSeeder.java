package com.gunasekhar.departmentapi.user;

import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.gunasekhar.departmentapi.config.AdminProperties;

@Component
public class AdminSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);
    private static final String USERNAME_PATTERN = "[a-z0-9._-]{3,50}";

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AdminProperties admin;

    public AdminSeeder(UserRepository users, PasswordEncoder passwordEncoder, AdminProperties admin) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.admin = admin;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        boolean missingUsername = blank(admin.username());
        boolean missingPassword = blank(admin.password());
        if (missingUsername && missingPassword) {
            log.info("APP_ADMIN_USERNAME and APP_ADMIN_PASSWORD are blank; skipping admin bootstrap");
            return;
        }
        if (missingUsername || missingPassword) {
            log.warn("Set both APP_ADMIN_USERNAME and APP_ADMIN_PASSWORD to bootstrap an admin. Skipping.");
            return;
        }

        String username = admin.username().trim().toLowerCase(Locale.ROOT);
        if (!username.matches(USERNAME_PATTERN)) {
            throw new IllegalStateException(
                    "APP_ADMIN_USERNAME must be 3-50 characters and may contain letters, digits, dots, underscores, and hyphens");
        }
        if (admin.password().length() < 8 || admin.password().length() > 72) {
            throw new IllegalStateException("APP_ADMIN_PASSWORD must be 8-72 characters");
        }
        if (users.existsByUsername(username)) {
            log.info("Admin user '{}' already exists", username);
            return;
        }

        String email = username + "@localhost";
        if (users.existsByEmail(email)) {
            throw new IllegalStateException("Cannot seed admin because " + email + " is already registered");
        }

        users.save(UserAccount.create(username, email, passwordEncoder.encode(admin.password()), Role.ADMIN));
        log.info("Created admin user '{}'", username);
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
