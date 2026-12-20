package dao;

import config.Config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    /** Connection using the normal (read-only) application account. */
    public static Connection getConnection() throws SQLException {
        return open(Config.dbUser(), Config.dbPassword(), null);
    }

    /** Connection with explicit credentials (used by the importer). */
    public static Connection open(String user, String password, String extraParams)
            throws SQLException {

        if (user == null || password == null) {
            throw new SQLException(
                    "Database credentials are not configured. Copy "
                    + "db.properties.example to db.properties and fill it in "
                    + "(or set DARKTRACE_DB_USER / DARKTRACE_DB_PASSWORD).");
        }

        try {
            // Explicitly load MySQL JDBC Driver
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException(
                    "MySQL JDBC driver not found. Make sure lib/mysql-connector-j-*.jar "
                    + "is on the classpath.", e);
        }

        return DriverManager.getConnection(Config.jdbcUrl(extraParams), user, password);
    }
}
