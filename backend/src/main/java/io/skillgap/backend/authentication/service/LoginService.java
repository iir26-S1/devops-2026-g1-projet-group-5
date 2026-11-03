package io.skillgap.backend.authentication.service;

import io.skillgap.backend.account.domain.UserAccount;
import io.skillgap.backend.account.repository.UserAccountRepository;
import io.skillgap.backend.authentication.security.JwtProperties;
import io.skillgap.backend.authentication.security.JwtTokenService;
import io.skillgap.backend.authentication.web.dto.AuthResponse;
import io.skillgap.backend.authentication.web.dto.LoginRequest;
import io.skillgap.backend.authentication.web.dto.UserResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

@Service
public class LoginService {

    private final AuthenticationManager authenticationManager;
    private final UserAccountRepository userAccountRepository;
    private final JwtTokenService jwtTokenService;
    private final JwtProperties jwtProperties;

    public LoginService(
            AuthenticationManager authenticationManager,
            UserAccountRepository userAccountRepository,
            JwtTokenService jwtTokenService,
            JwtProperties jwtProperties
    ) {
        this.authenticationManager = authenticationManager;
        this.userAccountRepository = userAccountRepository;
        this.jwtTokenService = jwtTokenService;
        this.jwtProperties = jwtProperties;
    }

    public AuthResponse login(LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(request.email(), request.password())
            );
        } catch (AuthenticationException exception) {
            throw new AuthenticationFailedException();
        }

        UserAccount user = userAccountRepository.findByEmail(request.email())
                .orElseThrow(AuthenticationFailedException::new);
        String token = jwtTokenService.createToken(user);
        return new AuthResponse(
                token,
                "Bearer",
                jwtProperties.expirationSeconds(),
                UserResponse.from(user)
        );
    }
}
