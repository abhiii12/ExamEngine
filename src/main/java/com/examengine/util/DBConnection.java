package com.examengine.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Manages HikariCP connection pool.
 * Static block runs ONCE when class is first loaded.
 * All DAOs call DBConnection.getConnection()
 * to borrow a connection from the pool.
 */
public class DBConnection {

    private static HikariDataSource dataSource;

    static {
        try {
            Properties props = new Properties();

            InputStream input = DBConnection.class
                    .getClassLoader()
                    .getResourceAsStream("db.properties");

            if (input == null) {
                throw new RuntimeException(
                        "db.properties not found. " +
                                "Create it in src/main/resources/"
                );
            }

            props.load(input);

            // After props.load(input) add this validation:

            String url      = props.getProperty("db.url");
            String username = props.getProperty("db.username");
            String password = props.getProperty("db.password");

// Validate none are missing or placeholder values
            if (url == null || url.trim().isEmpty()) {
                throw new RuntimeException(
                        "db.url is missing in db.properties"
                );
            }
            if (username == null || username.trim().isEmpty()) {
                throw new RuntimeException(
                        "db.username is missing in db.properties"
                );
            }
            if (password == null ||
                    password.equals("your_password_here")) {
                throw new RuntimeException(
                        "db.password not set. " +
                                "Edit db.properties with real password."
                );
            }
            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(url);
            config.setUsername(username);
            config.setPassword(password);


            config.setJdbcUrl(
                    props.getProperty("db.url")
            );
            config.setUsername(
                    props.getProperty("db.username")
            );
            config.setPassword(
                    props.getProperty("db.password")
            );
            config.setMaximumPoolSize(
                    Integer.parseInt(
                            props.getProperty(
                                    "db.pool.size", "10")
                    )
            );
            config.setMinimumIdle(
                    Integer.parseInt(
                            props.getProperty(
                                    "db.pool.min.idle", "2")
                    )
            );
            config.setConnectionTimeout(30000);
            config.setPoolName("ExamEnginePool");

            dataSource = new HikariDataSource(config);
            System.out.println(
                    "[DB] Pool ready ✅"
            );

        } catch (IOException e) {
            throw new RuntimeException(
                    "Failed to load db.properties: "
                            + e.getMessage()
            );
        }
    }

    public static Connection getConnection()
            throws SQLException {
        return dataSource.getConnection();
    }

    public static void shutdown() {
        if (dataSource != null
                && !dataSource.isClosed()) {
            dataSource.close();
            System.out.println(
                    "[DB] Pool shut down ✅"
            );
        }
    }
}