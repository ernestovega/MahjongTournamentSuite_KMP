import assert from "node:assert/strict";
import { describe, it } from "node:test";

import { HttpError } from "../api/httpError";
import {
  assertChangesOpen,
  isLocked,
  MAX_EXTRA_FIELDS,
  newFields,
  parseCurrency,
  parseExtraAnswers,
  parseExtraFields,
  parseFee,
  parseFeeIncludes,
  MAX_FEE_INCLUDES,
  readFeeIncludes,
  readExtraAnswers,
  readExtraFields,
  totalCents,
  visibleFields,
  type ExtraField,
} from "./registrationExtras";

/** The example of the owner: lunch that lowers the fee, a dinner, its menu and a free text. */
function form(): ExtraField[] {
  return parseExtraFields([
    { id: "lunch", type: "YES_NO", title: "Lunch on Saturday and Sunday", options: [{ id: "no", priceCents: -1500 }], defaultOptionIds: ["yes"], changeUntil: "2027-04-20" },
    { id: "dinner", type: "YES_NO", title: "Gala dinner", description: "At 21:30", options: [{ id: "yes", priceCents: 3500 }] },
    { id: "menu", type: "ONE", title: "Menu", required: true, dependsOn: "dinner", options: [{ id: "meat", label: "Meat" }, { id: "fish", label: "Fish" }] },
    { id: "days", type: "MANY", title: "Days", options: [{ id: "sat", label: "Sat", priceCents: 500 }, { id: "sun", label: "Sun", priceCents: 500 }] },
    { id: "arrival", type: "TEXT", title: "  When   do you arrive? " },
  ]);
}

function code(error: unknown): string | undefined {
  return ((error as HttpError).details as { code?: string } | undefined)?.code;
}

