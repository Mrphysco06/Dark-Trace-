package interfaces;

import java.sql.SQLException;

/*
 * RiskStrategy.java
 *
 * Interface for calculating password risk
 *
 * This provides:
 * Abstraction + Polymorphism
 */

public interface RiskStrategy {

    /*
     * Method:
     * calculateRisk()
     *
     * Input:
     * password entered by user
     *
     * Output:
     * integer risk score (0-100)
     *
     * Throws SQLException when the breach database cannot be reached,
     * so a failure is never mistaken for "password is safe".
     */
    int calculateRisk(String password) throws SQLException;
}
