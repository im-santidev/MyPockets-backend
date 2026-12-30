package io.github.imsantidev.mypockets.auth.service.impl;

import java.time.Instant;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import io.github.imsantidev.mypockets.auth.service.ITokenService;
import io.github.imsantidev.mypockets.core.config.JwtConfig;
import io.github.imsantidev.mypockets.core.properties.JwtProperties;
import io.github.imsantidev.mypockets.user.entity.UserEntity;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TokenService implements ITokenService {

    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;

    /**
     * Issues a signed access token. It only carries the user's id, role and whether the password must
     * be changed, because anyone holding the token can read its content.
     */
    @Override
    public Jwt issueAccessToken(UserEntity user) {
        Instant now = Instant.now();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(user.getOid().toString())
                .claim(JwtConfig.ROLE_CLAIM, user.getRole().name())
                .claim(JwtConfig.MUST_CHANGE_PASSWORD_CLAIM, user.isMustChangePassword())
                .issuedAt(now)
                .expiresAt(now.plus(jwtProperties.accessTokenTtl()))
                .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims));
    }
}
