package com.example.authservice.user.service;

import com.example.authservice.user.entity.User;
import com.example.authservice.user.repository.UserRepository;
import java.util.Locale;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public AuthUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        String normalized = identifier.strip().toLowerCase(Locale.ROOT);
        return userRepository.findByEmailOrUsername(normalized, normalized)
                .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
    }
}
