package io.skillgap.backend.authentication.security;

import io.skillgap.backend.account.domain.AuthenticatedUserPrincipal;
import io.skillgap.backend.account.domain.UserAccount;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class JwtTokenService {

    private final JwtEncoder jwtEncoder;
    private final JwtProperties properties;

    public String createToken(AuthenticatedUserPrincipal principal) {
        return createToken(principal.id(), principal.email(), principal.role().name(), principal.securityVersion());
    }

    public String createToken(UserAccount user) {
        return createToken(user.getId(), user.getEmail(), user.getRole().name(), user.getSecurityVersion());
    }

    private String createToken(Long userId, String email, String role, long securityVersion) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plusSeconds(properties.expirationSeconds());
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(properties.issuer())
                .audience(List.of(properties.audience()))
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .subject(userId.toString())
                .claim("email", email)
                .claim("role", role)
                .claim("securityVersion", securityVersion)
                .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
