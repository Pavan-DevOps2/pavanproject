package com.hospital.management.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.management.entity.AppPermission;
import com.hospital.management.entity.AppUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class JwtService {
    private static final String HMAC_ALG = "HmacSHA256";
    private static final Base64.Encoder B64_ENC = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64_DEC = Base64.getUrlDecoder();

    private final byte[] secretBytes;
    private final long expirationMs;
    private final ObjectMapper objectMapper;

    public JwtService(
        @Value("${app.jwt.secret}") String secret,
        @Value("${app.jwt.expiration-ms:43200000}") long expirationMs,
        ObjectMapper objectMapper
    ) {
        byte[] key = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (key.length < 32) {
            throw new IllegalArgumentException("app.jwt.secret must contain at least 32 UTF-8 bytes");
        }
        this.secretBytes = key;
        this.expirationMs = expirationMs;
        this.objectMapper = objectMapper;
    }

    public String generateToken(AppUser user) {
        try {
            long nowEpoch = Instant.now().getEpochSecond();
            long expEpoch = nowEpoch + (expirationMs / 1000L);

            Map<String, Object> header = Map.of("alg", "HS256", "typ", "JWT");
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sub", user.getUsername());
            payload.put("userId", user.getId());
            payload.put("fullName", user.getFullName());
            payload.put("role", user.getRole().getCode());
            payload.put("roleName", user.getRole().getName());
            payload.put(
                "permissions",
                user.getRole().getPermissions().stream()
                    .filter(AppPermission::isActive)
                    .map(AppPermission::getCode)
                    .sorted()
                    .toList()
            );
            payload.put("iat", nowEpoch);
            payload.put("exp", expEpoch);

            String headEnc = B64_ENC.encodeToString(objectMapper.writeValueAsBytes(header));
            String bodyEnc = B64_ENC.encodeToString(objectMapper.writeValueAsBytes(payload));
            String signingInput = headEnc + "." + bodyEnc;
            String sigEnc = sign(signingInput);
            return signingInput + "." + sigEnc;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to sign JWT token", ex);
        }
    }

    public AuthenticatedUserPrincipal parseAndValidate(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return null;
        }
        try {
            String signingInput = parts[0] + "." + parts[1];
            String expectedSig = sign(signingInput);
            if (!MessageDigest.isEqual(
                expectedSig.getBytes(StandardCharsets.UTF_8),
                parts[2].getBytes(StandardCharsets.UTF_8)
            )) {
                return null;
            }
            byte[] payloadJson = B64_DEC.decode(parts[1]);
            Map<String, Object> claims = objectMapper.readValue(payloadJson, new TypeReference<>() {});
            Number expNum = (Number) claims.get("exp");
            if (expNum == null || Instant.now().getEpochSecond() >= expNum.longValue()) {
                return null;
            }
            Number userIdNum = (Number) claims.get("userId");
            String username = (String) claims.get("sub");
            String fullName = (String) claims.get("fullName");
            String roleCode = (String) claims.get("role");
            String roleName = (String) claims.get("roleName");
            Object permsRaw = claims.get("permissions");
            List<String> permissions = permsRaw instanceof List<?> list
                ? list.stream().map(String::valueOf).toList()
                : List.of();
            if (userIdNum == null || username == null) {
                return null;
            }
            return new AuthenticatedUserPrincipal(
                userIdNum.longValue(),
                username,
                fullName,
                roleCode,
                roleName,
                permissions
            );
        } catch (Exception ex) {
            return null;
        }
    }

    private String sign(String signingInput) throws Exception {
        Mac mac = Mac.getInstance(HMAC_ALG);
        mac.init(new SecretKeySpec(secretBytes, HMAC_ALG));
        byte[] sig = mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8));
        return B64_ENC.encodeToString(sig);
    }
}
