import { FieldValue } from "firebase-admin/firestore";
import { createHash, randomUUID } from "node:crypto";
import { db, storage } from "../firebase";
import { badRequest, notFound } from "../api/httpError";
import { bumpGlobalDataVersion } from "./dataVersionsService";

/**
 * The poster of a tournament (Ernesto, 22-dic-2026): an image that the organizer uploads in the settings of the
 * tournament. The player app shows it on the page of the registrations and in Info after the draw. The file lives in
 * Storage under `tournamentPosters/`, and the tournament keeps its address (`posterUrl`) and its path (`posterPath`).
 */
export const MAX_POSTER_BYTES = 4 * 1024 * 1024;

const posterExtensions: Record<string, string> = { "image/jpeg": "jpg", "image/png": "png" };

/** The first bytes of the file match its type: a JPEG or a PNG. */
export function hasImageSignature(bytes: Buffer, contentType: string): boolean {
  if (contentType === "image/jpeg") return bytes.length >= 3 && bytes[0] === 0xff && bytes[1] === 0xd8 && bytes[2] === 0xff;
  return bytes.length >= 8 && bytes.subarray(0, 8).equals(Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]));
}

/** The bytes of a poster, checked: a JPEG or a PNG of up to 4 MB. Throws INVALID_POSTER with the reason. */
export function parsePoster(contentType: unknown, dataBase64: unknown): { contentType: string; extension: string; bytes: Buffer } {
  const type = String(contentType ?? "").trim().toLowerCase();
  const extension = posterExtensions[type];
  if (!extension) throw badRequest("The poster must be a JPEG or PNG image", { code: "INVALID_POSTER" });
  const bytes = Buffer.from(String(dataBase64 ?? "").trim(), "base64");
  if (bytes.length === 0) throw badRequest("The poster is empty", { code: "INVALID_POSTER" });
  if (bytes.length > MAX_POSTER_BYTES) throw badRequest("The poster must be 4 MB or smaller", { code: "POSTER_TOO_LARGE" });
  if (!hasImageSignature(bytes, type)) throw badRequest("The poster data does not match its image type", { code: "INVALID_POSTER" });
  return { contentType: type, extension, bytes };
}

async function tournamentRef(tournamentId: string): Promise<{ ref: FirebaseFirestore.DocumentReference; oldPath: string }> {
  const ref = db.collection("tournaments").doc(tournamentId);
  const snapshot = await ref.get();
  if (!snapshot.exists) throw notFound("Tournament not found");
  return { ref, oldPath: String(snapshot.get("posterPath") ?? "").trim() };
}

async function deleteFile(path: string): Promise<void> {
  if (path === "") return;
  await storage.file(path).delete({ ignoreNotFound: true }).catch(() => undefined);
}

/** Saves a new poster. Each save gets a new file name, so a cached old poster never shows. Returns its address. */
export async function saveTournamentPoster(tournamentId: string, contentType: unknown, dataBase64: unknown): Promise<string> {
  const poster = parsePoster(contentType, dataBase64);
  const { ref, oldPath } = await tournamentRef(tournamentId);
  const hash = createHash("sha256").update(poster.bytes).digest("hex");
  const path = `tournamentPosters/${tournamentId}-${hash.slice(0, 12)}.${poster.extension}`;
  const token = randomUUID();
  await storage.file(path).save(poster.bytes, {
    contentType: poster.contentType,
    metadata: { cacheControl: "public, max-age=604800", metadata: { firebaseStorageDownloadTokens: token } },
  });
  const url = `https://firebasestorage.googleapis.com/v0/b/${storage.name}/o/${encodeURIComponent(path)}?alt=media&token=${token}`;
  await ref.update({ posterUrl: url, posterPath: path, updatedAt: FieldValue.serverTimestamp() });
  if (oldPath !== path) await deleteFile(oldPath);
  await bumpGlobalDataVersion("tournaments");
  return url;
}

/** Takes the poster away, with its file. */
export async function removeTournamentPoster(tournamentId: string): Promise<void> {
  const { ref, oldPath } = await tournamentRef(tournamentId);
  await ref.update({ posterUrl: FieldValue.delete(), posterPath: FieldValue.delete(), updatedAt: FieldValue.serverTimestamp() });
  await deleteFile(oldPath);
  await bumpGlobalDataVersion("tournaments");
}

/** The address of the poster that a tournament document keeps, or null. */
export function readPosterUrl(value: unknown): string | null {
  return typeof value === "string" && value.startsWith("https://") ? value : null;
}
