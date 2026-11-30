package com.mycompany.dermacitas.config;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Centralized JDBC connection access externalized in db.properties. */
public final class ConnectionFactory {
    private static final Properties PROPERTIES = loadProperties();

    private ConnectionFactory() {
    }

    private static Properties loadProperties() {
        Properties properties = new Properties();
        try (InputStream input = ConnectionFactory.class.getClassLoader()
                .getResourceAsStream("db.properties")) {
            if (input == null) {
                throw new IllegalStateException(
                        "No se encontró src/main/resources/db.properties. Copie db.properties.example.");
            }
            properties.load(input);
            return properties;
        } catch (IOException exception) {
            throw new IllegalStateException("No fue posible leer db.properties", exception);
        }
    }

    /** Obtiene una conexión JDBC nueva. */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                PROPERTIES.getProperty("db.url"),
                PROPERTIES.getProperty("db.user"),
                PROPERTIES.getProperty("db.password"));
    }
}
