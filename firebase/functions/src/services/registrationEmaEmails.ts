import type { Language } from "./i18n";
import { build, manageActionLabel, type BuiltRegistrationEmail } from "./registrationEmails";

/**
 * The emails of a registration without an EMA number (docs/registrations.md, "Without an EMA number"), in the eight
 * languages of the apps. The person gets them in the language of the app that registered it, the organization in the
 * language of the host country of the tournament.
 */
type Texts = {
  /**
   * Only the federation of the country of the person registers it at the EMA. The person asks for it privately and
   * writes the number in its registration, before [closesOn] when there is one (Ernesto, 2026-12-02: the app asks for
   * no national ID, address or phone).
   */
  pending: (closesOn: string | null) => string;
  requestSubject: (t: string, person: string) => string;
  requestBody: (t: string, person: string) => string;
  requestHint: string;
  fieldName: string;
  fieldCountry: string;
  fieldEmail: string;
  assignedSubject: (t: string, emaId: string) => string;
  assignedBody: (t: string, person: string, emaId: string) => string;
  closeSubject: (t: string) => string;
  closeIntro: (t: string) => string;
  closeEmaPending: string;
  closeWaiting: string;
  closePlaces: (confirmed: number, places: number | null) => string;
  closeOpenAdmin: string;
  orgSentSubject: (t: string, person: string) => string;
  orgSentBody: (t: string, person: string, emaId: string, registryName: string) => string;
};

const en: Texts = {
  pending: (d) => `Your EMA number is pending, and your place is kept for now. Only the federation of your country can register you at the EMA. Write to your federation yourself, privately, to ask for your EMA registration, and give it the details it asks for. When you have your EMA number, write it in your registration with the link below. If you do not have it when the registrations close${d ? ` (${d})` : ""}, the organization will decide whether you keep your place.`,
  requestSubject: (t, p) => `Registration with EMA number pending in ${t}: ${p}`,
  requestBody: (t, p) => `${p} registered in ${t} without an EMA number, and the place is kept. Only the federation of the country of the person can register them at the EMA: the person asks for it privately and writes the number in the registration. If they do not have it when the registrations close, nothing happens on its own: you decide whether they stay.`,
  requestHint: "When the person writes the number in the registration, you get an email to check it. If they send it to you instead, add the person in EMA players of the management app and write the number in the registration, in Registrations. Reply to this email to write to the person.",
  fieldName: "Name",
  fieldCountry: "Country",
  fieldEmail: "Email",
  assignedSubject: (t, n) => `Your EMA number: ${n}`,
  assignedBody: (t, p, n) => `${p}, your EMA registration is done. Your EMA number is ${n}, and your registration in ${t} shows it now. Keep it: you will need it in every EMA tournament.`,
  closeSubject: (t) => `Registrations of ${t} closed: decide before the draw`,
  closeIntro: (t) => `The registrations of ${t} are closed. Nobody is removed or moved in on their own for a missing EMA number: you decide who stays and who comes in from the waiting list, and then you make the draw. If someone with a place cancels before the draw, the first of the waiting list still takes the place.`,
  closeEmaPending: "Still without an EMA number (the draw waits until each of them has one or leaves; talk to them or remove them):",
  closeWaiting: "Waiting list, in order:",
  closePlaces: (c, m) => (m == null ? `People with a place: ${c}.` : `Places taken: ${c} of ${m}.`),
  closeOpenAdmin: "Open the registrations",
  orgSentSubject: (t, p) => `EMA number received in ${t}: ${p}`,
  orgSentBody: (t, p, n, r) => `${p} wrote the EMA number ${n} in the registration of ${t}. In the EMA registry, ${n} is ${r}. The registration shows it now. If it is wrong, change it in Registrations.`,
};

