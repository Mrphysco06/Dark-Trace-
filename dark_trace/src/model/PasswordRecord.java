package model;

public class PasswordRecord {

    // Private Variables
    // (Encapsulation)

    private String password;
    private String passwordStrength;
    private int id;

    // Constructor

    public PasswordRecord(String password,
                          String passwordStrength,
                          int id) {

        this.password = password;
        this.passwordStrength = passwordStrength;
        this.id = id;
    }

    // Getter Methods

    public String getPassword() {
        return password;
    }

    public String getPasswordStrength() {
        return passwordStrength;
    }

    public int getid() {
        return id;
    }

    // Setter Methods

    public void setPassword(String password) {
        this.password = password;
    }

    public void setPasswordStrength(String passwordStrength) {
        this.passwordStrength = passwordStrength;
    }

    public void setid(int id) {
        this.id = id;
    }

    // The password itself is intentionally left out so it can't leak into logs.
    @Override
    public String toString() {
        return "PasswordRecord{" +
                "passwordStrength='" + passwordStrength + '\'' +
                ", id=" + id +
                '}';
    }
}
