import type { DrawPlayer, DrawTable } from "../services/tournamentDraw";

/** Builds a valid draw for tests: no repeated pair, and each player plays once per round. */
export function validDrawTables(numPlayers: number, numRounds: number) {
  const perRound = numPlayers / 4;
  const met = new Set<string>();
  const tables: Array<{ roundId: number; tableId: number; playerIds: number[] }> = [];
  let seed = 7;
  const next = () => (seed = (seed * 1103515245 + 12345) % 2147483648);
  for (let round = 1; round <= numRounds; round++) {
    for (let attempt = 0; ; attempt++) {
      if (attempt > 10_000) throw new Error("No valid draw found for the test.");
      const pool = Array.from({ length: numPlayers }, (_, index) => index + 1);
      for (let i = pool.length - 1; i > 0; i--) {
        const j = next() % (i + 1);
        [pool[i], pool[j]] = [pool[j], pool[i]];
      }
      const groups: number[][] = [];
      let ok = true;
      for (const id of pool) {
        const group = groups.find((g) => g.length < 4 && g.every((other) => !met.has(`${Math.min(id, other)}-${Math.max(id, other)}`)));
        if (group) group.push(id);
        else if (groups.length < perRound) groups.push([id]);
        else { ok = false; break; }
      }
      if (!ok) continue;
      groups.forEach((group, index) => {
        tables.push({ roundId: round, tableId: index + 1, playerIds: group });
        group.forEach((a) => group.forEach((b) => { if (a < b) met.add(`${a}-${b}`); }));
      });
      break;
    }
  }
  return tables;
}

/**
 * A draw of [rounds] for [players] with no pair met in [played] or before, and no two of one team: a plain search, round
 * by round, that starts again in another order when a round finds no way.
 */
export function searchRoundsLeft(players: DrawPlayer[], played: DrawTable[], rounds: number[], isTeams: boolean): DrawTable[] {
  let seed = 7;
  const random = () => { seed = (seed * 48271) % 2147483647; return seed / 2147483647; };
  for (let attempt = 0; attempt < 500; attempt++) {
    const order = [...players].sort(() => random() - 0.5);
    const found = searchOnce(order, played, rounds, isTeams);
    if (found != null) return found;
  }
  throw new Error("No draw for the rounds left");
}

function searchOnce(players: DrawPlayer[], played: DrawTable[], rounds: number[], isTeams: boolean): DrawTable[] | null {
  const met = new Set<string>();
  const key = (a: number, b: number) => (a < b ? `${a}-${b}` : `${b}-${a}`);
  const meet = (ids: number[]) => ids.forEach((a, i) => ids.slice(i + 1).forEach((b) => met.add(key(a, b))));
  played.forEach((table) => meet(table.playerIds));
  const teamOf = new Map(players.map((player) => [player.id, player.team]));
  const fits = (table: number[], id: number) => table.every((other) => !met.has(key(other, id)) && (!isTeams || teamOf.get(other) !== teamOf.get(id)));
  const result: DrawTable[] = [];
  for (const roundId of rounds) {
    const solve = (left: number[], tables: number[][]): number[][] | null => {
      if (left.length === 0) return tables;
      const [first, ...rest] = left;
      const open = tables.findIndex((table) => table.length < 4);
      if (open >= 0) {
        for (let i = 0; i < left.length; i++) {
          if (!fits(tables[open], left[i])) continue;
          const next = tables.map((table, index) => (index === open ? [...table, left[i]] : table));
          const found = solve(left.filter((_, index) => index !== i), next);
          if (found) return found;
        }
        return null;
      }
      return solve(rest, [...tables, [first]]);
    };
    const tables = solve(players.map((player) => player.id), []);
    if (tables == null) return null;
    tables.forEach((ids, index) => { result.push({ roundId, tableId: index + 1, playerIds: ids }); meet(ids); });
  }
  return result;
}