const es: Texts = {
  pending: (d) => `Tu número EMA está pendiente y de momento tu plaza está asegurada. Solo la federación de tu país puede darte de alta en la EMA. Escribe tú a tu federación, de forma privada, para pedir tu alta en la EMA, y dale los datos que te pida. Cuando tengas tu número EMA, escríbelo en tu inscripción con el enlace de abajo. Si no lo tienes cuando se cierren las inscripciones${d ? ` (${d})` : ""}, la organización decidirá si mantienes tu plaza.`,
  requestSubject: (t, p) => `Inscripción con número EMA pendiente en ${t}: ${p}`,
  requestBody: (t, p) => `${p} se ha inscrito en ${t} sin número EMA y tiene la plaza asegurada. Solo la federación del país de la persona puede darle de alta en la EMA: la persona la pide en privado y escribe el número en su inscripción. Si no lo tiene cuando se cierren las inscripciones, no pasa nada solo: tú decides si sigue.`,
  requestHint: "Cuando la persona escriba el número en su inscripción, te llegará un correo para comprobarlo. Si te lo envía a ti, da de alta a la persona en Jugadores EMA de la app de gestión y escribe el número en su inscripción, en Inscripciones. Responde a este correo para escribir a la persona.",
  fieldName: "Nombre",
  fieldCountry: "País",
  fieldEmail: "Email",
  assignedSubject: (t, n) => `Tu número EMA: ${n}`,
  assignedBody: (t, p, n) => `${p}, ya estás dado de alta en la EMA. Tu número EMA es ${n} y tu inscripción en ${t} ya lo muestra. Guárdalo: lo necesitarás en todos los torneos EMA.`,
  closeSubject: (t) => `Inscripciones de ${t} cerradas: decide antes del sorteo`,
  closeIntro: (t) => `Las inscripciones de ${t} se han cerrado. Nadie sale ni entra solo por no tener número EMA: decides tú quién sigue y quién entra de la lista de espera, y después haces el sorteo. Si alguien con plaza se da de baja antes del sorteo, la primera persona de la lista de espera sigue ocupando la plaza.`,
  closeEmaPending: "Aún sin número EMA (el sorteo espera a que cada uno lo tenga o salga; habla con ellos o quítalos):",
  closeWaiting: "Lista de espera, por orden:",
  closePlaces: (c, m) => (m == null ? `Personas con plaza: ${c}.` : `Plazas ocupadas: ${c} de ${m}.`),
  closeOpenAdmin: "Abrir las inscripciones",
  orgSentSubject: (t, p) => `Número EMA recibido en ${t}: ${p}`,
  orgSentBody: (t, p, n, r) => `${p} ha escrito el número EMA ${n} en su inscripción de ${t}. En el registro EMA, ${n} es ${r}. La inscripción ya lo muestra. Si no es correcto, cámbialo en Inscripciones.`,
};

