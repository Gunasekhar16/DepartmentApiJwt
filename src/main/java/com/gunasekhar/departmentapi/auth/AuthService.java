package com.gunasekhar.departmentapi.auth;

import java.util.Locale;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gunasekhar.departmentapi.auth.dto.AuthResponse;
import com.gunasekhar.departmentapi.auth.dto.LoginRequest;
import com.gunasekhar.departmentapi.auth.dto.RegisterRequest;
import com.gunasekhar.departmentapi.exception.ConflictException;
import com.gunasekhar.departmentapi.security.JwtService;
import com.gunasekhar.departmentapi.security.UserPrincipal;
import com.gunasekhar.departmentapi.user.Role;
import com.gunasekhar.departmentapi.user.UserAccount;
import com.gunasekhar.departmentapi.user.UserRepository;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(
            UserRepository users,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String username = request.username().trim().toLowerCase(Locale.ROOT);
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByUsername(username)) {
            throw new ConflictException("Username is already taken");
        }
        if (users.existsByEmail(email)) {
            throw new ConflictException("Email is already registered");
        }

        UserAccount user = users.save(UserAccount.create(
                username,
                email,
                passwordEncoder.encode(request.password()),
                Role.USER));
        return tokenFor(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String username = request.username().trim().toLowerCase(Locale.ROOT);
        var authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(username, request.password()));
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        return tokenFor(principal.user());
    }

    private AuthResponse tokenFor(UserAccount user) {
        return new AuthResponse(
                jwtService.generateToken(user),
                "Bearer",
                jwtService.expiresInMs(),
                user.getUsername(),
                user.getRole());
    }
}
