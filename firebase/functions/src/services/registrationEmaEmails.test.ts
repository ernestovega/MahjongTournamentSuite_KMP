import assert from "node:assert/strict";
import { describe, it } from "node:test";

import { LANGUAGES } from "./i18n";
import {
  emaAssignedEmail,
  emaPendingParagraph,
  emaRemovedEmail,
  emaRequestEmail,
  organizationEmaRemovedEmail,
  organizationEmaSentEmail,
} from "./registrationEmaEmails";
import { emaCleanupDue } from "./registrationSettings";

describe("emails of a registration without an EMA number", () => {
  const link = "https://mts.example/registration?t=t1&k=abc";
  const details = { nationalId: "12345678Z", address: "Calle <Mayor> 1", postalCode: "28001", phone: "+34 600", photoUrl: null };

  it("has every email in the eight languages, with the tournament, and escapes the html", () => {
    for (const language of LANGUAGES) {
      const emails = [
        emaRequestEmail(language, { tournament: "Open <X>", person: "Ana", country: "ESP", email: "ana@x.test", selfManaged: false, details }),
        emaRequestEmail(language, { tournament: "Open <X>", person: "Ana", country: "FRA", email: "", selfManaged: true, details: null }),
        emaAssignedEmail(language, { tournament: "Open <X>", person: "Ana", emaId: "10990001", link }),
        emaRemovedEmail(language, { tournament: "Open <X>", contact: "org@x.test" }),
        organizationEmaRemovedEmail(language, { tournament: "Open <X>", removed: ["Ana", "Bea"] }),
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

  it("removes the people without a number once per close date, after the last day", () => {
    const now = { date: "2027-03-02", hour: 10, weekday: 2 };
    assert.equal(emaCleanupDue({ now, closesOn: "2027-03-01", doneFor: null }), true);
    assert.equal(emaCleanupDue({ now, closesOn: "2027-03-01", doneFor: "2027-03-01" }), false);
    assert.equal(emaCleanupDue({ now, closesOn: "2027-03-01", doneFor: "2027-02-01" }), true, "a new close date counts again");
    assert.equal(emaCleanupDue({ now, closesOn: "2027-03-02", doneFor: null }), false, "the last day is still open");
    assert.equal(emaCleanupDue({ now, closesOn: null, doneFor: null }), false);
  });
});