const fr: Texts = {
  pending: (d) => `Votre numéro EMA est en attente et, pour l'instant, votre place est réservée. Seule la fédération de votre pays peut vous inscrire à l'EMA. Écrivez vous-même à votre fédération, en privé, pour demander votre inscription à l'EMA, et donnez-lui les informations qu'elle demande. Quand vous aurez votre numéro EMA, indiquez-le dans votre inscription avec le lien ci-dessous. Si vous ne l'avez pas à la clôture des inscriptions${d ? ` (${d})` : ""}, l'organisation décidera si vous gardez votre place.`,
  requestSubject: (t, p) => `Inscription avec numéro EMA en attente à ${t} : ${p}`,
  requestBody: (t, p) => `${p} s'est inscrit à ${t} sans numéro EMA et sa place est réservée. Seule la fédération du pays de la personne peut l'inscrire à l'EMA : la personne le demande en privé et indique le numéro dans son inscription. Si elle ne l'a pas à la clôture des inscriptions, rien ne se passe automatiquement : c'est vous qui décidez si elle reste.`,
  requestHint: "Quand la personne indique le numéro dans son inscription, vous recevez un e-mail pour le vérifier. Si elle vous l'envoie à vous, ajoutez la personne dans les joueurs EMA de l'app de gestion et écrivez le numéro dans son inscription, dans Inscriptions. Répondez à cet e-mail pour écrire à la personne.",
  fieldName: "Nom",
  fieldCountry: "Pays",
  fieldEmail: "E-mail",
  assignedSubject: (t, n) => `Votre numéro EMA : ${n}`,
  assignedBody: (t, p, n) => `${p}, votre inscription à l'EMA est faite. Votre numéro EMA est ${n} et votre inscription à ${t} l'affiche maintenant. Gardez-le : vous en aurez besoin dans tous les tournois EMA.`,
  closeSubject: (t) => `Inscriptions de ${t} closes : décidez avant le tirage`,
  closeIntro: (t) => `Les inscriptions de ${t} sont closes. Personne ne sort ni n'entre automatiquement faute de numéro EMA : vous décidez qui reste et qui entre depuis la liste d'attente, puis vous faites le tirage. Si une personne avec une place se désiste avant le tirage, la première de la liste d'attente prend toujours la place.`,
  closeEmaPending: "Toujours sans numéro EMA (le tirage attend que chacun l'ait ou sorte ; parlez-leur ou retirez-les) :",
  closeWaiting: "Liste d'attente, dans l'ordre :",
  closePlaces: (c, m) => (m == null ? `Personnes avec une place : ${c}.` : `Places prises : ${c} sur ${m}.`),
  closeOpenAdmin: "Ouvrir les inscriptions",
  orgSentSubject: (t, p) => `Numéro EMA reçu à ${t} : ${p}`,
  orgSentBody: (t, p, n, r) => `${p} a écrit le numéro EMA ${n} dans son inscription à ${t}. Dans le registre EMA, ${n} est ${r}. L'inscription l'affiche maintenant. S'il est faux, changez-le dans Inscriptions.`,
};

const it: Texts = {
  pending: (d) => `Il tuo numero EMA è in attesa e per ora il tuo posto è garantito. Solo la federazione del tuo paese può registrarti all'EMA. Scrivi tu alla tua federazione, in privato, per chiedere la registrazione all'EMA, e dalle i dati che ti chiede. Quando avrai il tuo numero EMA, scrivilo nella tua iscrizione con il link qui sotto. Se non ce l'hai alla chiusura delle iscrizioni${d ? ` (${d})` : ""}, l'organizzazione deciderà se mantieni il posto.`,
  requestSubject: (t, p) => `Iscrizione con numero EMA in attesa a ${t}: ${p}`,
  requestBody: (t, p) => `${p} si è iscritto a ${t} senza numero EMA e ha il posto garantito. Solo la federazione del paese della persona può registrarla all'EMA: la persona la chiede in privato e scrive il numero nella sua iscrizione. Se non ce l'ha alla chiusura delle iscrizioni, non succede nulla da solo: decidi tu se resta.`,
  requestHint: "Quando la persona scrive il numero nella sua iscrizione, ricevi un'email per controllarlo. Se lo manda a te, aggiungi la persona nei giocatori EMA dell'app di gestione e scrivi il numero nella sua iscrizione, in Iscrizioni. Rispondi a questa email per scrivere alla persona.",
  fieldName: "Nome",
  fieldCountry: "Paese",
  fieldEmail: "Email",
  assignedSubject: (t, n) => `Il tuo numero EMA: ${n}`,
  assignedBody: (t, p, n) => `${p}, la tua registrazione all'EMA è fatta. Il tuo numero EMA è ${n} e la tua iscrizione a ${t} ora lo mostra. Conservalo: ti servirà in tutti i tornei EMA.`,
  closeSubject: (t) => `Iscrizioni a ${t} chiuse: decidi prima del sorteggio`,
  closeIntro: (t) => `Le iscrizioni a ${t} sono chiuse. Nessuno esce o entra da solo per la mancanza del numero EMA: decidi tu chi resta e chi entra dalla lista d'attesa, e poi fai il sorteggio. Se qualcuno con un posto si ritira prima del sorteggio, la prima persona della lista d'attesa prende comunque il posto.`,
  closeEmaPending: "Ancora senza numero EMA (il sorteggio aspetta che ognuno lo abbia o esca; parla con loro o toglili):",
  closeWaiting: "Lista d'attesa, in ordine:",
  closePlaces: (c, m) => (m == null ? `Persone con posto: ${c}.` : `Posti occupati: ${c} su ${m}.`),
  closeOpenAdmin: "Apri le iscrizioni",
  orgSentSubject: (t, p) => `Numero EMA ricevuto a ${t}: ${p}`,
  orgSentBody: (t, p, n, r) => `${p} ha scritto il numero EMA ${n} nella sua iscrizione a ${t}. Nel registro EMA, ${n} è ${r}. L'iscrizione ora lo mostra. Se è sbagliato, cambialo in Iscrizioni.`,
};

