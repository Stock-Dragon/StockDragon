package com.stockdragon.modules.auth.service.api;

import com.stockdragon.modules.auth.security.UserPrincipal;

import java.util.UUID;

public interface JwtService {

    String generateToken(UserPrincipal principal);

    UUID extractUserId(String token);

    boolean isTokenValid(String token, UserPrincipal principal);
}
