package org.example.hotelmanagementbackend.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// Spring မလို၊ DB မလို၊ Docker မလို: ပြီးမြန်တဲ့ unit test
// Plain unit test: no Spring, no database, no Docker
class JwtServiceTest {

    // base64 ပြောင်းထားတဲ့ 32 byte secret (a base64-encoded 32-byte secret, test only)
    private static final String SECRET = base64("0123456789abcdef0123456789abcdef");
    private static final String OTHER_SECRET = base64("ABCDEF0123456789ABCDEF0123456789");

    private final JwtService jwtService = new JwtService(SECRET, 3_600_000);

    private static String base64(String text) {
        return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("A generated token contains the username and the roles")
    void generatedTokenContainsUsernameAndRoles() {
        String token = jwtService.generateToken("mary", List.of("ROLE_GUEST"));

        Claims claims = jwtService.parse(token);

        assertEquals("mary", jwtService.extractUsername(claims));
        assertEquals(List.of("ROLE_GUEST"), jwtService.extractRoles(claims));
    }

    @Test
    @DisplayName("A token signed with another key is rejected")
    void tokenSignedWithAnotherKeyIsRejected() {
        JwtService attacker = new JwtService(OTHER_SECRET, 3_600_000);
        String forged = attacker.generateToken("admin", List.of("ROLE_ADMIN"));

        assertThrows(JwtException.class, () -> jwtService.parse(forged));
    }

    @Test
    @DisplayName("An expired token is rejected")
    void expiredTokenIsRejected() {
        JwtService shortLived = new JwtService(SECRET, -1000); // already expired when created
        String token = shortLived.generateToken("mary", List.of("ROLE_GUEST"));

        assertThrows(ExpiredJwtException.class, () -> jwtService.parse(token));
    }

    @Test
    @DisplayName("A token whose payload was changed is rejected")
    void tamperedTokenIsRejected() {
        String token = jwtService.generateToken("mary", List.of("ROLE_GUEST"));

        // payload ထဲက စာလုံးတစ်လုံး ပြောင်း (change one character inside the payload part)
        int index = token.indexOf('.') + 5;
        char original = token.charAt(index);
        char changed = original == 'A' ? 'B' : 'A';
        String tampered = token.substring(0, index) + changed + token.substring(index + 1);

        assertThrows(JwtException.class, () -> jwtService.parse(tampered));
    }

    @Test
    @DisplayName("A secret shorter than 32 bytes is refused at startup")
    void shortSecretIsRefused() {
        String shortSecret = base64("too-short");

        assertThrows(IllegalStateException.class, () -> new JwtService(shortSecret, 3_600_000));
    }
}
