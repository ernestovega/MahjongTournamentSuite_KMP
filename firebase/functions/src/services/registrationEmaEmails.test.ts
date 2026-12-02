import assert from "node:assert/strict";
import { describe, it } from "node:test";

import { LANGUAGES } from "./i18n";
import {
  emaAssignedEmail,
  emaPendingParagraph,
  emaRequestEmail,
  organizationCloseReportEmail,
  organizationEmaSentEmail,
} from "./registrationEmaEmails";
import { closeReportDue } from "./registrationSettings";

describe("emails of a registration without an EMA number", () => {
  const link = "https://mts.example/registration?t=t1&k=abc";

  it("has every email in the eight languages, with the tournament, and escapes the html", () => {
    for (const language of LANGUAGES) {
      const emails = [
        emaRequestEmail(language, { tournament: "Open <X>", person: "Ana <R>", country: "ESP", email: "ana@x.test" }),
        emaAssignedEmail(language, { tournament: "Open <X>", person: "Ana", emaId: "10990001", link }),
        organizationCloseReportEmail(language, {
          tournament: "Open <X>", emaPending: [{ label: "Ana", email: "a@x.test" }], waiting: ["Bea (1)"], confirmed: 4, places: 4, link,
        }),
        organizationEmaSentEmail(language, { tournament: "Open <X>", person: "Ana", emaId: "10990001", registryName: "Ana Ruiz" }),
      ];
      for (const email of emails) {
        assert.ok(`${email.subject} ${email.text}`.includes("Open <X>"), `${language}: ${email.subject}`);
        assert.ok(!email.html.includes("<X>"), `${language}: html escapes`);
      }
      assert.ok(emails[1].text.includes(link), language);
      assert.ok(emails[1].subject.includes("10990001"), language);
      assert.ok(emails[0].text.includes("Ana <R>") && emails[0].text.includes("ana@x.test"), language);
      assert.ok(!emails[0].html.includes("<R>"), language);
      assert.ok(emaPendingParagraph(language, { closesOn: "2027-03-01" }).includes("2027-03-01"), language);
    }
  });

  it("asks the person for no private detail: it writes to its federation itself", () => {
    const request = emaRequestEmail("en", { tournament: "Open", person: "Ana", country: "", email: "" });
    assert.match(request.text, /Country: —\nEmail: —/);
    assert.doesNotMatch(request.text, /National ID|Address|Phone|Photo/);
    assert.match(request.text, /the person asks for it privately and writes the number in the registration/);
    const paragraph = emaPendingParagraph("en", { closesOn: null });
    assert.match(paragraph, /Write to your federation yourself, privately/);
    assert.doesNotMatch(paragraph, /\(/);
  });

  it("tells the organization at the close who has no number and who waits, or only the counts", () => {
    const report = organizationCloseReportEmail("en", {
      tournament: "Open",
      emaPending: [{ label: "Ana", email: "a@x.test" }, { label: "Bea", email: "" }],
      waiting: ["Carla (10990001)", "Dani (10990002)"],
      confirmed: 3,
      places: 4,
      link: "https://admin",
    });
    assert.match(report.subject, /Registrations of Open closed: decide before the draw/);
    assert.match(report.text, /Nobody is removed or moved in on their own for a missing EMA number/);
    assert.match(report.text, /• Ana · a@x\.test\n• Bea\n/);
    assert.match(report.text, /Waiting list, in order:\n1\. Carla \(10990001\)\n2\. Dani \(10990002\)/);
    assert.match(report.text, /Places taken: 3 of 4\./);
    assert.ok(report.text.includes("https://admin"));
    const bare = organizationCloseReportEmail("en", { tournament: "Open", emaPending: [], waiting: [], confirmed: 7, places: null, link: "https://admin" });
    assert.doesNotMatch(bare.text, /Still without an EMA number|Waiting list, in order/);
    assert.match(bare.text, /People with a place: 7\./);
    for (const language of LANGUAGES) {
      assert.doesNotMatch(emaPendingParagraph(language, { closesOn: null }), /\$\{/);
    }
  });

  it("sends the email of the close once per close date, after the last day", () => {
    const now = { date: "2027-03-02", hour: 10, weekday: 2 };
    assert.equal(closeReportDue({ now, closesOn: "2027-03-01", doneFor: null }), true);
    assert.equal(closeReportDue({ now, closesOn: "2027-03-01", doneFor: "2027-03-01" }), false);
    assert.equal(closeReportDue({ now, closesOn: "2027-03-01", doneFor: "2027-02-01" }), true, "a new close date counts again");
    assert.equal(closeReportDue({ now, closesOn: "2027-03-02", doneFor: null }), false, "the last day is still open");
    assert.equal(closeReportDue({ now, closesOn: null, doneFor: null }), false);
  });
});
