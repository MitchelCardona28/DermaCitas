package com.mycompany.dermacitas.config;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

/** Thread-safe pooled JDBC connection access externalized in db.properties. */
public final class ConnectionFactory {
    private static final Logger LOGGER =
            Logger.getLogger(ConnectionFactory.class.getName());
    private static final Properties PROPERTIES = loadProperties();
    private static final HikariDataSource DATA_SOURCE = createDataSource();

    private ConnectionFactory() {
    }

    private static Properties loadProperties() {
        Properties properties = new Properties();
        try (InputStream input = ConnectionFactory.class.getClassLoader()
                .getResourceAsStream("db.properties")) {
            if (input == null) {
                return properties;
            }
            properties.load(input);
            return properties;
        } catch (IOException exception) {
            throw new IllegalStateException("No fue posible leer db.properties", exception);
        }
    }

    /** Borrows a JDBC connection from the shared pool. */
    public static Connection getConnection() throws SQLException {
        try {
            return DATA_SOURCE.getConnection();
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "No fue posible obtener una conexión JDBC", exception);
            throw exception;
        }
    }

    /** Closes the connection pool during application shutdown. */
    public static void close() {
        DATA_SOURCE.close();
    }

    private static HikariDataSource createDataSource() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(requiredSetting("db.url", "DERMACITAS_DB_URL"));
        config.setUsername(requiredSetting("db.user", "DERMACITAS_DB_USER"));
        config.setPassword(requiredSetting("db.password", "DERMACITAS_DB_PASSWORD"));
        config.setPoolName("DermaCitasPool");
        config.setMaximumPoolSize(integerSetting("db.pool.maximumSize", 10));
        config.setMinimumIdle(integerSetting("db.pool.minimumIdle", 1));
        config.setConnectionTimeout(10_000);
        config.setInitializationFailTimeout(-1);
        try {
            return new HikariDataSource(config);
        } catch (RuntimeException exception) {
            LOGGER.log(Level.SEVERE, "No fue posible inicializar el pool JDBC", exception);
            throw exception;
        }
    }

    private static String requiredSetting(String property, String environmentVariable) {
        String value = System.getProperty(property);
        if (value == null || value.isBlank()) {
            value = System.getenv(environmentVariable);
        }
        if (value == null || value.isBlank()) {
            value = PROPERTIES.getProperty(property);
        }
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Falta configurar " + property + " o " + environmentVariable);
        }
        return value.trim();
    }

    private static int integerSetting(String property, int defaultValue) {
        String value = System.getProperty(property);
        if (value == null || value.isBlank()) {
            value = System.getenv(property.toUpperCase(java.util.Locale.ROOT)
                    .replace('.', '_'));
        }
        if (value == null || value.isBlank()) {
            value = PROPERTIES.getProperty(property);
        }
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            int parsed = Integer.parseInt(value.trim());
            if (parsed < 1) {
                throw new IllegalArgumentException(property + " debe ser mayor que cero");
            }
            return parsed;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Valor entero inválido para " + property, exception);
        }
    }
}
