# Access Control Demo (Java + PostgreSQL)

A small console app that shows how a login and a permission check really work.
Users are stored with a salted PBKDF2 password hash, each user has a role, each role
has permissions, and every login attempt and access decision is written to an audit table.

Plain Java only: JDK 17 or newer, `javac`, `java`, and one jar file for the database driver.
No Maven, no Gradle, no Spring, no other libraries.

---

## What it does

1. Two demo users, `amina` (role `admin`) and `omar` (role `analyst`), log in with a username and password.
2. The app asks "can this user open `payroll_db`?" and answers from the user's role.
3. Every login attempt and every access decision is written to `audit_log` with a timestamp, then printed.

---

## What you need

- **JDK 17 or newer.** Check with `javac -version`.
- **PostgreSQL.** Any recent version (14, 15, 16, 17, 18 all fine). It needs to be running locally.
- **The PostgreSQL JDBC driver**, one jar file. That is the only dependency.

---

## Step 1: get the JDBC driver

The driver is the jar that lets Java talk to PostgreSQL.

- Download page: <https://jdbc.postgresql.org/download/>
  (pick the **JDBC 4.2** jar for your PostgreSQL version)
- Direct link to the exact file used while testing this project:
  <https://repo1.maven.org/maven2/org/postgresql/postgresql/42.7.5/postgresql-42.7.5.jar>

Put the jar in the `lib/` folder of this project, so you end up with:

```
lib/postgresql-42.7.5.jar
```

If you download a different version, just use its real file name in the commands below.

---

## Step 2: create the database and load the SQL

```bash
createdb -U postgres access_control
psql -U postgres -d access_control -f sql/schema.sql
psql -U postgres -d access_control -f sql/seed.sql
```

If `createdb` is not on your PATH, this works the same way:

```bash
psql -U postgres -c "CREATE DATABASE access_control;"
```

What the two SQL files do:

- `sql/schema.sql` creates the five tables. It drops them first, so you can re-run it while you experiment.
- `sql/seed.sql` inserts the two roles (`admin`, `analyst`), the two permissions (`payroll_db`, `reports_db`),
  and says which role gets which permission. It also re-runs safely.

The two demo users are **not** in the SQL files. The app creates them on its first run, because a password
must be hashed with a fresh random salt, and that hashing code lives in Java (`PasswordHasher`).

---

## Step 3: compile

Linux / macOS:

```bash
javac -cp lib/postgresql-42.7.5.jar -d out src/accesscontrol/*.java
```

Windows (cmd or PowerShell):

```bat
javac -cp "lib\postgresql-42.7.5.jar" -d out src\accesscontrol\*.java
```

`-d out` puts the compiled `.class` files in `out/`, mirroring the package name.
`-cp` tells the compiler where the driver jar is.

---

## Step 4: run

Linux / macOS:

```bash
java -cp out:lib/postgresql-42.7.5.jar accesscontrol.Main
```

Windows:

```bat
java -cp "out;lib\postgresql-42.7.5.jar" accesscontrol.Main
```

Note the separator: `:` on Linux/macOS, `;` on Windows.

### If your PostgreSQL login is not `postgres` / `postgres`

The app reads the connection details from environment variables and falls back to
`jdbc:postgresql://localhost:5432/access_control`, user `postgres`, password `postgres`.
Override them like this.

Linux / macOS:

```bash
export DB_USER=myuser
export DB_PASSWORD=mypassword
```

Windows (cmd):

```bat
set DB_USER=myuser
set DB_PASSWORD=mypassword
```

There is also `DB_URL`, if your database is not called `access_control` or is on another port:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/access_control
```

---

## What you should see

```
Connected to jdbc:postgresql://localhost:5432/access_control

Step 1 - create the demo users (skipped if they already exist)
  amina / amina-pass  role: admin
  omar  / omar-pass   role: analyst

Step 2 - log in
  login amina -> OK (role: admin)
  login amina -> DENIED (wrong username or password)
  login omar -> OK (role: analyst)

Step 3 - access checks
  amina asks for payroll_db -> ACCESS GRANTED
  omar asks for payroll_db -> ACCESS DENIED
  omar asks for reports_db -> ACCESS GRANTED

Step 4 - the audit log (newest first)
  when                user     action  detail                     result
  2026-12-08 16:40:29 omar     ACCESS  reports_db                 allowed
  2026-12-08 16:40:29 omar     ACCESS  payroll_db                 denied
  2026-12-08 16:40:29 amina    ACCESS  payroll_db                 allowed
  2026-12-08 16:40:29 omar     LOGIN   role analyst               allowed
  2026-12-08 16:40:29 amina    LOGIN   wrong username or password denied
  2026-12-08 16:40:29 amina    LOGIN   role admin                 allowed
