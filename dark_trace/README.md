# DarkTrace – Password Breach & Risk Analyzer

Checks a password against the RockYou leak (stored in MySQL), estimates its strength,
and gives a risk score. Java Swing + JDBC. Everything runs locally; nothing is sent anywhere.

## Setup

1. **Requirements:** JDK 17+ and MySQL 8.0+.
2. **Create the database** (edit the app-user password inside the file first):
   `mysql -u root -p < sql/schema.sql`
3. **Configure credentials:** copy `db.properties.example` to `db.properties` and fill in
   `db.user` / `db.password` (or use the `DARKTRACE_DB_USER` / `DARKTRACE_DB_PASSWORD`
   environment variables). `db.properties` is git-ignored.
4. **Import the wordlist:** put `rockyou.txt` in `wordlist/`, then run the importer with an
   account that may INSERT / CREATE INDEX (e.g. root):

   ```
   export DARKTRACE_IMPORT_USER=root DARKTRACE_IMPORT_PASSWORD=...   # Windows: set ...
   ./darktrace.sh import            # Windows: darktrace.bat import
   ```
   About 14M rows; a few minutes. Use `--force` to wipe and re-import.
5. **Run:** `./darktrace.sh run` (Windows: `darktrace.bat run`).

In IntelliJ: open the folder, mark `src` as Sources and `resources` as Resources (the
included `.iml` already does), and run `DarkTrace`.

### Already imported with the old version?
Either re-import with `--force` (cleanest), or run `sql/migrate_existing_table.sql` to make
matching case-sensitive and add the lookup index.

## How the score works
- Exact match in the list: big penalty, more if it ranks in the top 1M (rank = line number in rockyou).
- Small variations of a very common password (`P@ssw0rd2024!` → `password`) are flagged too.
- Strength is estimated from length × character pool, discounted for repeats/sequences,
  and capped at WEAK if the password is known.

## Known limits
- RockYou is a 2009 leak: "not found" does **not** mean a password is safe.
- Passwords are compared in plaintext against a local database. Fine for a local tool; a
  public service should use hash-prefix (k-anonymity) lookups like Have I Been Pwned.
