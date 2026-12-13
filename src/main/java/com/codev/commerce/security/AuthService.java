package com.codev.commerce.security;

import com.codev.commerce.security.dto.AuthResponse;
import com.codev.commerce.security.dto.LoginRequest;
import com.codev.commerce.security.dto.RegisterRequest;
import com.codev.commerce.security.dto.UserProfileResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final CustomUserDetailsService userDetailsService;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(
            AuthenticationManager authenticationManager,
            CustomUserDetailsService userDetailsService,
            JwtTokenProvider jwtTokenProvider) {
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    public AuthResponse register(RegisterRequest request) {
        UserAccount account = userDetailsService.registerAccount(
                request.getUsername(), request.getEmail(), request.getPassword(), Role.CUSTOMER);
        String token = jwtTokenProvider.generateToken(account.getUsername(), account.getRole());
        return new AuthResponse(token, account.getUsername(), account.getRole().name());
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));
        UserAccount account = userDetailsService.findByUsername(request.getUsername());
        String token = jwtTokenProvider.generateToken(account.getUsername(), account.getRole());
        return new AuthResponse(token, account.getUsername(), account.getRole().name());
    }

    public UserProfileResponse getProfile(String username) {
        UserAccount account = userDetailsService.findByUsername(username);
        return new UserProfileResponse(account.getId(), account.getUsername(), account.getEmail(), account.getRole().name());
    }
}
