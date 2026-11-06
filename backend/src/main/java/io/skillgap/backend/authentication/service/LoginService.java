package io.skillgap.backend.authentication.service;

import io.skillgap.backend.account.domain.AuthenticatedUserPrincipal;
import io.skillgap.backend.account.web.dto.UserResponse;
import io.skillgap.backend.authentication.security.JwtProperties;
import io.skillgap.backend.authentication.security.JwtTokenService;
import io.skillgap.backend.authentication.web.dto.AuthResponse;
import io.skillgap.backend.authentication.web.dto.LoginRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LoginService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenService jwtTokenService;
    private final JwtProperties jwtProperties;

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(request.email(), request.password())
            );
        } catch (AuthenticationException exception) {
            throw new AuthenticationFailedException();
        }

        AuthenticatedUserPrincipal principal = (AuthenticatedUserPrincipal) authentication.getPrincipal();
        String token = jwtTokenService.createToken(principal);
        return new AuthResponse(
                token,
                "Bearer",
                jwtProperties.expirationSeconds(),
                UserResponse.from(principal)
        );
    }
}
