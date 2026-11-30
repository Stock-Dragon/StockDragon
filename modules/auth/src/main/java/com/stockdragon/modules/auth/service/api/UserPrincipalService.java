package com.stockdragon.modules.auth.service.api;

import com.stockdragon.modules.auth.security.UserPrincipal;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.util.UUID;

public interface UserPrincipalService extends UserDetailsService {

    UserPrincipal loadUserById(UUID userId);
}
