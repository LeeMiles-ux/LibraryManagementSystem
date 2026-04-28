package com.library.database;

import java.sql.*;
import java.util.Properties;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class DatabaseConnection {
    private static final Logger logger = LogManager.getLogger(DatabaseConnection.class);
    private static final String URL = "jdbc:mysql://localhost:3306/library_db";
    private static final String USER = "root";  // Change to your MySQL username
    private static final String PASSWORD = "";  // Change to your MySQL password

    private static Connection connection = null;

    // Singleton pattern - single database connection pool
    public static Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            try {
                Properties props = new Properties();
                props.setProperty("user", USER);
                props.setProperty("password", PASSWORD);
                props.setProperty("useSSL", "false");
                props.setProperty("serverTimezone", "UTC");
                props.setProperty("allowPublicKeyRetrieval", "true");

                connection = DriverManager.getConnection(URL, props);
                logger.info("Database connection established successfully");
            } catch (SQLException e) {
                logger.error("Failed to connect to database: " + e.getMessage());
                throw e;
            }
        }
        return connection;
    }

    // Use PreparedStatement to prevent SQL injection
    public static PreparedStatement prepareStatement(String sql) throws SQLException {
        return getConnection().prepareStatement(sql);
    }

    public static PreparedStatement prepareStatement(String sql, int returnGeneratedKeys) throws SQLException {
        return getConnection().prepareStatement(sql, returnGeneratedKeys);
    }

    public static void closeConnection() {
        if (connection != null) {
            try {
                connection.close();
                logger.info("Database connection closed");
            } catch (SQLException e) {
                logger.error("Error closing connection: " + e.getMessage());
            }
        }
    }
}