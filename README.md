# 🔍 DarkTrace

**A local password breach & risk analyzer built with Java Swing and MySQL.**

DarkTrace checks a password against the RockYou leak, estimates how strong it really is, and gives it a 0–100 risk score with a plain-English recommendation. Everything runs on your own machine; nothing is sent over the internet.

![DarkTrace screenshot](docs/screenshot.png)

## Features

- **Breach lookup** against ~14 million leaked passwords stored in MySQL (indexed, case-sensitive).
- **Popularity rank** (Top 1M / Top 5M / above), since RockYou is sorted by frequency.
- **Variant detection**: flags small tweaks of very common passwords, e.g. `P@ssw0rd2024!` → `password`.
- **Entropy-based strength rating** that rewards length, so passphrases beat short "complex" passwords, and penalizes repeats and sequences (`aaaa`, `abc123`).
- **Risk score and level**: SAFE, MODERATE, HIGH RISK or CRITICAL.
- **Random password suggestion** generated with `SecureRandom` (not a predictable edit of your input).
- **Responsive UI**: lookups run off the UI thread, and database errors are reported clearly instead of being shown as "safe".
- **No secrets in code**: credentials come from environment variables or a git-ignored config file, and the app uses a read-only database account.

## How the risk score works

| Signal | Effect |
|---|---|
| Exact match in the leak list | +40, plus more for weak entries and +20 if ranked in the top 1M |
| Variation of a top-1M password | +25 |
| Shorter than 8 characters | +10 |
| Estimated strength (very weak / weak / moderate) | +30 / +20 / +10 |

The base score is 10 and the total is capped at 100. Levels: **≤25** SAFE, **≤50** MODERATE, **≤75** HIGH RISK, **>75** CRITICAL. A password found in the list is never rated better than WEAK.

## Tech stack

- Java 17+ (Swing)
- MySQL 8.0+ with JDBC (`mysql-connector-j` 9.5.0)
- Layered design: `dao` → `service` → `ui`, with `model` and `interfaces` shared

## Project structure

```
dark_trace/
├── src/
│   ├── DarkTrace.java          # entry point
│   ├── config/Config.java      # env vars / db.properties loader
│   ├── dao/                    # database access (JDBC)
│   ├── interfaces/             # RiskStrategy
│   ├── model/                  # PasswordRecord, AnalysisResult, Strength
│   ├── service/                # RiskAnalyzer, PasswordGenerator
│   ├── ui/                     # MainUI, BackgroundPanel
│   └── wordlist/Import.java    # rockyou.txt → MySQL importer
├── resources/                  # logo and background images
├── sql/                        # schema + migration scripts
├── lib/                        # MySQL JDBC driver
├── wordlist/                   # put rockyou.txt here (not committed)
├── db.properties.example
└── darktrace.sh / darktrace.bat
```

## Getting started

### Prerequisites

- JDK 17 or newer (`javac` on your PATH)
- MySQL 8.0 or newer
- `rockyou.txt` (not included in this repo; it is widely available online)

### 1. Clone

```bash
git clone https://github.com/<your-username>/dark_trace.git
cd dark_trace
```

### 2. Create the database

Open `sql/schema.sql`, replace `CHANGE_ME_TO_A_LONG_RANDOM_PASSWORD` with your own password, then run:

```bash
mysql -u root -p < sql/schema.sql
```

This creates the `breach_checker` database, the `passwords` table, and a read-only `darktrace` user for the app.

### 3. Configure credentials

```bash
cp db.properties.example db.properties      # Windows: copy db.properties.example db.properties
```

Edit `db.properties` and set `db.password` to the password you chose above. This file is git-ignored.

### 4. Import the wordlist (one time)

Place `rockyou.txt` in the `wordlist/` folder. The importer needs an account that can insert rows and create an index (for example root):

```bash
# Linux / macOS
export DARKTRACE_IMPORT_USER=root
export DARKTRACE_IMPORT_PASSWORD=your_root_password
./darktrace.sh import

# Windows
set DARKTRACE_IMPORT_USER=root
set DARKTRACE_IMPORT_PASSWORD=your_root_password
darktrace.bat import
```

This loads about 14 million rows and takes a few minutes. Add `--force` to empty the table and import again.

### 5. Run

```bash
./darktrace.sh run        # Windows: darktrace.bat run
```

The first run compiles the project automatically. You can also run `./darktrace.sh build` on its own.

**IntelliJ IDEA:** open the folder, set the project SDK, and run `DarkTrace`. Keep the working directory at the project root so `db.properties` is found.

## Configuration

Every setting can be a `db.properties` entry or an environment variable (the environment wins).

| `db.properties` key | Environment variable | Default |
|---|---|---|
| `db.host` | `DARKTRACE_DB_HOST` | `localhost` |
| `db.port` | `DARKTRACE_DB_PORT` | `3306` |
| `db.name` | `DARKTRACE_DB_NAME` | `breach_checker` |
| `db.user` | `DARKTRACE_DB_USER` | none (required) |
| `db.password` | `DARKTRACE_DB_PASSWORD` | none (required) |
| `import.user` | `DARKTRACE_IMPORT_USER` | falls back to `db.user` |
| `import.password` | `DARKTRACE_IMPORT_PASSWORD` | falls back to `db.password` |

Set `DARKTRACE_CONFIG` to load the properties file from a different path.

## Troubleshooting

| Problem | Likely cause |
|---|---|
| "Database credentials are not configured" | `db.properties` is missing, or you launched from a different folder |
| "Access denied for user" | The password in `db.properties` doesn't match the one set in `schema.sql` |
| "Communications link failure" | MySQL isn't running, or the host/port is wrong |
| "Table 'passwords' already has data" | Re-run the importer with `--force` |
| `javac` is not recognized | The JDK's `bin` folder isn't on your PATH |

Already imported with an older version of this project? Re-import with `--force`, or run `sql/migrate_existing_table.sql` to make matching case-sensitive and add the lookup index.

## Limitations

- **RockYou is a 2009 leak.** "Not found" does **not** mean a password is safe.
- Passwords are compared in plaintext against a local database. That is fine for a local learning tool; a public service should use hash-prefix (k-anonymity) lookups like Have I Been Pwned.
- Variant detection checks common substitutions only; it is not a full cracking-rule engine.
- Strength is an estimate based on length and character mix, not a guarantee.

## Roadmap ideas

- A second `RiskStrategy` implementation (for example, one based on a zxcvbn-style pattern matcher)
- Hash-based (SHA-1 prefix) lookups
- Light theme and a password-visibility toggle
- Unit tests for the scoring logic

## Acknowledgments

- The RockYou password list, a widely used dataset for security research and education.
- [MySQL Connector/J](https://dev.mysql.com/downloads/connector/j/).

## Disclaimer

This project is for education and personal use. Never type a password you actively use into any tool you don't fully trust, and use a password manager to generate and store unique passwords.

## License

Add a license of your choice (for example MIT) as a `LICENSE` file, then name it here.
