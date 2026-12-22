import { randomBytes } from "node:crypto";

import { badRequest, conflict } from "../api/httpError";
import { isValidIsoDate } from "./tournamentDates";

/**
 * The fee of the registrations and the extra options of the form, such as the lunch or the dinner of the tournament.
 * See docs/registrations.md, "Fee and extra options". Pure, so the unit tests check every rule.
 *
 * - The fee is informative: the person sees it and its total, and nobody pays in the app.
 * - Each option of an answer adds to the fee or takes from it (a negative price): "No lunch: −15 €".
 * - The organizers change the options and the answers at any time. The person changes its answers until the last day
 *   of each option ([ExtraField.changeUntil], inclusive, a local date of the venue), and never from the first day of
 *   the tournament.
 * - The answers are private, like the food restrictions: only the person and the organizers see them.
 */
export type ExtraType = "YES_NO" | "ONE" | "MANY" | "TEXT";

export type ExtraOption = {
  id: string;
  /** Empty for the two options of a YES_NO field, whose texts the apps write. */
  label: string;
  /** What the option adds to the fee, in cents. Negative takes from it. */
  priceCents: number;
};

export type ExtraField = {
  id: string;
  title: string;
  description: string;
  type: ExtraType;
  /** YES_NO: "yes" and "no". ONE and MANY: the options of the organizer. TEXT: none. */
  options: ExtraOption[];
  /** The options that the form of a new registration marks at first. */
  defaultOptionIds: string[];
  /** The person must answer it to register. */
  required: boolean;
  /** The last day (inclusive, yyyy-MM-dd) when the person changes its answer. Null: until the tournament starts. */
  changeUntil: string | null;
  /** The id of an earlier YES_NO field: this one shows only when the answer to that one is yes. */
  dependsOn: string | null;
};

export type ExtraAnswer = { optionIds: string[]; text: string };
export type ExtraAnswers = Record<string, ExtraAnswer>;

export const MAX_EXTRA_FIELDS = 20;
export const MAX_EXTRA_OPTIONS = 20;
export const MAX_EXTRA_TITLE_LENGTH = 80;
export const MAX_EXTRA_DESCRIPTION_LENGTH = 300;
export const MAX_EXTRA_OPTION_LENGTH = 60;
export const MAX_EXTRA_TEXT_LENGTH = 300;
/** 100 000 in the currency of the tournament. */
export const MAX_PRICE_CENTS = 10_000_000;
export const DEFAULT_CURRENCY = "EUR";

const TYPES: readonly ExtraType[] = ["YES_NO", "ONE", "MANY", "TEXT"];
const ID_PATTERN = /^[a-z0-9]{1,24}$/;
export const YES = "yes";
export const NO = "no";

function text(value: unknown): string {
  return String(value ?? "").trim().replace(/\s+/g, " ");
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return value != null && typeof value === "object" && !Array.isArray(value);
}

function newId(): string {
  return randomBytes(6).toString("hex");
}

function cents(value: unknown, code: string): number {
  if (value == null || value === "") return 0;
  const number = Number(value);
  if (!Number.isInteger(number) || Math.abs(number) > MAX_PRICE_CENTS) {
    throw badRequest("A price is a whole number of cents", { code });
  }
  return number;
}

/** The fee in cents, or null when the tournament has none. */
export function parseFee(value: unknown): number | null {
  if (value == null || value === "") return null;
  const number = Number(value);
  if (!Number.isInteger(number) || number < 0 || number > MAX_PRICE_CENTS) {
    throw badRequest("The fee is a whole number of cents from 0", { code: "INVALID_FEE" });
  }
  return number;
}

/** At most this many lines say what the fee includes. */
export const MAX_FEE_INCLUDES = 12;
/** The longest line of what the fee includes. */
export const MAX_FEE_INCLUDE_LENGTH = 80;

/**
 * What the fee includes, as the organizer writes it, one line each: "Lunch on Saturday", "Coffee breaks", "Trophies"
 * (Ernesto, 22-dic-2026). Empty lines are left out. Throws INVALID_FEE_INCLUDES for a list that is too long.
 */
