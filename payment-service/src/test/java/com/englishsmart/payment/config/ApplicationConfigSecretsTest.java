package com.englishsmart.payment.config;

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
    @DisplayName("payment-service application.yml should not have hardcoded secrets or passwords")
    void testApplicationYamlHasNoHardcodedSecrets() throws IOException {
        ClassPathResource resource = new ClassPathResource("application.yml");
        assertTrue(resource.exists(), "application.yml must exist");

        List<PropertySource<?>> propertySources = loader.load("applicationConfig", resource);
        assertFalse(propertySources.isEmpty(), "Should load at least one property source");

        PropertySource<?> source = propertySources.get(0);

        Object dbUrl = source.getProperty("spring.datasource.url");
        assertNotNull(dbUrl, "spring.datasource.url must be defined");
        assertEquals("${SPRING_DATASOURCE_URL}", dbUrl.toString().trim());

        Object dbUser = source.getProperty("spring.datasource.username");
        assertNotNull(dbUser, "spring.datasource.username must be defined");
        assertEquals("${SPRING_DATASOURCE_USERNAME}", dbUser.toString().trim());

        Object dbPass = source.getProperty("spring.datasource.password");
        assertNotNull(dbPass, "spring.datasource.password must be defined");
        assertEquals("${SPRING_DATASOURCE_PASSWORD}", dbPass.toString().trim());

        Object internalSecret = source.getProperty("app.internal.secret");
        assertNotNull(internalSecret, "app.internal.secret must be defined");
        assertEquals("${INTERNAL_SECRET}", internalSecret.toString().trim());

        Object webhookToken = source.getProperty("sepay.webhook-token");
        assertNotNull(webhookToken, "sepay.webhook-token must be defined");
        assertEquals("${SEPAY_WEBHOOK_TOKEN}", webhookToken.toString().trim());

        Object accNumber = source.getProperty("sepay.account-number");
        assertNotNull(accNumber, "sepay.account-number must be defined");
        assertEquals("${SEPAY_ACCOUNT_NUMBER}", accNumber.toString().trim());

        Object accName = source.getProperty("sepay.account-name");
        assertNotNull(accName, "sepay.account-name must be defined");
        assertEquals("${SEPAY_ACCOUNT_NAME}", accName.toString().trim());
    }
}
