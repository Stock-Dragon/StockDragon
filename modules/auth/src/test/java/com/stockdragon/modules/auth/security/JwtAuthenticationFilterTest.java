package com.stockdragon.modules.auth.security;

import com.stockdragon.modules.auth.model.persistence.User;
import com.stockdragon.modules.auth.model.type.UserRole;
import com.stockdragon.modules.auth.service.api.JwtService;
import com.stockdragon.modules.auth.service.api.UserPrincipalService;
import io.jsonwebtoken.MalformedJwtException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class JwtAuthenticationFilterTest {

    private static final String TOKEN = "token";
    private static final UUID USER_ID = UUID.randomUUID();

    private final JwtService jwtService = mock(JwtService.class);
    private final UserPrincipalService userPrincipalService = mock(UserPrincipalService.class);
    private final UserPrincipal principal = principal();

    private JwtAuthenticationFilter filter;
    private MockFilterChain chain;

    @BeforeEach
    void setUp() {
        filter = new JwtAuthenticationFilter(jwtService, userPrincipalService);
        chain = new MockFilterChain();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void authenticatesRequestWithValidToken() throws Exception {
        when(jwtService.extractUserId(TOKEN)).thenReturn(USER_ID);
        when(userPrincipalService.loadUserById(USER_ID)).thenReturn(principal);
        when(jwtService.isTokenValid(TOKEN, principal)).thenReturn(true);

        filter.doFilter(requestWithToken(TOKEN), new MockHttpServletResponse(), chain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNotNull();
        assertThat(authentication.getPrincipal()).isEqualTo(principal);
        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void leavesRequestAnonymousWhenTokenIsInvalid() throws Exception {
        when(jwtService.extractUserId(TOKEN)).thenReturn(USER_ID);
        when(userPrincipalService.loadUserById(USER_ID)).thenReturn(principal);
        when(jwtService.isTokenValid(TOKEN, principal)).thenReturn(false);

        filter.doFilter(requestWithToken(TOKEN), new MockHttpServletResponse(), chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void leavesRequestAnonymousWhenTokenCannotBeParsed() throws Exception {
        when(jwtService.extractUserId(TOKEN)).thenThrow(new MalformedJwtException("broken"));

        filter.doFilter(requestWithToken(TOKEN), new MockHttpServletResponse(), chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void leavesRequestAnonymousWhenUserNoLongerExists() throws Exception {
        when(jwtService.extractUserId(TOKEN)).thenReturn(USER_ID);
        when(userPrincipalService.loadUserById(USER_ID)).thenThrow(new UsernameNotFoundException("gone"));

        filter.doFilter(requestWithToken(TOKEN), new MockHttpServletResponse(), chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void skipsRequestWithoutBearerHeader() throws Exception {
        filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(chain.getRequest()).isNotNull();
        verifyNoInteractions(jwtService, userPrincipalService);
    }

    private MockHttpServletRequest requestWithToken(String token) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        return request;
    }

    private UserPrincipal principal() {
        User user = new User("test@stockdragon.com", "irrelevant", UserRole.USER);
        ReflectionTestUtils.setField(user, "id", USER_ID);
        return new UserPrincipal(user);
    }
}
