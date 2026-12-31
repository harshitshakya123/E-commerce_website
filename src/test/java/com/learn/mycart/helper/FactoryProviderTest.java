package com.learn.mycart.helper;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Unit tests verifying environment and system property resolution in FactoryProvider.
 */
public class FactoryProviderTest {

    @Test
    public void testGetEnvOrPropWithDefaultValue() {
        String randomKey = "NON_EXISTING_KEY_XYZ_12345";
        String defaultValue = "fallback_value";
        String result = FactoryProvider.getEnvOrProp(randomKey, defaultValue);
        assertEquals("fallback_value", result);
    }

    @Test
    public void testGetEnvOrPropWithSystemProperty() {
        String testKey = "TEST_CUSTOM_DB_HOST";
        System.setProperty(testKey, "custom-db-server");
        try {
            String result = FactoryProvider.getEnvOrProp(testKey);
            assertEquals("custom-db-server", result);
        } finally {
            System.clearProperty(testKey);
        }
    }
}
