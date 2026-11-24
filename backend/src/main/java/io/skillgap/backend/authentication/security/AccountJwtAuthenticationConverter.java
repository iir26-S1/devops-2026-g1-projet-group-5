package io.skillgap.backend.authentication.security;

import io.skillgap.backend.account.domain.UserRole;
import io.skillgap.backend.account.service.AccountSecurityService;
import io.skillgap.backend.account.service.AccountSecurityState;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AccountJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    public static final String SESSION_INVALIDATED = "session_invalidated";
    public static final String SESSION_INVALIDATED_DETAIL =
            "Your access permissions changed. Sign in again to continue.";

    private final AccountSecurityService accountSecurityService;

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Long userId;
        Number securityVersionClaim = jwt.getClaim("securityVersion");
        Long securityVersion = securityVersionClaim != null ? securityVersionClaim.longValue() : null;
        String roleClaim = jwt.getClaimAsString("role");
        try {
            userId = Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException exception) {
            throw invalidated();
        }

        AccountSecurityState state = accountSecurityService.findSecurityState(userId).orElseThrow(this::invalidated);
        if (securityVersion == null
                || securityVersion.longValue() != state.securityVersion()
                || !state.role().name().equals(roleClaim)) {
            throw invalidated();
        }

        return new JwtAuthenticationToken(
                jwt,
                List.of(new SimpleGrantedAuthority("ROLE_" + state.role().name())),
                jwt.getSubject()
        );
    }

    private OAuth2AuthenticationException invalidated() {
        return new OAuth2AuthenticationException(new OAuth2Error(
                SESSION_INVALIDATED,
                SESSION_INVALIDATED_DETAIL,
                null
        ));
    }
}
