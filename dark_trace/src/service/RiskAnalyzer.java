package service;

import dao.PasswordDao;
import interfaces.RiskStrategy;
import model.AnalysisResult;
import model.PasswordRecord;
import model.Strength;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class RiskAnalyzer implements RiskStrategy {

    private static final int TOP_1M = 1_000_000;
    private static final int TOP_5M = 5_000_000;

    private final PasswordDao passwordDao;

    public RiskAnalyzer() {
        this(new PasswordDao());
    }

    // Lets tests plug in a fake DAO
    public RiskAnalyzer(PasswordDao passwordDao) {
        this.passwordDao = passwordDao;
    }

    // =========================
    // MAIN ENTRY POINT
    // One database round-trip per analysis.
    // =========================
    public AnalysisResult analyze(String password) throws SQLException {

        // The password itself + "obvious variants" (Password1! -> password)
        List<String> variants = variantCandidates(password);

        List<String> toLookUp = new ArrayList<>();
        toLookUp.add(password);
        toLookUp.addAll(variants);

        Map<String, PasswordRecord> found = passwordDao.findByPasswords(toLookUp);

        PasswordRecord record = found.get(password);

        boolean variantOfBreached = false;
        if (record == null) {
            for (String variant : variants) {
                PasswordRecord vr = found.get(variant);
                if (vr != null && vr.getid() <= TOP_1M) {
                    variantOfBreached = true;
                    break;
                }
            }
        }

        // Strength is capped at WEAK if the password (or its base word)
        // is already known to attackers, whatever its character mix.
        Strength strength = evaluateStrength(password);
        if (record != null || variantOfBreached)
            strength = Strength.weakerOf(strength, Strength.WEAK);

        int score = computeScore(password, record, variantOfBreached, strength);
        String level = getRiskLevel(score);

        return new AnalysisResult(
                record != null,
                variantOfBreached,
                rankText(record),
                strength,
                score,
                level,
                getRecommendation(level));
    }

    // =========================
    // RiskStrategy
    // =========================
    @Override
    public int calculateRisk(String password) throws SQLException {
        return analyze(password).getRiskScore();
    }

    // =========================
    // SCORING
    // =========================
    private int computeScore(String password,
                             PasswordRecord record,
                             boolean variantOfBreached,
                             Strength strength) {

        int riskScore = 10;

        //  Rule 1: Breach
        if (record != null) {
            riskScore += 40;

            String dbStrength = record.getPasswordStrength();

            if (dbStrength != null) {
                if (dbStrength.equalsIgnoreCase("Very Weak"))
                    riskScore += 30;
                else if (dbStrength.equalsIgnoreCase("Weak"))
                    riskScore += 20;
                else if (dbStrength.equalsIgnoreCase("Medium"))
                    riskScore += 10;
                else if (dbStrength.equalsIgnoreCase("Strong"))
                    riskScore += 5;
            }

            // Rank logic
            if (record.getid() <= TOP_1M)
                riskScore += 20;

        } else if (variantOfBreached) {
            // Not in the list itself, but a trivial tweak of a very common password
            riskScore += 25;
        }

        //  Rule 2: Length
        if (password.length() < 8)
            riskScore += 10;

        //  Rule 3: Estimated strength (even if not in DB)
        switch (strength) {
            case VERY_WEAK: riskScore += 30; break;
            case WEAK:      riskScore += 20; break;
            case MODERATE:  riskScore += 10; break;
            default:        break;
        }

        // Cap
        return Math.min(riskScore, 100);
    }

    // =========================
    //  RANK TEXT
    // =========================
    private String rankText(PasswordRecord record) {

        if (record == null)
            return "Not Found";

        if (record.getid() <= TOP_1M)
            return "Top 1M";
        if (record.getid() <= TOP_5M)
            return "Top 5M";

        return "Found (Above 5M)";
    }

    // =========================
    //  PASSWORD STRENGTH
    //  Based on estimated entropy (length x character pool),
    //  with a discount for repeated / sequential characters.
    //  Long passphrases score well; short "complex" ones don't.
    // =========================
    public Strength evaluateStrength(String password) {

        int length = password.codePointCount(0, password.length());

        if (length < 6)
            return Strength.VERY_WEAK;

        double bits = estimateEntropyBits(password);

        Strength result;
        if (bits < 28)
            result = Strength.VERY_WEAK;
        else if (bits < 36)
            result = Strength.WEAK;
        else if (bits < 60)
            result = Strength.MODERATE;
        else
            result = Strength.STRONG;

        // Anything under 8 characters is never better than WEAK
        if (length < 8)
            result = Strength.weakerOf(result, Strength.WEAK);

        return result;
    }

    static double estimateEntropyBits(String password) {

        boolean hasLower = false, hasUpper = false, hasDigit = false, hasOther = false;

        double effectiveLength = 0;
        int previous = -1;

        for (int i = 0; i < password.length(); ) {
            int cp = password.codePointAt(i);
            i += Character.charCount(cp);

            if (Character.isLowerCase(cp))
                hasLower = true;
            else if (Character.isUpperCase(cp))
                hasUpper = true;
            else if (Character.isDigit(cp))
                hasDigit = true;
            else
                hasOther = true;

            // Predictable characters add little
            if (cp == previous)
                effectiveLength += 0.25;          // aaaa
            else if (previous != -1 && Math.abs(cp - previous) == 1)
                effectiveLength += 0.5;           // abc / 123
            else
                effectiveLength += 1.0;

            previous = cp;
        }

        int pool = 0;
        if (hasLower) pool += 26;
        if (hasUpper) pool += 26;
        if (hasDigit) pool += 10;
        if (hasOther) pool += 33;

        if (pool == 0)
            return 0;

        return effectiveLength * (Math.log(pool) / Math.log(2));
    }

    // =========================
    //  VARIANT DETECTION
    //  "P@ssw0rd2024!" -> "password"
    //  Lower-case, undo common look-alike substitutions,
    //  strip leading/trailing digits and symbols.
    // =========================
    static List<String> variantCandidates(String password) {

        // '1' can stand for either 'i' or 'l'
        String[] oneAs = {"i", "l"};

        Set<String> result = new LinkedHashSet<>();

        for (String one : oneAs) {
            StringBuilder sb = new StringBuilder();

            for (char c : password.toLowerCase().toCharArray()) {
                switch (c) {
                    case '0': sb.append('o'); break;
                    case '1': sb.append(one); break;
                    case '3': sb.append('e'); break;
                    case '4': sb.append('a'); break;
                    case '@': sb.append('a'); break;
                    case '5': sb.append('s'); break;
                    case '$': sb.append('s'); break;
                    case '7': sb.append('t'); break;
                    case '!': sb.append('i'); break;
                    default:  sb.append(c);
                }
            }

            String base = stripNonLetters(sb.toString());

            if (base.length() >= 4 && !base.equals(password))
                result.add(base);

            // Also try the version where the trailing junk is stripped
            // from the *original* characters (Summer2024! -> summer)
            String plain = stripNonLetters(password.toLowerCase());
            if (plain.length() >= 4 && !plain.equals(password))
                result.add(plain);
        }

        return new ArrayList<>(result);
    }

    private static String stripNonLetters(String s) {
        int start = 0;
        int end = s.length();

        while (start < end && !Character.isLetter(s.charAt(start))) start++;
        while (end > start && !Character.isLetter(s.charAt(end - 1))) end--;

        return s.substring(start, end);
    }

    // =========================
    // RISK LEVEL
    // =========================
    public String getRiskLevel(int score) {

        if (score <= 25)
            return "SAFE";

        else if (score <= 50)
            return "MODERATE";

        else if (score <= 75)
            return "HIGH RISK";

        else
            return "CRITICAL";
    }

    private String getRecommendation(String level) {
        switch (level) {
            case "CRITICAL":
                return "Change Immediately!";
            case "HIGH RISK":
                return "High risk. Update strongly recommended.";
            case "MODERATE":
                return "Moderate risk. Make it longer and less predictable.";
            default:
                return "Password looks relatively safe. Never reuse it across sites.";
        }
    }
}
