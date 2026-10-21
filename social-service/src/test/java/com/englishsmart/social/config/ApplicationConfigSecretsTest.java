package com.englishsmart.social.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ApplicationConfigSecretsTest {

    private final YamlPropertySourceLoader loader = new YamlPropertySourceLoader();

    @Test
    @DisplayName("social-service application.yml should not have hardcoded secrets or passwords")
    void testApplicationYamlHasNoHardcodedSecrets() throws IOException {
        ClassPathResource resource = new ClassPathResource("application.yml");
        assertTrue(resource.exists(), "application.yml must exist");

        List<PropertySource<?>> propertySources = loader.load("applicationConfig", resource);
        assertFalse(propertySources.isEmpty(), "Should load at least one property source");

        PropertySource<?> source = propertySources.get(0);

        Object mongoUri = source.getProperty("spring.data.mongodb.uri");
        assertNotNull(mongoUri, "spring.data.mongodb.uri must be defined");
        assertEquals("${MONGODB_URI}", mongoUri.toString().trim());

        Object jwtSecret = source.getProperty("jwt.secret");
        assertNotNull(jwtSecret, "jwt.secret must be defined");
        assertEquals("${JWT_SECRET}", jwtSecret.toString().trim());

        Object internalSecret = source.getProperty("app.internal.secret");
        assertNotNull(internalSecret, "app.internal.secret must be defined");
        assertEquals("${INTERNAL_SECRET}", internalSecret.toString().trim());
    }
}
