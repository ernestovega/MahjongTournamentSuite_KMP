import assert from "node:assert/strict";
import { randomUUID } from "node:crypto";
import { afterEach, describe, it, mock } from "node:test";

import { db, storage } from "../firebase";
import { saveProfileFood } from "./registrationsFood";
import { deleteEmaRequestPhoto, deleteNoEmaData } from "./registrationsNoEma";

const tag = randomUUID().replace(/-/g, "").slice(0, 10);

/** The cleanups of a registration never stop the step that runs them: a failure is only logged. */
describe("the cleanups of a registration", () => {
  afterEach(() => mock.restoreAll());

  it("keep no food for an account that is gone or for a registration without one", async () => {
    await saveProfileFood(null, "Vegan");
    await saveProfileFood(`gone-${tag}`, "Vegan");
    assert.equal((await db.doc(`users/gone-${tag}`).get()).exists, false);
  });

  it("let other errors of the profile through", async () => {
    mock.method(db, "doc", () => ({ update: async () => { throw Object.assign(new Error("down"), { code: 14 }); } }));
    await assert.rejects(saveProfileFood(`any-${tag}`, "Vegan"), /down/);
  });

  it("go on when the old food or the photo of a registration without an EMA number cannot be deleted", async () => {
    const errors = mock.method(console, "error", () => undefined);
    mock.method(storage, "deleteFiles", async () => { throw new Error("storage down"); });
    mock.method(db, "doc", () => ({ delete: async () => { throw new Error("firestore down"); } }));
    await deleteNoEmaData(`t-${tag}`, `noema-${tag}`);
    assert.equal(errors.mock.callCount(), 2);
  });

  it("leave the registrations with an EMA number alone", async () => {
    const deletes = mock.method(storage, "deleteFiles", async () => undefined);
    await deleteNoEmaData(`t-${tag}`, "10990001");
    await deleteEmaRequestPhoto(`t-${tag}`, "10990001");
    assert.equal(deletes.mock.callCount(), 0);
  });
});
