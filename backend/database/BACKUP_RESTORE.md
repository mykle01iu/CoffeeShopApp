# MySQL Backup and Restore Guide

This guide covers the MySQL 8 database `coffee_shop` used by the CoffeeShopApp backend. It documents commands only; it does not run them. Confirm the target server and database with the database owner before every operation.

## Accounts and access

- The application connects as `coffee_app` (see `src/main/resources/application.properties`). Its password is supplied through `DB_PASSWORD`. The repository does not establish which MySQL grants this account has; do not assume it can create a dump or restore one.
- Use a separately managed backup account for dumps and a restore/DBA account for restore testing. Grant only the privileges required by your MySQL version, enabled objects (tables, views, triggers, routines, events), and chosen dump options. Confirm grants with the DBA before running commands.
- Commands below use `--password` without a value. The MySQL client prompts interactively. Never place a password in a command, script, URL, or shell history. For unattended operations, use an approved secret manager or a protected MySQL option file with restrictive permissions, following organizational policy.

## Create a backup

Run from the repository root in Git Bash or another Bash-compatible shell. Store backups outside Git where possible. The repository backup directory is ignored as an additional safeguard.

```bash
mkdir -p backend/database/backups
chmod 700 backend/database/backups

backup_file="backend/database/backups/coffee_shop_$(date +%Y%m%d_%H%M%S).sql"
mysqldump \
  --host=localhost \
  --port=3306 \
  --user=backup_user \
  --password \
  --single-transaction \
  --routines \
  --events \
  --triggers \
  --hex-blob \
  --no-create-db \
  --result-file="$backup_file" \
  coffee_shop
```

Replace `backup_user` with the separately provisioned account name. `--single-transaction` gives a consistent snapshot for InnoDB tables; it does not guarantee a consistent snapshot for non-transactional tables, and concurrent schema changes can affect a dump. Confirm table engines and coordinate a maintenance window if necessary. The command intentionally omits `--databases`, so the dump is intended to be restored into an explicitly selected database rather than creating `coffee_shop` as part of the dump.

Check the command exit status immediately. A zero exit status is necessary but does not prove the backup is restorable.

```bash
echo $?
test -s "$backup_file" && ls -lh "$backup_file"
sha256sum "$backup_file"
```

Keep the checksum with the backup in a separately protected location. A checksum detects accidental changes; it does not replace a restore test. Do not print or upload dump contents as a routine check because rows may contain personal or business data.

## Test restore into a separate database

Use an isolated MySQL 8 test server when possible. Have a DBA provision a **new, empty** database named `coffee_shop_restore_test`, with a character set and collation compatible with the source. Confirm the selected server and database name before proceeding. Do not use `coffee_shop` as the restore target.

Restore from the repository root in Git Bash. Use a restore account with the necessary create/insert/index/alter privileges and any required routine, trigger, or event privileges. The `<` input redirection is shell syntax; the MySQL client will prompt for the password.

```bash
mysql \
  --host=localhost \
  --port=3306 \
  --user=restore_user \
  --password \
  coffee_shop_restore_test \
  < backend/database/backups/coffee_shop_YYYYMMDD_HHMMSS.sql
```

Replace the example filename with the backup being tested. If restore reports errors, stop and investigate; do not retry against the live database. After restore, inspect the test database and compare expected tables and row counts with the source backup metadata, without exposing row contents:

```bash
mysql --host=localhost --port=3306 --user=restore_user --password \
  --database=coffee_shop_restore_test --execute="SHOW TABLES;"
```

Also test the application against the isolated restored database using a test configuration and test credentials. Never point the production application at the restore-test database or point restore commands at production. A restore is considered verified only after schema, representative row counts, and required application workflows have been checked in the isolated environment.

## Seed script safety

`CoffeeShopApp_seed_ngay5.sql` contains `USE coffee_shop` and inserts sample categories/products. It is not a backup or a restore script. **Do not run it on production.** Before any intentional development seed run, verify the MySQL host and selected database in that session, confirm it is an isolated development database, and review the script. The `USE` statement selects `coffee_shop` regardless of a database name supplied to the client, so choosing a different default database alone does not make this script safe for another target.

## Protect backup files

- Treat SQL dumps as sensitive: they may contain customer/user data and operational records even when they contain no credentials.
- Keep backups outside the repository where practical. If stored locally, restrict directory and file permissions to the backup operators; encrypt storage and transfer, and use managed encryption keys.
- Transfer only over approved encrypted channels. Do not attach dumps to tickets/chat or upload them to public/shared source control.
- Define retention and secure deletion rules. Keep copies in an access-controlled, separate failure domain and periodically test restore procedures.
- The ignore rules cover `backend/database/backups/` and common backup/dump filename patterns. They do not ignore the project's seed SQL. Ignore rules are not access control; verify `git status` before staging and never force-add a backup.

## Verify before a real operation

Before backup or restore, confirm with the DBA/operator:

1. The host, port, MySQL version, and intended source/target database; verify the target is not the live `coffee_shop` for restore tests.
2. The database engines, character set/collation, and whether views, routines, events, or triggers must be included.
3. That the dedicated account has the needed least-privilege grants; do not infer backup/restore privileges from `coffee_app`.
4. Available disk space, destination permissions, encryption, retention, and secure transfer/storage arrangements.
5. That a recent backup has passed an isolated restore test and that an operational recovery plan exists before any production recovery.
