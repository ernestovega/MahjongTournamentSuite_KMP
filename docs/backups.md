# Backups of production

What protects the data of production (`mahjong-tournament-suite`) and how to restore it. Checked on 2026-12-19.

| Data | Protection | Kept | Set up |
| --- | --- | --- | --- |
| Firestore `(default)` | Scheduled backup, every Sunday | 98 days | By hand in Google Cloud (2026-09-17), not in this repository |
| Firestore `(default)` | Point in time recovery (PITR) | 7 days, any minute | By hand in Google Cloud |
| Firestore `(default)` | Delete protection: the database cannot be deleted | — | 2026-12-19, by hand |
| Auth accounts | `authWeeklyBackup` (Cloud Function), every Sunday at 05:00 in Madrid | 98 days | `src/services/authBackupService.ts` |
| Storage (photos, logos, backups) | Soft delete of the bucket: a deleted or replaced file can be brought back | 30 days | By hand (command below) |

Check the Firestore settings (read only):

```bash
gcloud firestore backups schedules list --database='(default)' --project=mahjong-tournament-suite
gcloud firestore databases describe --database='(default)' --project=mahjong-tournament-suite \
  --format="value(pointInTimeRecoveryEnablement,deleteProtectionState)"
gcloud storage buckets describe gs://mahjong-tournament-suite.firebasestorage.app --format="value(soft_delete_policy)"
```

Turn on the soft delete of the bucket (once):

```bash
gcloud storage buckets update gs://mahjong-tournament-suite.firebasestorage.app --soft-delete-duration=30d
```

## Auth accounts

`authWeeklyBackup` writes every account to `backups/auth/auth-users-<time>.json` in the bucket of the project, in the
format of `firebase auth:export --format=json`, and removes the copies older than 98 days. No client can read the bucket
(`storage.rules`). It runs in `europe-west1` because Cloud Scheduler does not exist in `europe-southwest1`. Staging has
it too. To run it now: Google Cloud > Cloud Scheduler > the job of `authWeeklyBackup` > Force run.

Restore: download the file and import it with the hash parameters of the console (Authentication > Users > ⋮ >
Password hash parameters), so the passwords keep working:

```bash
gcloud storage cp gs://mahjong-tournament-suite.firebasestorage.app/backups/auth/auth-users-<time>.json users.json
npx firebase auth:import users.json --project=mahjong-tournament-suite --hash-algo=SCRYPT \
  --hash-key=<base64_signer_key> --salt-separator=<base64_salt_separator> --rounds=<rounds> --mem-cost=<mem_cost>
```

## Firestore

- A mistake of the last 7 days (a deleted tournament, wrong hands): read the documents as they were at a minute with
  PITR (`gcloud firestore export --snapshot-time=<time>` to a bucket in the EU, then import what is needed), or clone the
  database at that minute (`gcloud firestore databases clone`).
- Older: restore a weekly backup to a new database (`gcloud firestore databases restore --source-backup=...
  --destination-database=<new>`), then copy what is needed.

Firestore (eur3) exports only to a bucket in the EU, not to the bucket of the project (europe-southwest1).

## Copies before a script changes data

`cleanup:test-data` and `rebuildRealTournaments` save the tournaments they change (and the accounts) in `backups/` of the
bucket first. The cleanup of staging (`staging.yml`) also exports the whole Firestore database to
`gs://mts---staging-backups`.