export function parseFeeIncludes(value: unknown): string[] {
  if (value == null) return [];
  if (!Array.isArray(value)) throw badRequest("What the fee includes must be a list", { code: "INVALID_FEE_INCLUDES" });
  const lines = value.map(text).filter((line) => line !== "");
  if (lines.length > MAX_FEE_INCLUDES) throw badRequest(`At most ${MAX_FEE_INCLUDES} lines`, { code: "INVALID_FEE_INCLUDES" });
  if (lines.some((line) => line.length > MAX_FEE_INCLUDE_LENGTH)) {
    throw badRequest(`A line has at most ${MAX_FEE_INCLUDE_LENGTH} characters`, { code: "INVALID_FEE_INCLUDES" });
  }
  return lines;
}

/** What the fee includes, as the tournament keeps it. Never throws. */
export function readFeeIncludes(value: unknown): string[] {
  if (!Array.isArray(value)) return [];
  return value.map(text).filter((line) => line !== "").slice(0, MAX_FEE_INCLUDES).map((line) => line.slice(0, MAX_FEE_INCLUDE_LENGTH));
}

/** A currency code of three letters, such as EUR or GBP. EUR when there is none. */
export function parseCurrency(value: unknown): string {
  const code = text(value).toUpperCase();
  if (code === "") return DEFAULT_CURRENCY;
  if (!/^[A-Z]{3}$/.test(code)) throw badRequest("The currency is a code of three letters, such as EUR", { code: "INVALID_CURRENCY" });
  return code;
}

/**
 * The options of the organizer, checked. A field or option without a valid id gets a new one; the ids of the others
 * stay, so the answers keep pointing at them. Throws INVALID_EXTRAS with the reason.
 */
export function parseExtraFields(value: unknown): ExtraField[] {
  if (value == null) return [];
  if (!Array.isArray(value)) throw badRequest("The extra options must be a list", { code: "INVALID_EXTRAS" });
  if (value.length > MAX_EXTRA_FIELDS) throw badRequest(`At most ${MAX_EXTRA_FIELDS} extra options`, { code: "INVALID_EXTRAS" });
  const fields: ExtraField[] = [];
  const ids = new Set<string>();
  for (const raw of value) fields.push(parseField(raw, fields, ids));
  return fields;
}

/** The options as the tournament keeps them. Never throws: a field that the rules refuse is left out. */
export function readExtraFields(value: unknown): ExtraField[] {
  if (!Array.isArray(value)) return [];
  const fields: ExtraField[] = [];
  const ids = new Set<string>();
  for (const raw of value.slice(0, MAX_EXTRA_FIELDS)) {
    try {
      fields.push(parseField(raw, fields, ids));
    } catch {
      // Left out.
    }
  }
  return fields;
}

