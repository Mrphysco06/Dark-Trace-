package dao;

import model.PasswordRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PasswordDao {

    /**
     * Looks up one password.
     *
     * @return the record, or null if the password is genuinely not in the list
     * @throws SQLException if the database could not be queried. A failure is
     *         NOT the same as "not found", so callers must handle it.
     */
    public PasswordRecord getPasswordDetails(String inputPassword) throws SQLException {
        return findByPasswords(List.of(inputPassword)).get(inputPassword);
    }

    /**
     * Looks up several passwords in a single query / connection.
     *
     * The returned map is keyed by the exact password string stored in the
     * database. If a password appears more than once, the entry with the
     * lowest id (best rank) is kept. Callers should use map.get(candidate),
     * which only matches exact (case- and space-sensitive) strings.
     */
    public Map<String, PasswordRecord> findByPasswords(Collection<String> candidates)
            throws SQLException {

        Map<String, PasswordRecord> found = new HashMap<>();

        if (candidates.isEmpty())
            return found;

        String placeholders =
                String.join(",", Collections.nCopies(candidates.size(), "?"));

        String query =
                "SELECT id, password, strength_level FROM passwords "
                + "WHERE password IN (" + placeholders + ")";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {

            int index = 1;
            for (String candidate : candidates)
                pstmt.setString(index++, candidate);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    String password = rs.getString("password");
                    PasswordRecord record = new PasswordRecord(
                            password,
                            rs.getString("strength_level"),
                            rs.getInt("id"));

                    PasswordRecord existing = found.get(password);
                    if (existing == null || record.getid() < existing.getid())
                        found.put(password, record);
                }
            }
        }

        return found;
    }
}
