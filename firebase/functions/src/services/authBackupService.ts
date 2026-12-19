import type { UserRecord } from "firebase-admin/auth";

import { auth, storage } from "../firebase";

/**
 * Weekly copy of the Firebase Auth accounts (Ernesto, 19-dic-2026). Firestore has its own weekly backup and point in
 * time recovery, but those do not cover Auth. The copy goes to backups/auth/ in the bucket of the project, which no
 * client can read (storage.rules), in the format of `firebase auth:export --format=json`, so `firebase auth:import`
 * restores it. The password hashes need the hash parameters of the console (Authentication > Users > Password hash
 * parameters) to be imported. Copies older than the Firestore backups (98 days) are removed. See docs/backups.md.
 */
export const AUTH_BACKUP_FOLDER = "backups/auth/";
export const AUTH_BACKUP_RETENTION_DAYS = 98;
const DAY_MS = 24 * 60 * 60 * 1000;

export interface AuthBackupResult {
  file: string;
  accounts: number;
  removed: string[];
}

/** One account as `firebase auth:export` writes it. */
export function exportedAccount(user: UserRecord) {
  return {
    localId: user.uid,
    email: user.email,
    emailVerified: user.emailVerified,
    passwordHash: user.passwordHash,
    salt: user.passwordSalt,
    displayName: user.displayName,
    photoUrl: user.photoURL,
    phoneNumber: user.phoneNumber,
    disabled: user.disabled,
    customAttributes: user.customClaims === undefined ? undefined : JSON.stringify(user.customClaims),
    createdAt: Date.parse(user.metadata.creationTime),
    lastSignedInAt: user.metadata.lastSignInTime ? Date.parse(user.metadata.lastSignInTime) : undefined,
    providerUserInfo: user.providerData.map((provider) => ({
      providerId: provider.providerId,
      rawId: provider.uid,
      email: provider.email,
      displayName: provider.displayName,
      photoUrl: provider.photoURL,
    })),
  };
}

export async function backupAuthUsers(now: Date): Promise<AuthBackupResult> {
  const users: ReturnType<typeof exportedAccount>[] = [];
  let pageToken: string | undefined;
  do {
    const page = await auth.listUsers(1000, pageToken);
    users.push(...page.users.map(exportedAccount));
    pageToken = page.pageToken;
  } while (pageToken);

  const file = `${AUTH_BACKUP_FOLDER}auth-users-${now.toISOString().replace(/[:.]/g, "-")}.json`;
  await storage.file(file).save(JSON.stringify({ users }), { contentType: "application/json", resumable: false });

  const oldest = now.getTime() - AUTH_BACKUP_RETENTION_DAYS * DAY_MS;
  const [files] = await storage.getFiles({ prefix: AUTH_BACKUP_FOLDER });
  const old = files.filter((stored) => Date.parse(String(stored.metadata.timeCreated)) < oldest);
  await Promise.all(old.map((stored) => stored.delete()));
  return { file, accounts: users.length, removed: old.map((stored) => stored.name) };
}
