package wordlist;

import config.Config;
import dao.DatabaseConnection;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/*
 * Loads rockyou.txt into the "passwords" table.
 *
 *   java -cp "out:lib/*" wordlist.Import [path/to/rockyou.txt] [--force]
 *
 * - id = line number in the file, so id is the popularity rank
 *   (rockyou is sorted by frequency) and stays correct even if lines are skipped.
 * - The file is read as UTF-8. Lines that are not valid UTF-8, empty, or longer
 *   than 255 characters are skipped (they could never be matched anyway).
 * - The lookup index is built AFTER loading, which is much faster.
 *
 * Needs an account with INSERT/CREATE/INDEX rights. Set DARKTRACE_IMPORT_USER and
 * DARKTRACE_IMPORT_PASSWORD (or import.user / import.password in db.properties);
 * otherwise the normal db.user / db.password are used.
 */
public class Import {

    private static final int MAX_LENGTH = 255;
    private static final int BATCH_SIZE = 5000;

    public static void main(String[] args) {

        boolean force = false;
        String fileArg = "wordlist/rockyou.txt";

        for (String arg : args) {
            if (arg.equals("--force"))
                force = true;
            else
                fileArg = arg;
        }

        Path file = Paths.get(fileArg);

        if (!Files.isReadable(file)) {
            System.err.println("Cannot read wordlist file: " + file.toAbsolutePath());
            System.err.println("Usage: Import [path/to/rockyou.txt] [--force]");
            System.exit(1);
        }

        String user = Config.get("import.user", "DARKTRACE_IMPORT_USER", Config.dbUser());
        String pass = Config.get("import.password", "DARKTRACE_IMPORT_PASSWORD", Config.dbPassword());

        long start = System.currentTimeMillis();

        try (Connection con = DatabaseConnection.open(user, pass, "rewriteBatchedStatements=true")) {

            con.setAutoCommit(false);

            prepareTable(con, force);

            String insert =
                    "INSERT INTO passwords(id, password, length, strength_level) VALUES (?, ?, ?, ?)";

            long lineNo = 0;
            long inserted = 0;
            long skipped = 0;
            int pending = 0;

            try (PreparedStatement ps = con.prepareStatement(insert);
                 BufferedReader br = new BufferedReader(new InputStreamReader(
                         Files.newInputStream(file), StandardCharsets.UTF_8))) {

                String line;

                while ((line = br.readLine()) != null) {

                    lineNo++;   // rank = position in the file, even for skipped lines

                    if (line.isEmpty()
                            || line.length() > MAX_LENGTH
                            || line.indexOf('\uFFFD') >= 0) {
                        skipped++;
                        continue;
                    }

                    ps.setLong(1, lineNo);
                    ps.setString(2, line);
                    ps.setInt(3, line.codePointCount(0, line.length()));
                    ps.setString(4, getStrength(line));
                    ps.addBatch();
                    pending++;
                    inserted++;

                    if (pending == BATCH_SIZE) {
                        ps.executeBatch();
                        con.commit();
                        pending = 0;

                        if (inserted % 100_000 == 0)
                            System.out.println(inserted + " rows inserted...");
                    }
                }

                if (pending > 0) {
                    ps.executeBatch();
                    con.commit();
                }
            }

            System.out.println("Building index (this can take a few minutes)...");

            try (Statement st = con.createStatement()) {
                st.execute("CREATE INDEX idx_password ON passwords(password)");
            }
            con.commit();

            long secs = (System.currentTimeMillis() - start) / 1000;
            System.out.println("Import complete: " + inserted + " rows, "
                    + skipped + " lines skipped, " + secs + "s.");

        } catch (Exception e) {
            System.err.println("Import failed: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static void prepareTable(Connection con, boolean force) throws SQLException {

        try (Statement st = con.createStatement()) {

            st.execute(
                "CREATE TABLE IF NOT EXISTS passwords ("
              + " id INT UNSIGNED NOT NULL PRIMARY KEY,"
              + " password VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL,"
              + " length SMALLINT UNSIGNED NOT NULL,"
              + " strength_level VARCHAR(10) NOT NULL)");

            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM passwords")) {
                rs.next();

                if (rs.getLong(1) > 0) {
                    if (!force) {
                        throw new SQLException(
                                "Table 'passwords' already has data. Re-run with --force "
                                + "to empty it and import again.");
                    }
                    st.execute("TRUNCATE TABLE passwords");
                }
            }

            // Drop a leftover index so a re-import is fast; ignore if it doesn't exist
            try {
                st.execute("DROP INDEX idx_password ON passwords");
            } catch (SQLException ignored) { }
        }
        con.commit();
    }

    // Same rules as before, but without compiling a regex for every line
    static String getStrength(String password) {

        if (password.length() < 6)
            return "Very Weak";

        if (password.length() < 8)
            return "Weak";

        boolean hasUpper = false;
        boolean hasDigit = false;

        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isUpperCase(c)) hasUpper = true;
            else if (Character.isDigit(c)) hasDigit = true;
        }

        return (hasUpper && hasDigit) ? "Strong" : "Medium";
    }
}