const de: Texts = {
  pending: (d) => `Deine EMA-Nummer steht noch aus, und dein Platz ist vorerst gesichert. Nur der Verband deines Landes kann dich bei der EMA anmelden. Schreib deinem Verband selbst und privat, um deine Anmeldung bei der EMA zu beantragen, und gib ihm die Daten, die er verlangt. Sobald du deine EMA-Nummer hast, trag sie über den Link unten in deine Anmeldung ein. Wenn du sie bei Anmeldeschluss${d ? ` (${d})` : ""} noch nicht hast, entscheidet die Organisation, ob du deinen Platz behältst.`,
  requestSubject: (t, p) => `Anmeldung mit ausstehender EMA-Nummer für ${t}: ${p}`,
  requestBody: (t, p) => `${p} hat sich ohne EMA-Nummer für ${t} angemeldet, und der Platz ist gesichert. Nur der Verband des Landes der Person kann sie bei der EMA anmelden: Die Person beantragt das privat und trägt die Nummer in ihre Anmeldung ein. Wenn sie sie bei Anmeldeschluss nicht hat, passiert nichts von selbst: Du entscheidest, ob sie bleibt.`,
  requestHint: "Wenn die Person die Nummer in ihre Anmeldung einträgt, bekommst du eine E-Mail, um sie zu prüfen. Schickt sie sie stattdessen dir, lege die Person in den EMA-Spielern der Verwaltungs-App an und trag die Nummer in ihre Anmeldung unter Anmeldungen ein. Antworte auf diese E-Mail, um der Person zu schreiben.",
  fieldName: "Name",
  fieldCountry: "Land",
  fieldEmail: "E-Mail",
  assignedSubject: (t, n) => `Deine EMA-Nummer: ${n}`,
  assignedBody: (t, p, n) => `${p}, deine Anmeldung bei der EMA ist erledigt. Deine EMA-Nummer ist ${n}, und deine Anmeldung für ${t} zeigt sie jetzt. Heb sie auf: Du brauchst sie bei jedem EMA-Turnier.`,
  closeSubject: (t) => `Anmeldung für ${t} geschlossen: Entscheide vor der Auslosung`,
  closeIntro: (t) => `Die Anmeldung für ${t} ist geschlossen. Wegen einer fehlenden EMA-Nummer wird niemand automatisch entfernt oder aufgenommen: Du entscheidest, wer bleibt und wer von der Warteliste nachrückt, und dann machst du die Auslosung. Sagt jemand mit Platz vor der Auslosung ab, rückt die erste Person der Warteliste weiterhin nach.`,
  closeEmaPending: "Noch ohne EMA-Nummer (die Auslosung wartet, bis alle eine haben oder gehen; sprich mit ihnen oder entferne sie):",
  closeWaiting: "Warteliste, in Reihenfolge:",
  closePlaces: (c, m) => (m == null ? `Personen mit Platz: ${c}.` : `Belegte Plätze: ${c} von ${m}.`),
  closeOpenAdmin: "Anmeldungen öffnen",
  orgSentSubject: (t, p) => `EMA-Nummer erhalten für ${t}: ${p}`,
  orgSentBody: (t, p, n, r) => `${p} hat die EMA-Nummer ${n} in die Anmeldung für ${t} eingetragen. Im EMA-Register ist ${n} ${r}. Die Anmeldung zeigt sie jetzt. Falls sie falsch ist, ändere sie unter Anmeldungen.`,
};