/** One field, after the [earlier] ones. [ids] are the ids taken so far. */
function parseField(raw: unknown, earlier: ExtraField[], ids: Set<string>): ExtraField {
  const data = isRecord(raw) ? raw : {};
  const type = TYPES.find((item) => item === data.type);
  if (type == null) throw badRequest("Unknown type of extra option", { code: "INVALID_EXTRAS" });
  const title = text(data.title);
  if (title.length === 0 || title.length > MAX_EXTRA_TITLE_LENGTH) {
    throw badRequest(`An extra option needs a question of 1 to ${MAX_EXTRA_TITLE_LENGTH} characters`, { code: "INVALID_EXTRAS" });
  }
  const description = String(data.description ?? "").trim();
  if (description.length > MAX_EXTRA_DESCRIPTION_LENGTH) {
    throw badRequest(`The explanation takes at most ${MAX_EXTRA_DESCRIPTION_LENGTH} characters`, { code: "INVALID_EXTRAS" });
  }
  const changeUntil = data.changeUntil == null || data.changeUntil === "" ? null : String(data.changeUntil);
  if (changeUntil != null && !isValidIsoDate(changeUntil)) {
    throw badRequest("The last day to change must use yyyy-MM-dd", { code: "INVALID_EXTRAS" });
  }
  const dependsOn = data.dependsOn == null || data.dependsOn === "" ? null : String(data.dependsOn);
  if (dependsOn != null && !earlier.some((field) => field.id === dependsOn && field.type === "YES_NO")) {
    throw badRequest("An option can only depend on an earlier yes or no question", { code: "INVALID_EXTRAS" });
  }
  const rawOptions = Array.isArray(data.options) ? data.options.map((item) => (isRecord(item) ? item : {})) : [];
  let options: ExtraOption[];
  if (type === "YES_NO") {
    const priceOf = (optionId: string) => cents(rawOptions.find((item) => item.id === optionId)?.priceCents, "INVALID_EXTRAS");
    options = [{ id: YES, label: "", priceCents: priceOf(YES) }, { id: NO, label: "", priceCents: priceOf(NO) }];
  } else if (type === "TEXT") {
    options = [];
  } else {
    if (rawOptions.length < 2 || rawOptions.length > MAX_EXTRA_OPTIONS) {
      throw badRequest(`A list of options has 2 to ${MAX_EXTRA_OPTIONS} options`, { code: "INVALID_EXTRAS" });
    }
    const optionIds = new Set<string>();
    options = rawOptions.map((option) => {
      const label = text(option.label);
      if (label.length === 0 || label.length > MAX_EXTRA_OPTION_LENGTH) {
        throw badRequest(`An option needs 1 to ${MAX_EXTRA_OPTION_LENGTH} characters`, { code: "INVALID_EXTRAS" });
      }
      return { id: freeId(option.id, optionIds), label, priceCents: cents(option.priceCents, "INVALID_EXTRAS") };
    });
  }
  const known = new Set(options.map((option) => option.id));
  const defaults = (Array.isArray(data.defaultOptionIds) ? data.defaultOptionIds.map(String) : []).filter((item) => known.has(item));
  const defaultOptionIds = type === "MANY" ? [...new Set(defaults)] : defaults.slice(0, 1);
  return { id: freeId(data.id, ids), title, description, type, options, defaultOptionIds, required: data.required === true, changeUntil, dependsOn };
}

/** [given] when it is a valid id that [taken] does not have yet, or a new one. Adds it to [taken]. */
function freeId(given: unknown, taken: Set<string>): string {
  const raw = String(given ?? "");
  const id = ID_PATTERN.test(raw) && !taken.has(raw) ? raw : newId();
  taken.add(id);
  return id;
}

/** True when the answer marks this option. */
function marks(answers: ExtraAnswers, fieldId: string, optionId: string): boolean {
  return answers[fieldId]?.optionIds.includes(optionId) === true;
}

/** The fields that the person sees with these answers: a field that depends on a "no" or on no answer is hidden. */
export function visibleFields(fields: ExtraField[], answers: ExtraAnswers): ExtraField[] {
  const visible: ExtraField[] = [];
  for (const field of fields) {
    if (field.dependsOn != null && !(visible.some((item) => item.id === field.dependsOn) && marks(answers, field.dependsOn, YES))) continue;
    visible.push(field);
  }
  return visible;
}

/** The answers as the registration keeps them: only the fields that exist, with valid options. Never throws. */
export function readExtraAnswers(fields: ExtraField[], value: unknown): ExtraAnswers {
  const data = isRecord(value) ? value : {};
  const answers: ExtraAnswers = {};
  for (const field of fields) {
    const raw = isRecord(data[field.id]) ? data[field.id] as Record<string, unknown> : null;
    if (raw == null) continue;
    const known = new Set(field.options.map((option) => option.id));
    const marked = (Array.isArray(raw.optionIds) ? raw.optionIds.map(String) : []).filter((id) => known.has(id));
    const optionIds = field.type === "MANY" ? [...new Set(marked)] : marked.slice(0, 1);
    const answerText = field.type === "TEXT" ? String(raw.text ?? "").trim().slice(0, MAX_EXTRA_TEXT_LENGTH) : "";
    if (optionIds.length > 0 || answerText !== "") answers[field.id] = { optionIds, text: answerText };
  }
  return answers;
}

