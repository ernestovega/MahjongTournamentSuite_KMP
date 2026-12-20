import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import { describe, it } from "node:test";

import { readSpreadsheetRecords } from "./playerImport";
import { normalizeFormEmaId, parseCsv, parseFormTime, readFormRows, slashDatesMonthFirst, withoutFormulaGuard } from "./registrationImport";

const FORM = [
  "Marca temporal,Dirección de correo electrónico,First name,Last name,EMA number,Country,Team,Food restrictions",
  "15/09/2026 18:28:56,Ana@Example.com,Ana,García,10990039,Spain,,no",
  "15/09/2026 19:03:05,cris@example.com,Cris,\"Horcajo, Jerez\",10990133.0,Spain,#masti,Seafood and mollusks",
  "26/09/2026 12:37:34,hector@example.com,Héctor,Escaso,4290023,France ,TBD,Ninguna",
  "27/09/2026 10:00:00,not-an-email,Bad,Row,ABC,Italy,?,",
  "28/09/2026 10:00:00,ana@example.com,Ana,Twice,10990039,Spain,,",
].join("\r\n");

describe("import of the old Google Form", () => {
  it("splits CSV with quotes, commas inside quotes and semicolons", () => {
    assert.deepEqual(parseCsv("a,\"b, c\",\"d \"\"e\"\"\"\n1,2,3\n"), [["a", "b, c", "d \"e\""], ["1", "2", "3"]]);
    assert.deepEqual(parseCsv("﻿a;b\r\n1;2"), [["a", "b"], ["1", "2"]]);
    assert.deepEqual(parseCsv("a,b\n\n1,2\n"), [["a", "b"], ["1", "2"]]);
  });

  it("gives EMA numbers 8 digits, also when the sheet made them decimals", () => {
    assert.equal(normalizeFormEmaId("10990039.0"), "10990039");
    assert.equal(normalizeFormEmaId(" 4290023 "), "04290023");
    assert.equal(normalizeFormEmaId("ABC"), "ABC");
  });

  it("reads the times of Google Sheets and ISO times", () => {
    assert.equal(parseFormTime("15/09/2026 18:28:56"), Date.UTC(2026, 8, 15, 18, 28, 56));
    assert.equal(parseFormTime("2026-09-15 18:28:56"), Date.UTC(2026, 8, 15, 18, 28, 56));
    assert.equal(parseFormTime("nonsense"), null);
  });

  it("reads the month first when the dates of the column say so, as a sheet in English exports them", () => {
    assert.equal(slashDatesMonthFirst(["9/5/2026 10:00:00", "9/15/2026 18:28:56"]), true);
    assert.equal(slashDatesMonthFirst(["9/5/2026 10:00:00", "15/9/2026 18:28:56", "9/15/2026"]), false);
    assert.equal(slashDatesMonthFirst(["9/5/2026", "", "2026-09-15 18:28:56"]), false);
    assert.equal(parseFormTime("9/15/2026 18:28:56", true), Date.UTC(2026, 8, 15, 18, 28, 56));
    const rows = readFormRows([
      "Timestamp,Email,EMA number",
      "9/15/2026 18:28:56,a@example.test,10990039",
      "10/2/2026 9:00:00,b@example.test,10990133",
      "9/5/2026 12:00:00,c@example.test,04290023",
    ].join("\n"));
    assert.deepEqual(rows.map((row) => row.registeredAt), [Date.UTC(2026, 8, 15, 18, 28, 56), Date.UTC(2026, 9, 2, 9), Date.UTC(2026, 8, 5, 12)]);
  });

  it("reads every row, cleans the values and lists the problems", () => {
    const rows = readFormRows(FORM);
    assert.equal(rows.length, 5);
    assert.deepEqual(rows.map((row) => row.emaId), ["10990039", "10990133", "04290023", "ABC", "10990039"]);
    assert.equal(rows[0].email, "ana@example.com");
    assert.equal(rows[0].foodRestrictions, "");
    assert.equal(rows[1].lastName, "Horcajo, Jerez");
    assert.equal(rows[1].team, "#masti");
    assert.equal(rows[1].foodRestrictions, "Seafood and mollusks");
    assert.equal(rows[2].team, null);
    assert.equal(rows[2].foodRestrictions, "");
    assert.deepEqual(rows[3].problems, ["INVALID_EMA", "INVALID_EMAIL"]);
    assert.deepEqual(rows[4].problems, ["DUPLICATE_EMA"]);
    assert.equal(rows[0].line, 2);
    assert.equal(rows[0].registeredAt, Date.UTC(2026, 8, 15, 18, 28, 56));
  });

  it("takes off the apostrophe that the export puts before a cell that starts like a formula", () => {
    assert.equal(withoutFormulaGuard("'=HYPERLINK(1)"), "=HYPERLINK(1)");
    assert.equal(withoutFormulaGuard("'-no gluten"), "-no gluten");
    assert.equal(withoutFormulaGuard("'Neill"), "'Neill");
    assert.equal(withoutFormulaGuard("O'Neill"), "O'Neill");
    const rows = readFormRows("EMA number,First name,Food restrictions\n10990039,'+Ana,'-no gluten");
    assert.equal(rows[0].firstName, "+Ana");
    assert.equal(rows[0].foodRestrictions, "-no gluten");
  });

  it("needs the EMA column and at least one answer", () => {
    assert.throws(() => readFormRows("Name,Email\nA,a@b.c"), /EMA/);
    assert.throws(() => readFormRows("EMA number"), /no answers/);
  });

  it("reads the CSV that the admin app exports, the example of the import", async () => {
    // The admin app writes this file (RegistrationsCsvTest): the export must always go back in.
    const buffer = readFileSync(resolve(__dirname, "../../../../testdata/registrations-export.csv"));
    const rows = readFormRows(await readSpreadsheetRecords("registrations.csv", buffer));
    assert.deepEqual(rows.map((row) => row.emaId), ["04010001", "04010002", "04010003", "04010004"]);
    assert.deepEqual(rows.map((row) => row.problems), [[], [], [], []]);
    assert.equal(rows[0].registeredAt, Date.UTC(2099, 0, 1, 10, 0, 0));
    assert.equal(rows[0].email, "lucia@example.test");
    assert.equal(rows[0].firstName, "Lucía");
    assert.equal(rows[0].lastName, "Martín");
    assert.equal(rows[0].team, "Red Dragons");
    assert.equal(rows[2].foodRestrictions, "Vegetarian, no \"spicy\" food");
    assert.equal(rows[3].firstName, "Somebody Else");
    assert.equal(rows[3].team, null);
  });

  it("cuts food restrictions that are too long instead of refusing the row", () => {
    const rows = readFormRows([FORM.split("\r\n")[0], `15/09/2026 18:28:56,ana@example.com,Ana,García,10990039,Spain,,${"x".repeat(400)}`].join("\r\n"));
    assert.equal(rows[0].foodRestrictions.length, 300);
  });

  it("reads form times without seconds or without a time, refuses too many rows and reads short rows", () => {
    assert.equal(parseFormTime("15/09/2026"), Date.UTC(2026, 8, 15));
    assert.equal(parseFormTime("15/09/2026 18:28"), Date.UTC(2026, 8, 15, 18, 28));
    assert.deepEqual(parseCsv(""), []);
    const many = [["EMA"], ...Array.from({ length: 501 }, (_, index) => [String(10_000_000 + index)])];
    assert.throws(() => readFormRows(many), /At most 500 rows/);
    const rows = readFormRows([["Email", "Nombre", "EMA"], ["ana@example.test", "", "04290023"], ["solo"]]);
    assert.deepEqual(rows.map((row) => row.emaId), ["04290023", ""]);
  });
});
