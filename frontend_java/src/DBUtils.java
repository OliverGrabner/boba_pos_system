package frontend_java.src;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Database connection utility that reads credentials from config.properties file.
 *
 * Configuration via config.properties file (in project root):
 * DB_URL=jdbc:postgresql://host/db
 * DB_USER=username
 * DB_PASSWORD=password
 *
 * @author Team 41
 * @since 1.0
 */
public final class DBUtils {

    public static final String DEFAULT_SQLITE_URL = "jdbc:sqlite:dev.db";

    static {
        try { Class.forName("org.postgresql.Driver"); } catch (Throwable ignored) {}
        try { Class.forName("org.sqlite.JDBC"); }      catch (Throwable ignored) {}
    }

    private DBUtils() {} // no instantiation

    /**
     * Loads database configuration from config.properties file using standard Java Properties.
     *
     * @return Properties object with DB_URL, DB_USER, DB_PASSWORD
     * @throws IOException if config file cannot be read and env vars are not set
     */
    private static Properties loadConfig() throws IOException {
        Properties props = new Properties();

        // Try loading from config.properties file
        try (InputStream input = new FileInputStream("config.properties")) {
            props.load(input);
            return props;
        } catch (IOException e) {
            // If file not found, try environment variables as fallback
            String url = System.getenv("DB_URL");
            String user = System.getenv("DB_USER");
            String pass = System.getenv("DB_PASSWORD");

            if (url != null && user != null && pass != null) {
                props.setProperty("DB_URL", url);
                props.setProperty("DB_USER", user);
                props.setProperty("DB_PASSWORD", pass);
                return props;
            }

            throw new IOException("Could not load config.properties file and environment variables not set", e);
        }
    }

    /**
     * Creates and returns a JDBC Connection using credentials from config.properties or environment variables.
     *
     * @return an open Connection to the configured JDBC URL
     * @throws SQLException if the connection attempt fails or credentials are missing
     */
    public static Connection getConnectionFromEnv() throws SQLException {
        try {
            // Load configuration from file or environment
            Properties config = loadConfig();

            String url = config.getProperty("DB_URL");
            String user = config.getProperty("DB_USER");
            String pass = config.getProperty("DB_PASSWORD");

            // Validate credentials
            if (url == null || url.isBlank()) {
                throw new SQLException("DB_URL not configured in config.properties or environment");
            }
            if (user == null || user.isBlank()) {
                throw new SQLException("DB_USER not configured in config.properties or environment");
            }
            if (pass == null || pass.isBlank()) {
                throw new SQLException("DB_PASSWORD not configured in config.properties or environment");
            }

            Properties props = new Properties();
            props.setProperty("user", user);
            props.setProperty("password", pass);
            return DriverManager.getConnection(url, props);
        } catch (IOException e) {
            throw new SQLException("Failed to load database configuration", e);
        }
    }

    /**
     * Returns {@code true} if the provided {@link Connection} appears to target SQLite.
     *
     * @param conn an open JDBC connection
     * @return {@code true} if the connection's URL starts with {@code jdbc:sqlite:}; otherwise {@code false}
     */
    public static boolean isSQLite(Connection conn) {
        try {
            String url = conn.getMetaData().getURL();
            return isSQLiteUrl(url);
        } catch (SQLException e) {
            return false;
        }
    }

    /**
     * Returns {@code true} if the given JDBC URL denotes an SQLite connection.
     *
     * @param url a JDBC URL (e.g., {@code jdbc:sqlite:dev.db})
     * @return {@code true} if {@code url} is non-null and starts with {@code jdbc:sqlite:}; otherwise {@code false}
     */
    public static boolean isSQLiteUrl(String url) {
        return url != null && url.startsWith("jdbc:sqlite:");
    }

    /**
     * Closes the given resource, suppressing and ignoring any exception.
     *
     * @param c an {@link AutoCloseable} resource (may be {@code null})
     */
    public static void closeQuietly(AutoCloseable c) {
        if (c != null) {
            try { c.close(); } catch (Exception ignored) {}
        }
    }
}