/**
 * The answers that a person or an organizer sends, checked against the fields. Unknown fields and options are refused
 * (the form changed: the app loads it again), and so is a text that is too long. With [requireAll], every visible
 * required field needs an answer (EXTRAS_REQUIRED). The answers of the hidden fields go away.
 */
export function parseExtraAnswers(fields: ExtraField[], value: unknown, requireAll: boolean): ExtraAnswers {
  if (value == null) return {};
  if (!isRecord(value)) throw badRequest("The answers must be an object", { code: "INVALID_EXTRAS" });
  const answers: ExtraAnswers = {};
  for (const [fieldId, raw] of Object.entries(value)) {
    const field = fields.find((item) => item.id === fieldId);
    if (field == null) throw conflict("The options of the registration changed", { code: "EXTRAS_CHANGED" });
    const data = isRecord(raw) ? raw : {};
    const optionIds = [...new Set(Array.isArray(data.optionIds) ? data.optionIds.map(String) : [])];
    if (optionIds.some((id) => !field.options.some((option) => option.id === id))) {
      throw conflict("The options of the registration changed", { code: "EXTRAS_CHANGED" });
    }
    if (field.type !== "MANY" && optionIds.length > 1) throw badRequest("Choose one option", { code: "INVALID_EXTRAS" });
    const answerText = field.type === "TEXT" ? String(data.text ?? "").trim() : "";
    if (answerText.length > MAX_EXTRA_TEXT_LENGTH) {
      throw badRequest(`An answer takes at most ${MAX_EXTRA_TEXT_LENGTH} characters`, { code: "INVALID_EXTRAS" });
    }
    if (optionIds.length > 0 || answerText !== "") answers[field.id] = { optionIds, text: answerText };
  }
  const visible = visibleFields(fields, answers);
  const kept: ExtraAnswers = {};
  for (const field of visible) {
    if (answers[field.id] != null) kept[field.id] = answers[field.id];
    else if (requireAll && field.required) throw badRequest("Answer every required question", { code: "EXTRAS_REQUIRED", field: field.id });
  }
  return kept;
}

/** True when the person can no longer change the answer to [field] on the local date [today] of the venue. */
export function isLocked(field: ExtraField, today: string, eventStartDate: string | null): boolean {
  if (eventStartDate != null && today >= eventStartDate) return true;
  return field.changeUntil != null && today > field.changeUntil;
}

function sameAnswer(left: ExtraAnswer | undefined, right: ExtraAnswer | undefined): boolean {
  const a = left ?? { optionIds: [], text: "" };
  const b = right ?? { optionIds: [], text: "" };
  return a.text === b.text && a.optionIds.length === b.optionIds.length && a.optionIds.every((id) => b.optionIds.includes(id));
}

/**
 * The new answers of a person, when each changed answer is still open. A locked field keeps its answer: changing it
 * throws EXTRAS_LOCKED with the field.
 */
export function assertChangesOpen(
  fields: ExtraField[], before: ExtraAnswers, after: ExtraAnswers, today: string, eventStartDate: string | null,
): void {
  for (const field of fields) {
    if (!sameAnswer(before[field.id], after[field.id]) && isLocked(field, today, eventStartDate)) {
      throw conflict("The time to change this answer is over", { code: "EXTRAS_LOCKED", field: field.id });
    }
  }
}

/** The fee and the prices of the marked options of the visible fields, in cents. Null without fee and without prices. */
export function totalCents(feeCents: number | null, fields: ExtraField[], answers: ExtraAnswers): number | null {
  let total = feeCents ?? 0;
  let priced = feeCents != null;
  for (const field of visibleFields(fields, answers)) {
    for (const option of field.options) {
      if (option.priceCents !== 0 && marks(answers, field.id, option.id)) {
        total += option.priceCents;
        priced = true;
      }
    }
  }
  return priced ? total : null;
}

/** The fields of [after] that [before] did not have: the people may want to answer them. */
export function newFields(before: ExtraField[], after: ExtraField[]): ExtraField[] {
  return after.filter((field) => !before.some((item) => item.id === field.id));
}
