# The regular audit

What every general audit of the suite checks, in this order. An audit starts from the report of the previous one (in the
project files, `auditoria/auditoria-<date>.md`) and does not repeat what that report already closed. It writes a new
report with: a short summary, what it fixed, what it checked and found correct, what is left for a decision, and the
state of the previous report's open points.

## Areas

1. **Security**: Firestore and Storage rules, permissions per route (the permissions matrix test), secrets in the repo,
   CSP, Android manifest permissions, escaping in emails, `npm audit`.
2. **Privacy**: privacy policy against the data kept, retention and deletion jobs, analytics values (closed lists only,
   no names or emails), store privacy forms.
3. **Costs and performance**: unbounded collection reads, cold starts, benchmark trends.
4. **Translations**: missing keys in the 8 languages, mismatched placeholders, dead strings.
5. **Design, accessibility and UX**: icon buttons with descriptions, `key` in long lists, the UI rules of `AGENTS.md`.
6. **Repeated code and the design system** (below).
7. **Code quality**: giant files, dead declarations, compiler warnings, ktlint.
8. **Tests, CI and docs**: coverage targets, the checks required before production, docs that drifted from the code.

## Repeated code and the design system

Two copies of one thing with small differences are a bug: they drift apart, and a fix or a new look reaches only one
of them. Every audit looks for them, fixes them or lists them with a reason:

1. Run the convention tests of `ui` (`./gradlew :ui:jvmTest --tests '*ConventionTest'`). They must pass. Read the
   `allowed` list of `DesignSystemConventionTest` and of the other convention tests: each entry still needs its reason,
   and an entry whose reason no longer holds leaves the list. There is never a list of files "to do later".
2. Run `python3 scripts/find-duplicates.py` and go through both reports:
   - **Repeated blocks** across files. A repeated piece of UI moves to `designsystem` (look and pieces with no app
     logic) or `ui` (shared by both apps); a repeated piece of logic moves to a shared function. Platform `actual`
     files that must be separate, and test support of two apps that is kept apart on purpose, are noted as such.
   - **Composables with the same name** in more than one file. Either they are one component (merge them), or the name
     is misleading (rename the one that is different).
3. Look for ad hoc versions of the common components, which the scripts cannot see because the code is not the same:
   cards and boxes (`MtsCard`), notices (`MtsNotice`), buttons, chips, section headers, list rows, dialogs, text fields,
   empty and loading states, and text styles (`MaterialTheme.typography`, `MtsTheme.typography`, `.emphasized()`).
   Search for `Box`/`Row` with a `background` and a shape, `RoundedCornerShape`, `Modifier.border`, `TextStyle(`,
   `.copy(fontSize`, raw `Color(`, and paddings off the `MtsTheme.spacing` scale.
4. Check that the design system docs (`docs/design-system.md`) and the catalog (`MtsCatalog.kt`) list every common
   component and text role that exists, and nothing that was removed.
5. For each new rule that a test can check, add it to a convention test, so the next copy fails in CI instead of
   waiting for the next audit.

A change that moves UI to a common component follows the usual visual rule: Roborazzi before and after compared in
RGB, and before/after screenshots at 100 % and 200 % for anything that changes.
