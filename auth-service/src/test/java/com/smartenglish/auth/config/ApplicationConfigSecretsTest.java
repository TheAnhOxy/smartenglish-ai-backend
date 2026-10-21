package com.smartenglish.auth.config;

import com.smartenglish.auth.security.JwtProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ApplicationConfigSecretsTest {

    private final YamlPropertySourceLoader loader = new YamlPropertySourceLoader();

    @Test
    @DisplayName("application.yml should not have hardcoded secrets or passwords")
    void testApplicationYamlHasNoHardcodedSecrets() throws IOException {
        ClassPathResource resource = new ClassPathResource("application.yml");
        assertTrue(resource.exists(), "application.yml must exist");

        List<PropertySource<?>> propertySources = loader.load("applicationConfig", resource);
        assertFalse(propertySources.isEmpty(), "Should load at least one property source");

        PropertySource<?> source = propertySources.get(0);

        // Check database credentials
        Object dbUrl = source.getProperty("spring.datasource.url");
        assertNotNull(dbUrl, "spring.datasource.url must be defined");
        assertEquals("${SPRING_DATASOURCE_URL}", dbUrl.toString().trim());

        Object dbUser = source.getProperty("spring.datasource.username");
        assertNotNull(dbUser, "spring.datasource.username must be defined");
        assertEquals("${SPRING_DATASOURCE_USERNAME}", dbUser.toString().trim());

        Object dbPass = source.getProperty("spring.datasource.password");
        assertNotNull(dbPass, "spring.datasource.password must be defined");
        assertEquals("${SPRING_DATASOURCE_PASSWORD}", dbPass.toString().trim());

        // Check JWT secret
        Object jwtSecret = source.getProperty("jwt.secret");
        assertNotNull(jwtSecret, "jwt.secret must be defined");
        assertEquals("${JWT_SECRET}", jwtSecret.toString().trim());

        // Check Internal Secret
        Object internalSecret = source.getProperty("app.internal.secret");
        assertNotNull(internalSecret, "app.internal.secret must be defined");
        assertEquals("${INTERNAL_SECRET}", internalSecret.toString().trim());
    }

    @Test
    @DisplayName("JwtProvider must reject blank, short, or placeholder secrets")
    void testJwtProviderValidation() {
        JwtProvider provider = new JwtProvider();

        // 1. Blank
        ReflectionTestUtils.setField(provider, "jwtSecret", "");
        assertThrows(IllegalStateException.class, provider::validateConfiguration);

        // 2. Placeholder CHANGE_ME
        ReflectionTestUtils.setField(provider, "jwtSecret", "CHANGE_ME_PLEASE_SET_A_SECURE_KEY_THAT_HAS_OVER_32_CHARS");
        assertThrows(IllegalStateException.class, provider::validateConfiguration);

        // 3. Too short (< 32 bytes)
        ReflectionTestUtils.setField(provider, "jwtSecret", "too-short-key");
        assertThrows(IllegalStateException.class, provider::validateConfiguration);

        // 4. Valid secret (>= 32 bytes without placeholder)
        ReflectionTestUtils.setField(provider, "jwtSecret", "this_is_a_sufficiently_long_and_valid_jwt_secret_key_12345");
        assertDoesNotThrow(provider::validateConfiguration);
    }
}
