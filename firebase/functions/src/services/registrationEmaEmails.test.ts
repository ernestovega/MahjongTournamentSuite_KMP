import assert from "node:assert/strict";
import { describe, it } from "node:test";

import { LANGUAGES } from "./i18n";
import {
  emaAssignedEmail,
  emaPendingParagraph,
  emaRequestEmail,
  freePlaceClosedParagraph,
  organizationCloseReportEmail,
  organizationEmaSentEmail,
} from "./registrationEmaEmails";
import { closeReportDue } from "./registrationSettings";

describe("emails of a registration without an EMA number", () => {
  const link = "https://mts.example/registration?t=t1&k=abc";
  const details = { nationalId: "12345678Z", address: "Calle <Mayor> 1", postalCode: "28001", phone: "+34 600", photoUrl: null };

  it("has every email in the eight languages, with the tournament, and escapes the html", () => {
    for (const language of LANGUAGES) {
      const emails = [
        emaRequestEmail(language, { tournament: "Open <X>", person: "Ana", country: "ESP", email: "ana@x.test", selfManaged: false, details }),
        emaRequestEmail(language, { tournament: "Open <X>", person: "Ana", country: "FRA", email: "", selfManaged: true, details: null }),
        emaAssignedEmail(language, { tournament: "Open <X>", person: "Ana", emaId: "10990001", link }),
        organizationCloseReportEmail(language, {
          tournament: "Open <X>", emaPending: [{ label: "Ana", email: "a@x.test", selfManaged: true }], waiting: ["Bea (1)"], confirmed: 4, places: 4, link,
        }),
        organizationEmaSentEmail(language, { tournament: "Open <X>", person: "Ana", emaId: "10990001", registryName: "Ana Ruiz" }),
      ];
      for (const email of emails) {
        assert.ok(`${email.subject} ${email.text}`.includes("Open <X>"), `${language}: ${email.subject}`);
        assert.ok(!email.html.includes("<X>"), `${language}: html escapes`);
      }
      assert.ok(emails[2].text.includes(link), language);
      assert.ok(emails[2].subject.includes("10990001"), language);
      assert.ok(emails[0].text.includes("12345678Z") && emails[0].text.includes("Calle <Mayor> 1"), language);
      assert.ok(!emails[0].html.includes("<Mayor>"), language);
      assert.ok(emaPendingParagraph(language, { selfManaged: true, closesOn: "2027-03-01" }).includes("2027-03-01"), language);
      assert.notEqual(emaPendingParagraph(language, { selfManaged: false, closesOn: "2027-03-01" }), emaPendingParagraph(language, { selfManaged: true, closesOn: null }));
    }
  });

  it("names the photo, or says that there is none", () => {
    const withPhoto = emaRequestEmail("en", { tournament: "Open", person: "Ana", country: "ESP", email: "a@x.test", selfManaged: false, details: { ...details, photoUrl: "https://photo" } });
    assert.match(withPhoto.text, /Photo: https:\/\/photo/);
    assert.match(emaRequestEmail("en", { tournament: "Open", person: "Ana", country: "ESP", email: "a@x.test", selfManaged: false, details }).text, /Photo: none/);
    const other = emaRequestEmail("en", { tournament: "Open", person: "Ana", country: "", email: "", selfManaged: true, details: null });
    assert.match(other.text, /Country: —\nEmail: —/);
    assert.doesNotMatch(other.text, /National ID/);
    assert.doesNotMatch(emaPendingParagraph("en", { selfManaged: true, closesOn: null }), /\(/);
  });

  it("tells the organization at the close who has no number and who waits, or only the counts", () => {
    const report = organizationCloseReportEmail("en", {
      tournament: "Open",
      emaPending: [{ label: "Ana", email: "a@x.test", selfManaged: true }, { label: "Bea", email: "", selfManaged: false }],
      waiting: ["Carla (10990001)", "Dani (10990002)"],
      confirmed: 3,
      places: 4,
      link: "https://admin",
    });
    assert.match(report.subject, /Registrations of Open closed: decide before the draw/);
    assert.match(report.text, /nobody leaves or enters the list on their own/);
    assert.match(report.text, /• Ana · a@x\.test · from another country, gets the number themselves\n• Bea · waiting for the federation/);
    assert.match(report.text, /Waiting list, in order:\n1\. Carla \(10990001\)\n2\. Dani \(10990002\)/);
    assert.match(report.text, /Places taken: 3 of 4\./);
    assert.ok(report.text.includes("https://admin"));
    const bare = organizationCloseReportEmail("en", { tournament: "Open", emaPending: [], waiting: [], confirmed: 7, places: null, link: "https://admin" });
    assert.doesNotMatch(bare.text, /EMA number|Waiting list/);
    assert.match(bare.text, /People with a place: 7\./);
    for (const language of LANGUAGES) {
      assert.ok(freePlaceClosedParagraph(language, "Carla (10990001)").includes("Carla (10990001)"), language);
      assert.notEqual(freePlaceClosedParagraph(language, null), freePlaceClosedParagraph(language, "X"));
      assert.doesNotMatch(emaPendingParagraph(language, { selfManaged: true, closesOn: null }), /\$\{/);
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
