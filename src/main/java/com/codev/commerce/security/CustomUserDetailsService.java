package com.codev.commerce.security;

import com.codev.commerce.common.BusinessRuleException;
import com.codev.commerce.common.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        UserAccount account = userAccountRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));

        return User.builder()
                .username(account.getUsername())
                .password(account.getPasswordHash())
                .disabled(!account.isEnabled())
                .authorities(Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + account.getRole().name())))
                .build();
    }

    @Transactional
    public UserAccount registerAccount(String username, String email, String rawPassword, Role role) {
        if (userAccountRepository.existsByUsername(username)) {
            throw new BusinessRuleException("Username already taken: " + username);
        }
        if (userAccountRepository.existsByEmail(email)) {
            throw new BusinessRuleException("Email already registered: " + email);
        }

        UserAccount account = new UserAccount();
        account.setUsername(username);
        account.setEmail(email);
        account.setPasswordHash(passwordEncoder.encode(rawPassword));
        account.setRole(role == null ? Role.CUSTOMER : role);
        account.setEnabled(true);
        return userAccountRepository.save(account);
    }

    @Transactional
    public void changePassword(String username, String currentRawPassword, String newRawPassword) {
        UserAccount account = userAccountRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("UserAccount", username));
        if (!passwordEncoder.matches(currentRawPassword, account.getPasswordHash())) {
            throw new BusinessRuleException("Current password does not match");
        }
        account.setPasswordHash(passwordEncoder.encode(newRawPassword));
        userAccountRepository.save(account);
    }

    @Transactional(readOnly = true)
    public UserAccount findByUsername(String username) {
        return userAccountRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("UserAccount", username));
    }
}