```

Run it a second time and the two users are not created again, the new audit rows are added on top.

---

## The five tables

| Table | What it holds |
| --- | --- |
| `roles` | The kinds of user: `admin`, `analyst`. |
| `permissions` | The things a role may do. Here each one is named after a database: `payroll_db`, `reports_db`. |
| `role_permissions` | Which permission belongs to which role. This is the join table. |
| `users` | Username, `role_id`, and the password **hash** (never the password). |
| `audit_log` | One row per login attempt and per access decision: when, who, what, allowed or denied. |

A user never holds a permission directly. The path is always:

```
users.role_id -> roles.id -> role_permissions -> permissions.id
```

That is the whole idea of role based access control, in four columns.

---

## The classes, one by one

There are eight small classes. Read them in this order.

### `Main.java`
The demo script. Connects, creates the two users if they are missing, logs them in,
asks three access questions, prints the audit log. It has no logic of its own, it just
calls the other classes in order, which is why it reads top to bottom like a list of steps.

### `Db.java`
One method, `connect()`, that opens the JDBC connection to PostgreSQL.
It reads `DB_URL`, `DB_USER`, `DB_PASSWORD` from the environment and falls back to
the local defaults. Every other class is given this connection, none of them open their own.

### `PasswordHasher.java`
The security part, using only `javax.crypto`.

- `hash(password)` makes a random 16-byte salt, runs PBKDF2-HMAC-SHA256 over the password
  with that salt 120,000 times, and returns one string:
  `pbkdf2_sha256$120000$<salt>$<hash>` (salt and hash in Base64).
- `verify(password, stored)` splits that string, hashes the typed password with the same
  salt and the same number of rounds, and compares the two byte arrays with
  `MessageDigest.isEqual` (a constant-time compare).

The salt means two people with the same password get different hashes. The 120,000 rounds
mean guessing passwords is slow.

### `User.java`
A plain data holder: id, username, role id, role name. Nothing else.

### `UserRepository.java`
All the SQL for the `users` table.

- `createIfMissing(...)` inserts a user with a hashed password, unless the username exists.
  The role is looked up by name in the same `INSERT ... SELECT`.
- `findByUsername(...)` returns a `User`, or `null`.
- `findPasswordHash(...)` returns the stored hash string, or `null`.

All three use `PreparedStatement` with `?` placeholders, so user input is never pasted into SQL.

### `AuthService.java`
The login check, in about ten lines: get the stored hash, `PasswordHasher.verify(...)` it
against the typed password, and return the `User` on success or `null` on failure.
"Wrong username" and "wrong password" both return `null` on purpose, so the caller cannot
tell which one it was.

### `PermissionChecker.java`
The access decision: `canAccess(conn, user, "payroll_db")`.
It asks the database one question:

```sql
SELECT 1
FROM role_permissions rp
JOIN permissions p ON p.id = rp.permission_id
WHERE rp.role_id = ? AND p.name = ?
```

A row came back means the user's role has that permission, so the answer is `true`.

### `AuditLog.java`
The write side and the read side of `audit_log`.
`recordLogin(...)` and `recordAccess(...)` both go through one private `insert(...)`.
`printRecent(...)` reads the newest rows and prints them in columns.
Decisions are logged whether they were allowed or denied, so a "no" is still on the record.

---

## How a login works, in order

1. `Main` calls `AuthService.login(conn, "amina", "amina-pass")`.
2. `AuthService` asks `UserRepository.findPasswordHash` for the stored hash of `amina`.
3. `PasswordHasher.verify` hashes the typed password with the salt from that stored string.
4. If the two hashes match, `UserRepository.findByUsername` loads the user and their role.
5. `Main` writes the result to `audit_log`, then prints `OK` or `DENIED`.

## How the access check works, in order

1. `Main` calls `PermissionChecker.canAccess(conn, amina, "payroll_db")`.
2. `PermissionChecker` takes `amina.roleId` and looks for a permission called `payroll_db` on that role.
3. `amina` is an `admin`, and `admin` is linked to `payroll_db`, so a row comes back and the answer is `true`.
4. `omar` is an `analyst`, and `analyst` is only linked to `reports_db`, so for `payroll_db` no row comes back and the answer is `false`.
5. Either way `Main` writes the decision to `audit_log`.

---

## Things to try

- Add a third user: in `Main`, add `UserRepository.createIfMissing(conn, "sara", "sara-pass", "analyst");`.
- Give the analyst role the payroll permission, then run again and watch `omar` get in:
  ```sql
  INSERT INTO role_permissions (role_id, permission_id)
  SELECT r.id, p.id FROM roles r, permissions p
  WHERE r.name = 'analyst' AND p.name = 'payroll_db';
  ```
- Break a login on purpose: change `amina-pass` to something else in `Main` and see the `DENIED` row.
- Read the audit table straight from `psql`:
  ```sql
  SELECT * FROM audit_log ORDER BY id DESC LIMIT 10;
  ```
- Add a new permission called `hr_db` in `seed.sql`, and decide which role should get it.

---

## Scope, honestly

This is a teaching demo, not a production system. It uses one connection, prints to the console,
and assumes PostgreSQL is on your machine with a trusted local login. A real system would add
connection pooling, a lockout after repeated failures, TLS to the database, and a proper UI.
The parts worth learning from, and the parts that do not change, are the hashing in
`PasswordHasher` and the role to permission check in `PermissionChecker`.
