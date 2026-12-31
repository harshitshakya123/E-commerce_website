package com.learn.mycart.helper;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

/**
 * Thread-safe provider for the Hibernate SessionFactory.
 * Supports dynamic configuration via environment variables and system properties
 * for seamless cloud-native deployments (Docker, Kubernetes).
 */
public class FactoryProvider {

    private static SessionFactory factory;

    public static synchronized SessionFactory getFactory() {
        try {
            if (factory == null || factory.isClosed()) {
                Configuration cfg = new Configuration().configure("hibernate.cfg.xml");

                // Retrieve environment variable or system property overrides
                String dbUrl = getEnvOrProp("DB_URL");
                String dbHost = getEnvOrProp("DB_HOST");
                String dbPort = getEnvOrProp("DB_PORT", "3306");
                String dbName = getEnvOrProp("DB_NAME", "mycart");
                String dbUser = getEnvOrProp("DB_USER");
                String dbPass = getEnvOrProp("DB_PASSWORD");

                if (dbUrl != null && !dbUrl.trim().isEmpty()) {
                    cfg.setProperty("hibernate.connection.url", dbUrl);
                } else if (dbHost != null && !dbHost.trim().isEmpty()) {
                    String generatedUrl = "jdbc:mysql://" + dbHost + ":" + dbPort + "/" + dbName
                            + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&createDatabaseIfNotExist=true";
                    cfg.setProperty("hibernate.connection.url", generatedUrl);
                }

                if (dbUser != null && !dbUser.trim().isEmpty()) {
                    cfg.setProperty("hibernate.connection.username", dbUser);
                }

                if (dbPass != null) {
                    cfg.setProperty("hibernate.connection.password", dbPass);
                }

                factory = cfg.buildSessionFactory();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return factory;
    }

    public static String getEnvOrProp(String key) {
        String val = System.getenv(key);
        if (val == null || val.trim().isEmpty()) {
            val = System.getProperty(key);
        }
        return val;
    }

    public static String getEnvOrProp(String key, String defaultVal) {
        String val = getEnvOrProp(key);
        return (val != null && !val.trim().isEmpty()) ? val : defaultVal;
    }

    public static synchronized void setFactory(SessionFactory testFactory) {
        factory = testFactory;
    }

    public static synchronized void reset() {
        if (factory != null && !factory.isClosed()) {
            factory.close();
        }
        factory = null;
    }
}