const sv: Texts = {
  pending: (d) => `Ditt EMA-nummer saknas än och din plats är säkrad tills vidare. Bara förbundet i ditt land kan registrera dig hos EMA. Skriv själv till ditt förbund, privat, och be om registrering hos EMA, och ge dem de uppgifter de ber om. När du har ditt EMA-nummer skriver du in det i din anmälan via länken nedan. Om du inte har det när anmälan stänger${d ? ` (${d})` : ""} bestämmer organisationen om du får behålla din plats.`,
  requestSubject: (t, p) => `Anmälan med EMA-nummer som saknas till ${t}: ${p}`,
  requestBody: (t, p) => `${p} har anmält sig till ${t} utan EMA-nummer och platsen är säkrad. Bara förbundet i personens land kan registrera personen hos EMA: personen ber om det privat och skriver in numret i sin anmälan. Om hen inte har det när anmälan stänger händer inget av sig självt: du bestämmer om hen får stanna.`,
  requestHint: "När personen skriver in numret i sin anmälan får du ett mejl för att kontrollera det. Om hen skickar det till dig i stället, lägg till personen bland EMA-spelarna i administrationsappen och skriv numret i anmälan under Anmälningar. Svara på det här mejlet för att skriva till personen.",
  fieldName: "Namn",
  fieldCountry: "Land",
  fieldEmail: "E-post",
  assignedSubject: (t, n) => `Ditt EMA-nummer: ${n}`,
  assignedBody: (t, p, n) => `${p}, din registrering hos EMA är klar. Ditt EMA-nummer är ${n} och din anmälan till ${t} visar det nu. Spara det: du behöver det i alla EMA-turneringar.`,
  closeSubject: (t) => `Anmälan till ${t} stängd: bestäm före lottningen`,
  closeIntro: (t) => `Anmälan till ${t} har stängt. Ingen tas bort eller kommer in automatiskt på grund av ett saknat EMA-nummer: du bestämmer vem som stannar och vem som kommer in från väntelistan, och sedan gör du lottningen. Om någon med plats avanmäler sig före lottningen tar den första på väntelistan fortfarande platsen.`,
  closeEmaPending: "Fortfarande utan EMA-nummer (lottningen väntar tills alla har ett eller lämnar; prata med dem eller ta bort dem):",
  closeWaiting: "Väntelista, i ordning:",
  closePlaces: (c, m) => (m == null ? `Personer med plats: ${c}.` : `Tagna platser: ${c} av ${m}.`),
  closeOpenAdmin: "Öppna anmälningarna",
  orgSentSubject: (t, p) => `EMA-nummer mottaget i ${t}: ${p}`,
  orgSentBody: (t, p, n, r) => `${p} har skrivit EMA-numret ${n} i sin anmälan till ${t}. I EMA-registret är ${n} ${r}. Anmälan visar det nu. Om det är fel, ändra det under Anmälningar.`,
};

