import { sharp } from "../services/lazyModules";

/**
 * The real Spanish associations (Ernesto, 14-dic-2026): the federation and the clubs of the FEMJ list in
 * https://mahjongsoft.com/clubs.php. seedRealOrganizations writes them in staging and prod, and the test seed uses them
 * instead of its own Madrid, federation and Asturias organizations.
 *
 * The logos are PNG files in firebase/functions/assets/organizations/<id>.png, at most 256 px. When one is missing,
 * seedRealOrganizations downloads it from [logoSource], makes it small and saves it there, to commit it.
 */
export type RealOrganization = {
  id: string;
  name: string;
  type: "CLUB" | "FEDERATION";
  country: string;
  website: string;
  /** Where the logo was published. */
  logoSource: string;
  /** The color of the tournaments that it organizes. Empty: the main color of the logo. */
  primaryColor?: string;
};

export const REAL_ORGANIZATIONS: RealOrganization[] = [
  {
    id: "femj", name: "Federación Española de Mahjong", type: "FEDERATION", country: "ES",
    website: "https://www.femj.es/", logoSource: "https://mahjongsoft.com/img/FEMJ_logo.png",
  },
  {
    id: "mahjong-madrid", name: "Mahjong Madrid", type: "CLUB", country: "ES",
    website: "https://www.mahjongmadrid.com/", logoSource: "https://ranking.femj.es/img/clubes/mmad.png",
  },
  {
    id: "mahjong-valencia", name: "Mahjong Valencia", type: "CLUB", country: "ES",
    website: "https://www.mahjong-valencia.es/", logoSource: "https://ranking.femj.es/img/clubes/mvlc.png",
  },
  {
    id: "viento-del-sureste", name: "Viento del Sureste – Murcia Mahjong Club", type: "CLUB", country: "ES",
    website: "https://www.facebook.com/vientodelsurestemahjong/", logoSource: "https://ranking.femj.es/img/clubes/vsur.png",
  },
  {
    id: "alicante-mahjong-club", name: "Alicante Mahjong Club", type: "CLUB", country: "ES",
    website: "https://www.femj.es/clubes.php", logoSource: "https://ranking.femj.es/img/clubes/malc.png",
  },
  {
    id: "aguilas-y-dragones", name: "Águilas y Dragones", type: "CLUB", country: "ES",
    website: "http://aguilasydragones-mahjongclub.blogspot.com/",
    logoSource: "https://blogger.googleusercontent.com/img/b/R29vZ2xl/AVvXsEglcTNN0_uH9W60gvQHyqutlqAwIFedCiwAo2YKrijvza9h7____gXjHB0DF9xv1DAxAMeQTHPnffkeN66yCKDvA0ivW3TdnI3tvU3DeFYXH8y8aaqc5cqsNAx6E1MA3gT3v_0RoRwU9Zos/s1600/logo2.jpg",
  },
  {
    id: "los-tres-dragones", name: "Los Tres Dragones", type: "CLUB", country: "ES",
    website: "http://los3dragones.boards.net/",
    logoSource: "https://storage.proboards.com/3654149/images/JGGTlXr1oJfrksEj79D4.jpg",
  },
  {
    id: "mahjong-asturias", name: "Mahjong Asturias", type: "CLUB", country: "ES",
    website: "http://www.mahjongasturias.es/", logoSource: "(Ernesto, 14-dic-2026)", primaryColor: "#1B3A7A",
  },
];

/** The organizations of the old test seed that are the same association: their tournaments and admins move. */
export const REPLACED_SEED_ORGANIZATIONS: Record<string, string> = {
  "seed-org-madrid": "mahjong-madrid",
  "seed-org-federacion-es": "femj",
  "seed-org-asturias": "mahjong-asturias",
};

/** The organizer that a tournament gets when it loses all of its organizers. */
export const FALLBACK_ORGANIZER = "femj";

export const realLogoAsset = (id: string) => `assets/organizations/${id}.png`;

/**
 * The main color of a logo: the most common strong color, leaving out the white, black and gray of backgrounds and
 * borders, darkened until white text reads on it.
 */
export async function mainColorOf(png: Buffer): Promise<string | null> {
  const { data, info } = await sharp()(png).resize(48, 48, { fit: "inside" }).ensureAlpha().raw()
    .toBuffer({ resolveWithObject: true });
  const buckets = new Map<string, { count: number; r: number; g: number; b: number }>();
  for (let index = 0; index < info.width * info.height * 4; index += 4) {
    const [r, g, b, a] = [data[index], data[index + 1], data[index + 2], data[index + 3]];
    const max = Math.max(r, g, b);
    const min = Math.min(r, g, b);
    if (a < 128 || max - min < 50 || max < 40) continue;
    const key = `${r >> 5},${g >> 5},${b >> 5}`;
    const bucket = buckets.get(key) ?? { count: 0, r: 0, g: 0, b: 0 };
    buckets.set(key, { count: bucket.count + 1, r: bucket.r + r, g: bucket.g + g, b: bucket.b + b });
  }
  const best = [...buckets.values()].sort((left, right) => right.count - left.count)[0];
  if (best == null) return null;
  let [r, g, b] = [best.r / best.count, best.g / best.count, best.b / best.count];
  const luminance = () => [r, g, b]
    .map((value) => value / 255)
    .map((value) => (value <= 0.03928 ? value / 12.92 : ((value + 0.055) / 1.055) ** 2.4))
    .reduce((sum, value, index) => sum + value * [0.2126, 0.7152, 0.0722][index], 0);
  // White text needs a contrast of 4.5: (1 + 0.05) / (L + 0.05) >= 4.5, so L <= 0.183.
  while (luminance() > 0.18) [r, g, b] = [r * 0.9, g * 0.9, b * 0.9];
  return `#${[r, g, b].map((value) => Math.round(value).toString(16).padStart(2, "0")).join("").toUpperCase()}`;
}
