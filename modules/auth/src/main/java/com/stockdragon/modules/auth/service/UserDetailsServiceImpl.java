package com.stockdragon.modules.auth.service;

import com.stockdragon.modules.auth.repository.UserRepository;
import com.stockdragon.modules.auth.security.UserPrincipal;
import com.stockdragon.modules.auth.service.api.UserPrincipalService;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserPrincipalService {

    private static final String ERROR_USERNAME_NOT_FOUND = "User not found";

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(@NonNull String email) {
        return userRepository.findByEmail(email)
                .map(UserPrincipal::new)
                .orElseThrow(() -> new UsernameNotFoundException(ERROR_USERNAME_NOT_FOUND));
    }

    @Override
    public UserPrincipal loadUserById(UUID userId) {
        return userRepository.findById(userId)
                .map(UserPrincipal::new)
                .orElseThrow(() -> new UsernameNotFoundException(ERROR_USERNAME_NOT_FOUND));
    }
}