describe("extra options of the registrations", () => {
  it("reads the fee and the currency", () => {
    assert.equal(parseFee(null), null);
    assert.equal(parseFee(""), null);
    assert.equal(parseFee(6000), 6000);
    assert.equal(parseFee("0"), 0);
    for (const bad of [-1, 1.5, "abc", 10_000_001]) assert.throws(() => parseFee(bad), (error) => code(error) === "INVALID_FEE", String(bad));
    assert.equal(parseCurrency(undefined), "EUR");
    assert.equal(parseCurrency(" gbp "), "GBP");
    assert.throws(() => parseCurrency("euro"), (error) => code(error) === "INVALID_CURRENCY");
  });

  it("checks the fields of the organizer", () => {
    const fields = form();
    assert.deepEqual(fields.map((field) => field.id), ["lunch", "dinner", "menu", "days", "arrival"]);
    assert.deepEqual(fields[0].options, [{ id: "yes", label: "", priceCents: 0 }, { id: "no", label: "", priceCents: -1500 }]);
    assert.deepEqual(fields[0].defaultOptionIds, ["yes"]);
    assert.equal(fields[2].dependsOn, "dinner");
    assert.equal(fields[2].required, true);
    assert.equal(fields[4].title, "When do you arrive?");
    assert.deepEqual(fields[4].options, []);
    assert.deepEqual(parseExtraFields(null), []);
  });

  it("gives new ids to fields and options without a valid one", () => {
    const [field] = parseExtraFields([{ id: "Bad Id!", type: "ONE", title: "Shirt", options: [{ label: "S" }, { id: "m", label: "M" }, { id: "m", label: "L" }], defaultOptionIds: ["m", "x"] }]);
    assert.match(field.id, /^[a-z0-9]{12}$/);
    assert.equal(field.options[1].id, "m");
    assert.notEqual(field.options[2].id, "m");
    assert.deepEqual(field.defaultOptionIds, ["m"]);
    const twice = parseExtraFields([{ id: "a", type: "TEXT", title: "A" }, { id: "a", type: "TEXT", title: "B" }]);
    assert.notEqual(twice[1].id, "a");
  });

  it("refuses broken fields", () => {
    const bad: unknown[] = [
      "not a list",
      [{ type: "COLOR", title: "X" }],
      [{ type: "TEXT", title: "" }],
      [{ type: "TEXT", title: "x".repeat(81) }],
      [{ type: "TEXT", title: "X", description: "x".repeat(301) }],
      [{ type: "ONE", title: "X", options: [{ label: "only one" }] }],
      [{ type: "ONE", title: "X", options: [{ label: "" }, { label: "B" }] }],
      [{ type: "ONE", title: "X", options: [{ label: "A", priceCents: 1.5 }, { label: "B" }] }],
      [{ type: "YES_NO", title: "X", options: [{ id: "yes", priceCents: 99_999_999 }] }],
      [{ type: "TEXT", title: "X", changeUntil: "20 April" }],
      [{ type: "TEXT", title: "X", dependsOn: "later" }, { id: "later", type: "YES_NO", title: "Y" }],
      [{ id: "t", type: "TEXT", title: "T" }, { type: "TEXT", title: "X", dependsOn: "t" }],
      Array.from({ length: MAX_EXTRA_FIELDS + 1 }, () => ({ type: "TEXT", title: "X" })),
    ];
    for (const value of bad) assert.throws(() => parseExtraFields(value), (error) => code(error) === "INVALID_EXTRAS", JSON.stringify(value).slice(0, 60));
  });

  it("reads stored fields and leaves the broken ones out", () => {
    assert.deepEqual(readExtraFields("nothing"), []);
    const read = readExtraFields([{ id: "a", type: "TEXT", title: "A" }, { type: "TEXT" }, { id: "b", type: "TEXT", title: "B", dependsOn: "a" }]);
    assert.deepEqual(read.map((field) => field.id), ["a"]);
  });

  it("hides the fields that depend on a no", () => {
    const fields = form();
    assert.deepEqual(visibleFields(fields, {}).map((field) => field.id), ["lunch", "dinner", "days", "arrival"]);
    assert.deepEqual(visibleFields(fields, { dinner: { optionIds: ["no"], text: "" } }).map((field) => field.id), ["lunch", "dinner", "days", "arrival"]);
    assert.deepEqual(visibleFields(fields, { dinner: { optionIds: ["yes"], text: "" } }).map((field) => field.id), ["lunch", "dinner", "menu", "days", "arrival"]);
  });

  it("checks the answers of a person", () => {
    const fields = form();
    const answers = parseExtraAnswers(fields, {
      lunch: { optionIds: ["no"] },
      dinner: { optionIds: ["yes"] },
      menu: { optionIds: ["fish"] },
      days: { optionIds: ["sat", "sun", "sat"] },
      arrival: { text: "  19:00 ", optionIds: [] },
    }, true);
    assert.deepEqual(answers, {
      lunch: { optionIds: ["no"], text: "" },
      dinner: { optionIds: ["yes"], text: "" },
      menu: { optionIds: ["fish"], text: "" },
      days: { optionIds: ["sat", "sun"], text: "" },
      arrival: { optionIds: [], text: "19:00" },
    });
    // The menu of a person who does not go to the dinner goes away.
    assert.deepEqual(parseExtraAnswers(fields, { dinner: { optionIds: ["no"] }, menu: { optionIds: ["fish"] } }, true), { dinner: { optionIds: ["no"], text: "" } });
    assert.deepEqual(parseExtraAnswers(fields, undefined, true), {});
    assert.deepEqual(parseExtraAnswers(fields, { arrival: { text: " " } }, false), {});
  });

  it("asks for the required answers only of the person", () => {
    const fields = form();
    assert.throws(() => parseExtraAnswers(fields, { dinner: { optionIds: ["yes"] } }, true), (error) => code(error) === "EXTRAS_REQUIRED");
    assert.deepEqual(parseExtraAnswers(fields, { dinner: { optionIds: ["yes"] } }, false), { dinner: { optionIds: ["yes"], text: "" } });
  });

  it("refuses answers of another form", () => {
    const fields = form();
    assert.throws(() => parseExtraAnswers(fields, "yes", true), (error) => code(error) === "INVALID_EXTRAS");
    assert.throws(() => parseExtraAnswers(fields, { gone: { optionIds: ["yes"] } }, true), (error) => code(error) === "EXTRAS_CHANGED");
    assert.throws(() => parseExtraAnswers(fields, { lunch: { optionIds: ["maybe"] } }, true), (error) => code(error) === "EXTRAS_CHANGED");
    assert.throws(() => parseExtraAnswers(fields, { lunch: { optionIds: ["yes", "no"] } }, true), (error) => code(error) === "INVALID_EXTRAS");
    assert.throws(() => parseExtraAnswers(fields, { arrival: { text: "x".repeat(301) } }, true), (error) => code(error) === "INVALID_EXTRAS");
  });

  it("reads stored answers against the fields of today", () => {
    const fields = form();
    assert.deepEqual(readExtraAnswers(fields, null), {});
    assert.deepEqual(readExtraAnswers(fields, {
      lunch: { optionIds: ["yes", "no"] }, gone: { optionIds: ["yes"] }, days: { optionIds: ["sat", "x", "sat"] }, arrival: { text: 7 }, dinner: "yes",
    }), {
      lunch: { optionIds: ["yes"], text: "" }, days: { optionIds: ["sat"], text: "" }, arrival: { optionIds: [], text: "7" },
    });
  });

  it("adds the prices of the marked options to the fee", () => {
    const fields = form();
    assert.equal(totalCents(null, fields, {}), null);
    assert.equal(totalCents(6000, fields, {}), 6000);
    assert.equal(totalCents(6000, fields, { lunch: { optionIds: ["no"], text: "" } }), 4500);
    assert.equal(totalCents(6000, fields, { lunch: { optionIds: ["yes"], text: "" }, dinner: { optionIds: ["yes"], text: "" }, days: { optionIds: ["sat", "sun"], text: "" } }), 10500);
    assert.equal(totalCents(null, fields, { dinner: { optionIds: ["yes"], text: "" } }), 3500);
  });

  it("closes the changes of the person on the last day of each option and when the tournament starts", () => {
    const [lunch, dinner] = form();
    assert.equal(isLocked(lunch, "2027-04-20", "2027-05-01"), false);
    assert.equal(isLocked(lunch, "2027-04-21", "2027-05-01"), true);
    assert.equal(isLocked(dinner, "2027-04-30", "2027-05-01"), false);
    assert.equal(isLocked(dinner, "2027-05-01", "2027-05-01"), true);
    assert.equal(isLocked(dinner, "2030-01-01", null), false);
  });

  it("refuses only the changes of a closed option", () => {
    const fields = form();
    const before = { lunch: { optionIds: ["yes"], text: "" } };
    assert.doesNotThrow(() => assertChangesOpen(fields, before, { ...before, dinner: { optionIds: ["yes"], text: "" } }, "2027-04-25", "2027-05-01"));
    assert.throws(() => assertChangesOpen(fields, before, { lunch: { optionIds: ["no"], text: "" } }, "2027-04-25", "2027-05-01"),
      (error) => code(error) === "EXTRAS_LOCKED");
    assert.throws(() => assertChangesOpen(fields, before, {}, "2027-04-25", "2027-05-01"), (error) => code(error) === "EXTRAS_LOCKED");
    assert.doesNotThrow(() => assertChangesOpen(fields, before, before, "2027-06-01", "2027-05-01"));
  });

  it("finds the new fields", () => {
    const fields = form();
    assert.deepEqual(newFields(fields.slice(0, 2), fields).map((field) => field.id), ["menu", "days", "arrival"]);
    assert.deepEqual(newFields(fields, fields.slice(0, 1)), []);
  });
});

describe("what the fee includes", () => {
  it("keeps the written lines, without empty ones, and refuses a list that is too long", () => {
    assert.deepEqual(parseFeeIncludes(undefined), []);
    assert.deepEqual(parseFeeIncludes(["  Lunch on  Saturday ", "", "Coffee breaks"]), ["Lunch on Saturday", "Coffee breaks"]);
    assert.throws(() => parseFeeIncludes("Lunch"), (error: HttpError) => error.status === 400);
    assert.throws(() => parseFeeIncludes(Array.from({ length: MAX_FEE_INCLUDES + 1 }, (_, i) => `Line ${i}`)), (error: HttpError) => error.status === 400);
    assert.throws(() => parseFeeIncludes(["x".repeat(81)]), (error: HttpError) => error.status === 400);
  });

  it("reads stored lines and never throws", () => {
    assert.deepEqual(readFeeIncludes(null), []);
    assert.deepEqual(readFeeIncludes([" Trophies ", 7, ""]), ["Trophies", "7"]);
    assert.equal(readFeeIncludes(["y".repeat(200)])[0].length, 80);
    assert.equal(readFeeIncludes(Array.from({ length: 20 }, (_, i) => `L${i}`)).length, MAX_FEE_INCLUDES);
  });
});
