package io.github.imsantidev.mypockets.core;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import io.github.imsantidev.mypockets.support.TestDatabase;

/**
 * Cases that depend on Tomcat, which MockMvc skips.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestDatabase.class)
class HttpServerTest {

    @LocalServerPort
    private int port;
    @Value("${server.servlet.context-path}")
    private String contextPath;

    @Autowired
    private JwtEncoder jwtEncoder;

    /**
     * Sends a request as a user without data and returns the status line. It uses a socket because the Java
     * clients refuse to send a malformed URL.
     */
    private String statusLine(String path) throws Exception {
        Instant now = Instant.now();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder().subject(UUID.randomUUID().toString()).claim("role", "USER").issuedAt(now)
                        .expiresAt(now.plusSeconds(60)).build())).getTokenValue();
        try (Socket socket = new Socket("127.0.0.1", port)) {
            socket.setSoTimeout(10_000);
            socket.getOutputStream().write(("GET " + contextPath + path + " HTTP/1.1\r\nHost: localhost\r\n"
                    + "Connection: close\r\nAuthorization: Bearer " + token + "\r\n\r\n")
                    .getBytes(StandardCharsets.US_ASCII));
            return new BufferedReader(new InputStreamReader(socket.getInputStream())).readLine();
        }
    }

    @Test
    void validRequestAnswers() throws Exception {
        assertThat(statusLine("/accounts?x=1")).contains(" 200");
    }

    @Test
    void malformedPercentEncodingInTheQueryIsNotAServerError() throws Exception {
        assertThat(statusLine("/accounts?x=%zz")).doesNotContain(" 500");
    }
}