const nl: Texts = {
  pending: (d) => `Je EMA-nummer ontbreekt nog en je plek is voorlopig gegarandeerd. Alleen de federatie van je land kan je bij de EMA inschrijven. Schrijf zelf, privé, naar je federatie om je inschrijving bij de EMA aan te vragen, en geef ze de gegevens die ze vragen. Zodra je je EMA-nummer hebt, vul je het in bij je inschrijving via de link hieronder. Als je het niet hebt wanneer de inschrijving sluit${d ? ` (${d})` : ""}, beslist de organisatie of je je plek houdt.`,
  requestSubject: (t, p) => `Inschrijving met EMA-nummer onderweg voor ${t}: ${p}`,
  requestBody: (t, p) => `${p} heeft zich zonder EMA-nummer ingeschreven voor ${t} en de plek is gegarandeerd. Alleen de federatie van het land van de persoon kan die bij de EMA inschrijven: de persoon vraagt dat privé aan en vult het nummer in bij de inschrijving. Als die het niet heeft wanneer de inschrijving sluit, gebeurt er niets vanzelf: jij beslist of die blijft.`,
  requestHint: "Als de persoon het nummer invult bij de inschrijving, krijg je een e-mail om het te controleren. Stuurt die het naar jou, voeg de persoon dan toe bij de EMA-spelers van de beheerapp en vul het nummer in bij de inschrijving, onder Inschrijvingen. Beantwoord deze e-mail om de persoon te schrijven.",
  fieldName: "Naam",
  fieldCountry: "Land",
  fieldEmail: "E-mail",
  assignedSubject: (t, n) => `Je EMA-nummer: ${n}`,
  assignedBody: (t, p, n) => `${p}, je inschrijving bij de EMA is klaar. Je EMA-nummer is ${n} en je inschrijving voor ${t} toont het nu. Bewaar het: je hebt het nodig bij elk EMA-toernooi.`,
  closeSubject: (t) => `Inschrijving voor ${t} gesloten: beslis voor de loting`,
  closeIntro: (t) => `De inschrijving voor ${t} is gesloten. Niemand gaat vanzelf weg of komt erbij door een ontbrekend EMA-nummer: jij beslist wie blijft en wie van de wachtlijst binnenkomt, en daarna doe je de loting. Als iemand met een plaats zich voor de loting afmeldt, neemt de eerste van de wachtlijst nog steeds de plaats.`,
  closeEmaPending: "Nog zonder EMA-nummer (de loting wacht tot iedereen er een heeft of vertrekt; praat met ze of haal ze eraf):",
  closeWaiting: "Wachtlijst, op volgorde:",
  closePlaces: (c, m) => (m == null ? `Mensen met een plaats: ${c}.` : `Bezette plaatsen: ${c} van ${m}.`),
  closeOpenAdmin: "Open de inschrijvingen",
  orgSentSubject: (t, p) => `EMA-nummer ontvangen voor ${t}: ${p}`,
  orgSentBody: (t, p, n, r) => `${p} heeft het EMA-nummer ${n} ingevuld bij de inschrijving voor ${t}. In het EMA-register is ${n} ${r}. De inschrijving toont het nu. Als het niet klopt, wijzig het onder Inschrijvingen.`,
};

const ru: Texts = {
  pending: (d) => `Ваш номер EMA ожидается, и пока место за вами закреплено. Зарегистрировать вас в EMA может только федерация вашей страны. Напишите в свою федерацию сами, в частном порядке, с просьбой зарегистрировать вас в EMA, и передайте ей данные, которые она попросит. Когда у вас будет номер EMA, впишите его в свою регистрацию по ссылке ниже. Если к закрытию регистрации${d ? ` (${d})` : ""} номера не будет, организаторы решат, сохранить ли за вами место.`,
  requestSubject: (t, p) => `Регистрация с ожидаемым номером EMA на ${t}: ${p}`,
  requestBody: (t, p) => `${p} зарегистрировался на ${t} без номера EMA, место закреплено. Зарегистрировать человека в EMA может только федерация его страны: он запрашивает это в частном порядке и вписывает номер в свою регистрацию. Если к закрытию регистрации номера не будет, само ничего не произойдёт: вы решаете, остаётся ли он.`,
  requestHint: "Когда человек впишет номер в свою регистрацию, вы получите письмо для проверки. Если он пришлёт номер вам, добавьте человека в игроков EMA в приложении управления и впишите номер в его регистрацию в разделе «Регистрации». Ответьте на это письмо, чтобы написать человеку.",
  fieldName: "Имя",
  fieldCountry: "Страна",
  fieldEmail: "Email",
  assignedSubject: (t, n) => `Ваш номер EMA: ${n}`,
  assignedBody: (t, p, n) => `${p}, ваша регистрация в EMA готова. Ваш номер EMA — ${n}, и ваша регистрация на ${t} теперь его показывает. Сохраните его: он понадобится на каждом турнире EMA.`,
  closeSubject: (t) => `Регистрация на ${t} закрыта: решите до жеребьёвки`,
  closeIntro: (t) => `Регистрация на ${t} закрыта. Из-за отсутствия номера EMA никто не выбывает и не проходит автоматически: вы решаете, кто остаётся и кто проходит из листа ожидания, а затем проводите жеребьёвку. Если кто-то с местом откажется до жеребьёвки, место по-прежнему займёт первый из листа ожидания.`,
  closeEmaPending: "Всё ещё без номера EMA (жеребьёвка ждёт, пока у каждого не появится номер или он не выбудет; поговорите с ними или уберите их):",
  closeWaiting: "Лист ожидания, по порядку:",
  closePlaces: (c, m) => (m == null ? `Участников с местом: ${c}.` : `Занято мест: ${c} из ${m}.`),
  closeOpenAdmin: "Открыть регистрации",
  orgSentSubject: (t, p) => `Получен номер EMA на ${t}: ${p}`,
  orgSentBody: (t, p, n, r) => `${p} вписал номер EMA ${n} в регистрацию на ${t}. В реестре EMA номер ${n} — это ${r}. Регистрация теперь его показывает. Если он неверный, измените его в разделе «Регистрация».`,
};

