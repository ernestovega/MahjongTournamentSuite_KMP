/**
 * The registrations of a tournament before its draw. One document per person:
 * `tournaments/{id}/registrations/{emaId}`. The EMA number is the key, so a person registers once.
 * - PENDING: registered without an account. It waits for the link of its email ([PENDING_HOURS] hours).
 * - CONFIRMED: has a place. WAITING: on the waiting list, because the places were full.
 * The food restrictions (Ernesto, 2026-12-02): each registration keeps its own, for the organizers of its tournament, and
 * goes away with them. An account keeps the last ones in its profile (`users/{uid}`): the form of the next registration
 * starts with them, and each change that the person makes in a registration goes to the profile too. They can change
 * with time, or only for one tournament. A changed text of the organizers stays in the registration. The account starts
 * without them. Before, they were kept by person in `personPrivate/{emaId}`: [migrateLegacyFoodRestrictions] moves them.
 * Teams: `tournaments/{id}/registrationTeams/{teamId}` with a name and a captain. The members are the
 * registrations with that teamId. The draw turns them into the teams of the tournament.
 * See docs/registrations.md.
 *
 * The code is split by who acts: registrationsCore (types and shared steps), registrationsLists (the lists),
 * registrationsFood, registrationsOwn (the person), registrationsNoEma, registrationsAdmin (the organizers) and
 * registrationsImport. This file gives the same exports as before the split.
 */
export {
  accountOfEma,
  type AdminRegistration,
  adminRegistrationsLink,
  EMA_PENDING,
  EMA_PROBLEMS,
  emailHint,
  isEmaPending,
  listStored,
  loadTournament,
  manageLink,
  type OwnRegistration,
  type PublicRegistration,
  publicRegistrationLink,
  type PublicRegistrations,
  refreshCounters,
  type RegisterResult,
  REGISTRATIONS,
  type RegistrationSource,
  type RegistrationStatus,
  type RegistrationTeamView,
  registryPerson,
  type StoredRegistration,
  TEAMS,
  toStored,
  type TournamentForRegistrations,
  validateRegistrationId,
  withPositions,
} from "./registrationsCore";
export {
  adminRegistrations,
  photosOf,
  publicRegistrations,
} from "./registrationsLists";
export {
  acceptFoodTerms,
  type FoodMigration,
  type FoodPlaces,
  type FoodRegistration,
  migrateLegacyFoodRestrictions,
  profileFoodOf,
  foodPlacesOf,
  setProfileFood,
} from "./registrationsFood";
export {
  addOwnTeamMember,
  cancelOwnRegistration,
  confirmRegistration,
  createOwnTeam,
  emaAccount,
  leaveOwnTeam,
  ownRegistration,
  register,
  removeOwnTeamMember,
  renameOwnTeam,
  resolveOwnRegistration,
  updateOwnRegistration,
} from "./registrationsOwn";
export {
  deleteEmaRequestPhoto,
  deleteNoEmaData,
  registerWithoutEma,
  reportAtClose,
  requestWithoutEmaNumber,
  setOwnEmaNumber,
} from "./registrationsNoEma";
export {
  adminAddRegistration,
  adminRemoveRegistration,
  adminUpdateRegistration,
  claimSlug,
  freeSlug,
  recentChanges,
  registrationsOfEma,
  removeExpiredPending,
  tournamentOfSlug,
  updateRegistrationOptions,
  updateRegistrationSettings,
} from "./registrationsAdmin";
export {
  applyPlayerCountToRegistrations,
  importRegistrations,
  type ImportRow,
} from "./registrationsImport";
