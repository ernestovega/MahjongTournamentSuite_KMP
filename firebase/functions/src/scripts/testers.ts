/**
 * The people who test the apps (Ernesto) and their role, the same in production and in staging. Ernesto is the only
 * super admin; the other admins are club admins of their association (14-dic-2026). `keep` leaves the role as it is.
 * Their production accounts are TESTER_ACCOUNTS of seedTestTournaments.ts; copyTestersToStaging.ts gives them the same
 * accounts in staging and setTesterRoles.ts sets the roles.
 */
export type TesterClub = "madrid" | "valencia";
export type Tester = { emaId: string; name: string; role: "SUPER_ADMIN" | "CLUB_ADMIN" | "PLAYER" | "keep"; club?: TesterClub };

export const TESTERS: readonly Tester[] = [
  { emaId: "10990039", name: "Ernesto", role: "SUPER_ADMIN" },
  { emaId: "10990018", name: "Héctor", role: "CLUB_ADMIN", club: "madrid" },
  { emaId: "10990053", name: "Víctor González Fuente", role: "CLUB_ADMIN", club: "madrid" },
  { emaId: "10990026", name: "Edgar", role: "CLUB_ADMIN", club: "valencia" },
  { emaId: "10990051", name: "Marcos San Antonio Serrano", role: "CLUB_ADMIN", club: "valencia" },
  { emaId: "10990020", name: "Edu", role: "CLUB_ADMIN", club: "madrid" },
  { emaId: "10990043", name: "Raúl Ríos Navarro", role: "keep" },
  { emaId: "10990133", name: "Cintia Horcajo Jerez", role: "CLUB_ADMIN", club: "madrid" },
  { emaId: "10990056", name: "Virginia Polonio Baeyens", role: "PLAYER" }, // Only the Player app (14-dic-2026).
];

export const TESTER_EMA_IDS = TESTERS.map((tester) => tester.emaId);