const TEXTS: Record<Language, Texts> = { en, es, fr, it, de, sv, nl, ru };

/** The paragraph of the registration emails of a person whose EMA number is pending. */
export function emaPendingParagraph(language: Language, p: { closesOn: string | null }): string {
  return TEXTS[language].pending(p.closesOn);
}

/** The organization learns that a person without an EMA number has a place, and that the person asks for the number. */
export function emaRequestEmail(
  language: Language,
  p: { tournament: string; person: string; country: string; email: string },
): BuiltRegistrationEmail {
  const t = TEXTS[language];
  const lines = [`${t.fieldName}: ${p.person}`, `${t.fieldCountry}: ${p.country || "—"}`, `${t.fieldEmail}: ${p.email || "—"}`];
  return build({
    subject: t.requestSubject(p.tournament, p.person),
    paragraphs: [t.requestBody(p.tournament, p.person), lines.join("\n"), t.requestHint],
  });
}

/** The EMA number of the person arrived: it gets the number, and the link of its registration. */
export function emaAssignedEmail(language: Language, p: { tournament: string; person: string; emaId: string; link: string }): BuiltRegistrationEmail {
  const t = TEXTS[language];
  return build({
    subject: t.assignedSubject(p.tournament, p.emaId),
    paragraphs: [t.assignedBody(p.tournament, p.person, p.emaId)],
    action: { label: manageActionLabel(language), link: p.link },
  });
}

/** One person of the list for the email of the close: who still has no EMA number, and the email. */
export type CloseReportPerson = { label: string; email: string };

/**
 * The registrations closed (Ernesto, 2026-12-02): nobody is removed for a missing EMA number; the organizer decides. The
 * organization gets who still has no EMA number and the waiting list in order, with the counts.
 */
export function organizationCloseReportEmail(
  language: Language,
  p: { tournament: string; emaPending: CloseReportPerson[]; waiting: string[]; confirmed: number; places: number | null; link: string },
): BuiltRegistrationEmail {
  const t = TEXTS[language];
  const paragraphs = [t.closeIntro(p.tournament)];
  if (p.emaPending.length > 0) {
    const lines = p.emaPending.map((person) => `• ${person.label}${person.email ? ` · ${person.email}` : ""}`);
    paragraphs.push(`${t.closeEmaPending}\n${lines.join("\n")}`);
  }
  if (p.waiting.length > 0) paragraphs.push(`${t.closeWaiting}\n${p.waiting.map((person, index) => `${index + 1}. ${person}`).join("\n")}`);
  paragraphs.push(t.closePlaces(p.confirmed, p.places));
  return build({ subject: t.closeSubject(p.tournament), paragraphs, action: { label: t.closeOpenAdmin, link: p.link } });
}

/** The person wrote its new EMA number: the organization checks it against the name of the registry. */
export function organizationEmaSentEmail(
  language: Language,
  p: { tournament: string; person: string; emaId: string; registryName: string },
): BuiltRegistrationEmail {
  const t = TEXTS[language];
  return build({
    subject: t.orgSentSubject(p.tournament, p.person),
    paragraphs: [t.orgSentBody(p.tournament, p.person, p.emaId, p.registryName)],
  });
}
