package org.example.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class JwtTokenService {
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final byte[] secret;
    private final long expirationSeconds;
    private static final Pattern SUBJECT_PATTERN = Pattern.compile("\"sub\":\"(\\d+)\"");
    private static final Pattern EXPIRATION_PATTERN = Pattern.compile("\"exp\":(\\d+)");

    public JwtTokenService(
            @Value("${security.jwt.secret:change-this-secret-in-production}") String secret,
            @Value("${security.jwt.expiration-seconds:86400}") long expirationSeconds
    ) {
        if (secret.length() < 32) {
            throw new IllegalArgumentException("security.jwt.secret 至少需要 32 个字符");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.expirationSeconds = expirationSeconds;
    }

    public String createToken(Long userId, String account) {
        long now = Instant.now().getEpochSecond();
        String header = encode("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String payload = encode(("{\"sub\":\"" + escapeJson(String.valueOf(userId))
                + "\",\"account\":\"" + escapeJson(account)
                + "\",\"iat\":" + now
                + ",\"exp\":" + (now + expirationSeconds) + "}")
                .getBytes(StandardCharsets.UTF_8));
        String content = header + "." + payload;
        return content + "." + encode(sign(content));
    }

    public Long parseUserId(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return null;
        }
        String token = authorizationHeader.substring("Bearer ".length()).trim();
        String[] parts = token.split("\\.", -1);
        if (parts.length != 3) {
            return null;
        }

        try {
            byte[] expectedSignature = sign(parts[0] + "." + parts[1]);
            byte[] actualSignature = DECODER.decode(parts[2]);
            if (!java.security.MessageDigest.isEqual(expectedSignature, actualSignature)) {
                return null;
            }

            String payload = new String(DECODER.decode(parts[1]), StandardCharsets.UTF_8);
            Matcher expirationMatcher = EXPIRATION_PATTERN.matcher(payload);
            Matcher subjectMatcher = SUBJECT_PATTERN.matcher(payload);
            if (!expirationMatcher.find() || !subjectMatcher.find()
                    || Long.parseLong(expirationMatcher.group(1)) <= Instant.now().getEpochSecond()) {
                return null;
            }
            long userId = Long.parseLong(subjectMatcher.group(1));
            return userId > 0 ? userId : null;
        } catch (Exception exception) {
            return null;
        }
    }

    private String encode(byte[] value) {
        return ENCODER.encodeToString(value);
    }

    private String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private byte[] sign(String value) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret, HMAC_ALGORITHM));
            return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
        } catch (Exception exception) {
            throw new IllegalStateException("JWT 签名失败", exception);
        }
    }
}
