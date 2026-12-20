package config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/*
 * Config.java
 *
 * Reads settings (database host, user, password...) so that no
 * credentials ever live in the source code.
 *
 * Lookup order for every setting:
 *   1. environment variable
 *   2. db.properties file (path can be changed with DARKTRACE_CONFIG)
 *   3. built-in default (only for non-secret values)
 */
public final class Config {

    private static final Properties FILE = load();

    private Config() { }

    private static Properties load() {
        Properties props = new Properties();
        String name = System.getenv("DARKTRACE_CONFIG");
        Path path = Paths.get(name == null || name.isEmpty() ? "db.properties" : name);

        if (Files.isReadable(path)) {
            try (InputStream in = Files.newInputStream(path)) {
                props.load(in);
            } catch (IOException e) {
                System.err.println("Could not read " + path + ": " + e.getMessage());
            }
        }
        return props;
    }

    public static String get(String key, String envName, String defaultValue) {
        String value = System.getenv(envName);

        if (value == null || value.isEmpty())
            value = FILE.getProperty(key);

        if (value == null || value.isEmpty())
            value = defaultValue;

        return value;
    }

    public static String dbUser() {
        return get("db.user", "DARKTRACE_DB_USER", null);
    }

    public static String dbPassword() {
        return get("db.password", "DARKTRACE_DB_PASSWORD", null);
    }

    public static String jdbcUrl(String extraParams) {
        String host = get("db.host", "DARKTRACE_DB_HOST", "localhost");
        String port = get("db.port", "DARKTRACE_DB_PORT", "3306");
        String name = get("db.name", "DARKTRACE_DB_NAME", "breach_checker");

        String url = "jdbc:mysql://" + host + ":" + port + "/" + name
                + "?characterEncoding=UTF-8&connectTimeout=5000&socketTimeout=60000";

        if (extraParams != null && !extraParams.isEmpty())
            url += "&" + extraParams;

        return url;
    }
}
