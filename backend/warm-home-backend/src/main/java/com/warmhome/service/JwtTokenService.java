package com.warmhome.service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import tools.jackson.databind.ObjectMapper;
import com.warmhome.entity.SysUser;

@Service
public class JwtTokenService {
	private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
	private static final Base64.Decoder DECODER = Base64.getUrlDecoder();
	private final byte[] secret;
	private final long expirationSeconds;
	private final ObjectMapper objectMapper;

	public JwtTokenService(@Value("${app.jwt.secret}") String secret,
			@Value("${app.jwt.expiration-seconds:43200}") long expirationSeconds,
			ObjectMapper objectMapper) {
		if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
			throw new IllegalArgumentException("JWT_SECRET must contain at least 32 bytes");
		}
		this.secret = secret.getBytes(StandardCharsets.UTF_8);
		this.expirationSeconds = expirationSeconds;
		this.objectMapper = objectMapper;
	}

	public String issue(SysUser user) {
		try {
			String header = ENCODER.encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
			long now = Instant.now().getEpochSecond();
			String payload = objectMapper.writeValueAsString(new Claims(user.getId(), user.getUsername(), user.getRole(), now, now + expirationSeconds));
			String body = header + "." + ENCODER.encodeToString(payload.getBytes(StandardCharsets.UTF_8));
			return body + "." + ENCODER.encodeToString(sign(body));
		} catch (Exception exception) {
			throw new IllegalStateException("Could not issue access token", exception);
		}
	}

	public long expirationSeconds() { return expirationSeconds; }

	public Claims verify(String token) {
		try {
			String[] parts = token.split("\\.");
			if (parts.length != 3) return null;
			var header = objectMapper.readTree(DECODER.decode(parts[0]));
			if (!"HS256".equals(header.path("alg").asText())) return null;
			if (!java.security.MessageDigest.isEqual(sign(parts[0] + "." + parts[1]), DECODER.decode(parts[2]))) return null;
			Claims claims = objectMapper.readValue(DECODER.decode(parts[1]), Claims.class);
			return claims.userId() != null && claims.exp() > Instant.now().getEpochSecond() ? claims : null;
		} catch (Exception exception) {
			return null;
		}
	}

	private byte[] sign(String value) throws Exception {
		Mac mac = Mac.getInstance("HmacSHA256");
		mac.init(new SecretKeySpec(secret, "HmacSHA256"));
		return mac.doFinal(value.getBytes(StandardCharsets.US_ASCII));
	}

	public record Claims(Long userId, String username, String role, long iat, long exp) { }
}
