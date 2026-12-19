import assert from "node:assert/strict";
import { before, describe, it, mock } from "node:test";

import { auth, storage } from "../firebase";
import { requireEmulator } from "../testing/firestoreFixtures";
import { AUTH_BACKUP_FOLDER, backupAuthUsers } from "./authBackupService";

const DAY_MS = 24 * 60 * 60 * 1000;

describe("weekly Auth backup", () => {
  before(async () => {
    requireEmulator();
    await auth.createUser({ uid: "backup-user-1", email: "backup1@example.com", password: "secret-1234", displayName: "Backup One" });
    await auth.createUser({ uid: "backup-user-2", email: "backup2@example.com" });
    await auth.setCustomUserClaims("backup-user-2", { role: "editor" });
  });

  it("saves every account in the format of firebase auth:export", async () => {
    const result = await backupAuthUsers(new Date("2026-12-20T04:00:00Z"));
    assert.equal(result.file, `${AUTH_BACKUP_FOLDER}auth-users-2026-12-20T04-00-00-000Z.json`);
    const [content] = await storage.file(result.file).download();
    const users = JSON.parse(content.toString("utf8")).users as Record<string, unknown>[];
    assert.equal(users.length, result.accounts);
    const one = users.find((user) => user.localId === "backup-user-1");
    assert.equal(one?.email, "backup1@example.com");
    assert.equal(one?.displayName, "Backup One");
    assert.equal(typeof one?.createdAt, "number");
    assert.deepEqual((one?.providerUserInfo as { providerId: string }[]).map((provider) => provider.providerId), ["password"]);
    const two = users.find((user) => user.localId === "backup-user-2");
    assert.equal(two?.customAttributes, JSON.stringify({ role: "editor" }));
  });

  it("reads Auth page by page", async () => {
    const real = auth.listUsers.bind(auth);
    const tokens: (string | undefined)[] = [];
    mock.method(auth, "listUsers", async (max?: number, token?: string) => {
      tokens.push(token);
      const page = await real(1, token);
      return tokens.length >= 2 ? { users: page.users } : page;
    });
    try {
      const result = await backupAuthUsers(new Date("2026-12-21T04:00:00Z"));
      assert.equal(tokens.length, 2);
      assert.equal(tokens[0], undefined);
      assert.equal(result.accounts, 2);
    } finally {
      mock.restoreAll();
    }
  });

  it("removes the copies older than 98 days and keeps the rest", async () => {
    const now = Date.now();
    const created: Record<string, number> = {
      [`${AUTH_BACKUP_FOLDER}auth-users-old.json`]: now - 99 * DAY_MS,
      [`${AUTH_BACKUP_FOLDER}auth-users-recent.json`]: now - 97 * DAY_MS,
    };
    for (const name of Object.keys(created)) await storage.file(name).save("{}", { resumable: false });
    const realGetFiles = storage.getFiles.bind(storage);
    mock.method(storage, "getFiles", async (query: { prefix: string }) => {
      const [files] = await realGetFiles(query);
      for (const file of files) {
        const time = created[file.name];
        if (time !== undefined) file.metadata.timeCreated = new Date(time).toISOString();
      }
      return [files];
    });
    try {
      const result = await backupAuthUsers(new Date(now));
      assert.deepEqual(result.removed, [`${AUTH_BACKUP_FOLDER}auth-users-old.json`]);
      const [oldExists] = await storage.file(`${AUTH_BACKUP_FOLDER}auth-users-old.json`).exists();
      const [recentExists] = await storage.file(`${AUTH_BACKUP_FOLDER}auth-users-recent.json`).exists();
      assert.equal(oldExists, false);
      assert.equal(recentExists, true);
    } finally {
      mock.restoreAll();
    }
  });
});
