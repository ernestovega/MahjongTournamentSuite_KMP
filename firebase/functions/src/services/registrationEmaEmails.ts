import type { Language } from "./i18n";
import { build, manageActionLabel, type BuiltRegistrationEmail } from "./registrationEmails";

/**
 * The emails of a registration without an EMA number (docs/registrations.md, "Without an EMA number"), in the eight
 * languages of the apps. The person gets them in the language of the app that registered it, the organization in the
 * language of the host country of the tournament.
 */
type Texts = {
  /** The person lives in the country of the tournament: the organization asks its federation for the number. */
  pendingSame: string;
  /** The person is from another country: it gets the number itself, before [closesOn] when there is one. */
  pendingOther: (closesOn: string | null) => string;
  requestSubject: (t: string, person: string) => string;
  requestBodySame: (t: string, person: string) => string;
  requestBodyOther: (t: string, person: string) => string;
  requestHint: string;
  fieldName: string;
  fieldCountry: string;
  fieldEmail: string;
  fieldNationalId: string;
  fieldAddress: string;
  fieldPostalCode: string;
  fieldPhone: string;
  fieldPhoto: string;
  noPhoto: string;
  assignedSubject: (t: string, emaId: string) => string;
  assignedBody: (t: string, person: string, emaId: string) => string;
  removedSubject: (t: string) => string;
  removedBody: (t: string, contact: string) => string;
  orgRemovedSubject: (t: string) => string;
  orgRemovedBody: string;
  orgSentSubject: (t: string, person: string) => string;
  orgSentBody: (t: string, person: string, emaId: string, registryName: string) => string;
};

const en: Texts = {
  pendingSame: "Your EMA number is pending, and your place is kept. The organization will send your details to the federation to register you at the EMA. When the registration arrives, we will write to you with your EMA number, and your registration will show it.",
  pendingOther: (d) => `Your EMA number is pending, and your place is kept for now. Only the federation of your own country can register you at the EMA, and this tournament is in another country, so the organization cannot do it. Ask your local association, or your federation directly, for your EMA number. When you have it, write it in your registration with the link below, or send it to the organization. If you do not have it when the registrations close${d ? ` (${d})` : ""}, you will be removed from the list of participants.`,
  requestSubject: (t, p) => `Registration with EMA number pending in ${t}: ${p}`,
  requestBodySame: (t, p) => `${p} registered in ${t} without an EMA number, and the place is kept. The person is from the country of the tournament: send these details to the federation to register the person at the EMA.`,
  requestBodyOther: (t, p) => `${p} registered in ${t} without an EMA number, and the place is kept. The person is from another country, so only their own federation can register them: the person must get the number through their association or federation. If they do not have it when the registrations close, the registration is removed on its own.`,
  requestHint: "When the number arrives, add the person in EMA players of the management app and write the number in the registration, in Registrations. The person gets an email with the number. Reply to this email to write to the person.",
  fieldName: "Name",
  fieldCountry: "Country",
  fieldEmail: "Email",
  fieldNationalId: "National ID",
  fieldAddress: "Address",
  fieldPostalCode: "Postal code",
  fieldPhone: "Phone number",
  fieldPhoto: "Photo",
  noPhoto: "none",
  assignedSubject: (t, n) => `Your EMA number: ${n}`,
  assignedBody: (t, p, n) => `${p}, your EMA registration is done. Your EMA number is ${n}, and your registration in ${t} shows it now. Keep it: you will need it in every EMA tournament.`,
  removedSubject: (t) => `Your registration in ${t} was removed`,
  removedBody: (t, c) => `The registrations of ${t} are closed and your EMA number did not arrive, so your registration was removed. If you have the number, write to ${c}.`,
  orgRemovedSubject: (t) => `Registrations without EMA number removed in ${t}`,
  orgRemovedBody: "The registrations are closed. These people from other countries had no EMA number yet, so their registration was removed and an email told them:",
  orgSentSubject: (t, p) => `EMA number received in ${t}: ${p}`,
  orgSentBody: (t, p, n, r) => `${p} wrote the EMA number ${n} in the registration of ${t}. In the EMA registry, ${n} is ${r}. The registration shows it now. If it is wrong, change it in Registrations.`,
};

const es: Texts = {
  pendingSame: "Tu número EMA está pendiente y tu plaza está asegurada. La organización enviará tus datos a la federación para darte de alta en la EMA. Cuando llegue el alta, te escribiremos con tu número EMA y tu inscripción lo mostrará.",
  pendingOther: (d) => `Tu número EMA está pendiente y de momento tu plaza está asegurada. Solo la federación de tu propio país puede darte de alta en la EMA y este torneo es en otro país, así que la organización no puede hacerlo. Pide tu número EMA a tu asociación local o directamente a tu federación. Cuando lo tengas, escríbelo en tu inscripción con el enlace de abajo o envíaselo a la organización. Si no lo tienes cuando se cierren las inscripciones${d ? ` (${d})` : ""}, se te quitará de la lista de participantes.`,
  requestSubject: (t, p) => `Inscripción con número EMA pendiente en ${t}: ${p}`,
  requestBodySame: (t, p) => `${p} se ha inscrito en ${t} sin número EMA y tiene la plaza asegurada. Es del país del torneo: envía estos datos a la federación para darle de alta en la EMA.`,
  requestBodyOther: (t, p) => `${p} se ha inscrito en ${t} sin número EMA y tiene la plaza asegurada. Es de otro país, así que solo su propia federación puede darle de alta: tiene que conseguir el número con su asociación o su federación. Si no lo tiene cuando se cierren las inscripciones, la inscripción se quita sola.`,
  requestHint: "Cuando llegue el número, da de alta a la persona en Jugadores EMA de la app de gestión y escribe el número en su inscripción, en Inscripciones. La persona recibe un correo con el número. Responde a este correo para escribir a la persona.",
  fieldName: "Nombre",
  fieldCountry: "País",
  fieldEmail: "Email",
  fieldNationalId: "DNI / documento de identidad",
  fieldAddress: "Dirección",
  fieldPostalCode: "Código postal",
  fieldPhone: "Teléfono",
  fieldPhoto: "Foto",
  noPhoto: "ninguna",
  assignedSubject: (t, n) => `Tu número EMA: ${n}`,
  assignedBody: (t, p, n) => `${p}, ya estás dado de alta en la EMA. Tu número EMA es ${n} y tu inscripción en ${t} ya lo muestra. Guárdalo: lo necesitarás en todos los torneos EMA.`,
  removedSubject: (t) => `Se ha quitado tu inscripción en ${t}`,
  removedBody: (t, c) => `Las inscripciones de ${t} se han cerrado y no ha llegado tu número EMA, así que se ha quitado tu inscripción. Si ya tienes el número, escribe a ${c}.`,
  orgRemovedSubject: (t) => `Inscripciones sin número EMA quitadas en ${t}`,
  orgRemovedBody: "Las inscripciones se han cerrado. Estas personas de otros países aún no tenían número EMA, así que se ha quitado su inscripción y les ha llegado un correo:",
  orgSentSubject: (t, p) => `Número EMA recibido en ${t}: ${p}`,
  orgSentBody: (t, p, n, r) => `${p} ha escrito el número EMA ${n} en su inscripción de ${t}. En el registro EMA, ${n} es ${r}. La inscripción ya lo muestra. Si no es correcto, cámbialo en Inscripciones.`,
};

const fr: Texts = {
  pendingSame: "Votre numéro EMA est en attente et votre place est réservée. L'organisation enverra vos données à la fédération pour vous inscrire à l'EMA. Quand l'inscription arrivera, nous vous écrirons avec votre numéro EMA et votre inscription l'affichera.",
  pendingOther: (d) => `Votre numéro EMA est en attente et, pour l'instant, votre place est réservée. Seule la fédération de votre propre pays peut vous inscrire à l'EMA et ce tournoi a lieu dans un autre pays : l'organisation ne peut donc pas le faire. Demandez votre numéro EMA à votre association locale ou directement à votre fédération. Quand vous l'aurez, écrivez-le dans votre inscription avec le lien ci-dessous ou envoyez-le à l'organisation. Si vous ne l'avez pas à la clôture des inscriptions${d ? ` (${d})` : ""}, vous serez retiré de la liste des participants.`,
  requestSubject: (t, p) => `Inscription avec numéro EMA en attente à ${t} : ${p}`,
  requestBodySame: (t, p) => `${p} s'est inscrit à ${t} sans numéro EMA et sa place est réservée. La personne est du pays du tournoi : envoyez ces données à la fédération pour l'inscrire à l'EMA.`,
  requestBodyOther: (t, p) => `${p} s'est inscrit à ${t} sans numéro EMA et sa place est réservée. La personne est d'un autre pays, donc seule sa propre fédération peut l'inscrire : elle doit obtenir le numéro auprès de son association ou de sa fédération. Si elle ne l'a pas à la clôture des inscriptions, l'inscription est retirée automatiquement.`,
  requestHint: "Quand le numéro arrive, ajoutez la personne dans les joueurs EMA de l'app de gestion et écrivez le numéro dans son inscription, dans Inscriptions. La personne reçoit un e-mail avec le numéro. Répondez à cet e-mail pour écrire à la personne.",
  fieldName: "Nom",
  fieldCountry: "Pays",
  fieldEmail: "E-mail",
  fieldNationalId: "Numéro de pièce d'identité",
  fieldAddress: "Adresse",
  fieldPostalCode: "Code postal",
  fieldPhone: "Téléphone",
  fieldPhoto: "Photo",
  noPhoto: "aucune",
  assignedSubject: (t, n) => `Votre numéro EMA : ${n}`,
  assignedBody: (t, p, n) => `${p}, votre inscription à l'EMA est faite. Votre numéro EMA est ${n} et votre inscription à ${t} l'affiche maintenant. Gardez-le : vous en aurez besoin dans tous les tournois EMA.`,
  removedSubject: (t) => `Votre inscription à ${t} a été retirée`,
  removedBody: (t, c) => `Les inscriptions de ${t} sont closes et votre numéro EMA n'est pas arrivé : votre inscription a donc été retirée. Si vous avez le numéro, écrivez à ${c}.`,
  orgRemovedSubject: (t) => `Inscriptions sans numéro EMA retirées à ${t}`,
  orgRemovedBody: "Les inscriptions sont closes. Ces personnes d'autres pays n'avaient pas encore de numéro EMA : leur inscription a été retirée et elles ont reçu un e-mail :",
  orgSentSubject: (t, p) => `Numéro EMA reçu à ${t} : ${p}`,
  orgSentBody: (t, p, n, r) => `${p} a écrit le numéro EMA ${n} dans son inscription à ${t}. Dans le registre EMA, ${n} est ${r}. L'inscription l'affiche maintenant. S'il est faux, changez-le dans Inscriptions.`,
};

const it: Texts = {
  pendingSame: "Il tuo numero EMA è in attesa e il tuo posto è garantito. L'organizzazione invierà i tuoi dati alla federazione per registrarti all'EMA. Quando arriverà la registrazione, ti scriveremo con il tuo numero EMA e la tua iscrizione lo mostrerà.",
  pendingOther: (d) => `Il tuo numero EMA è in attesa e per ora il tuo posto è garantito. Solo la federazione del tuo paese può registrarti all'EMA e questo torneo si svolge in un altro paese, quindi l'organizzazione non può farlo. Chiedi il tuo numero EMA alla tua associazione locale o direttamente alla tua federazione. Quando lo avrai, scrivilo nella tua iscrizione con il link qui sotto o invialo all'organizzazione. Se non lo avrai alla chiusura delle iscrizioni${d ? ` (${d})` : ""}, sarai tolto dalla lista dei partecipanti.`,
  requestSubject: (t, p) => `Iscrizione con numero EMA in attesa a ${t}: ${p}`,
  requestBodySame: (t, p) => `${p} si è iscritto a ${t} senza numero EMA e ha il posto garantito. La persona è del paese del torneo: invia questi dati alla federazione per registrarla all'EMA.`,
  requestBodyOther: (t, p) => `${p} si è iscritto a ${t} senza numero EMA e ha il posto garantito. La persona è di un altro paese, quindi solo la sua federazione può registrarla: deve ottenere il numero tramite la sua associazione o federazione. Se non lo ha alla chiusura delle iscrizioni, l'iscrizione viene tolta da sola.`,
  requestHint: "Quando arriva il numero, aggiungi la persona nei giocatori EMA dell'app di gestione e scrivi il numero nella sua iscrizione, in Iscrizioni. La persona riceve un'email con il numero. Rispondi a questa email per scrivere alla persona.",
  fieldName: "Nome",
  fieldCountry: "Paese",
  fieldEmail: "Email",
  fieldNationalId: "Numero del documento d'identità",
  fieldAddress: "Indirizzo",
  fieldPostalCode: "CAP",
  fieldPhone: "Telefono",
  fieldPhoto: "Foto",
  noPhoto: "nessuna",
  assignedSubject: (t, n) => `Il tuo numero EMA: ${n}`,
  assignedBody: (t, p, n) => `${p}, la tua registrazione all'EMA è fatta. Il tuo numero EMA è ${n} e la tua iscrizione a ${t} ora lo mostra. Conservalo: ti servirà in tutti i tornei EMA.`,
  removedSubject: (t) => `La tua iscrizione a ${t} è stata tolta`,
  removedBody: (t, c) => `Le iscrizioni di ${t} sono chiuse e il tuo numero EMA non è arrivato, quindi la tua iscrizione è stata tolta. Se hai il numero, scrivi a ${c}.`,
  orgRemovedSubject: (t) => `Iscrizioni senza numero EMA tolte a ${t}`,
  orgRemovedBody: "Le iscrizioni sono chiuse. Queste persone di altri paesi non avevano ancora un numero EMA, quindi la loro iscrizione è stata tolta e hanno ricevuto un'email:",
  orgSentSubject: (t, p) => `Numero EMA ricevuto a ${t}: ${p}`,
  orgSentBody: (t, p, n, r) => `${p} ha scritto il numero EMA ${n} nella sua iscrizione a ${t}. Nel registro EMA, ${n} è ${r}. L'iscrizione ora lo mostra. Se è sbagliato, cambialo in Iscrizioni.`,
};

const de: Texts = {
  pendingSame: "Deine EMA-Nummer steht noch aus, und dein Platz ist gesichert. Die Organisation schickt deine Daten an den Verband, damit er dich bei der EMA anmeldet. Sobald die Anmeldung da ist, schreiben wir dir deine EMA-Nummer, und deine Anmeldung zeigt sie.",
  pendingOther: (d) => `Deine EMA-Nummer steht noch aus, und dein Platz ist vorerst gesichert. Nur der Verband deines eigenen Landes kann dich bei der EMA anmelden, und dieses Turnier findet in einem anderen Land statt, daher kann die Organisation das nicht tun. Frag deinen örtlichen Verein oder direkt deinen Verband nach deiner EMA-Nummer. Sobald du sie hast, trag sie über den Link unten in deine Anmeldung ein oder schick sie der Organisation. Hast du sie beim Anmeldeschluss${d ? ` (${d})` : ""} nicht, wirst du von der Teilnehmerliste entfernt.`,
  requestSubject: (t, p) => `Anmeldung mit ausstehender EMA-Nummer für ${t}: ${p}`,
  requestBodySame: (t, p) => `${p} hat sich ohne EMA-Nummer für ${t} angemeldet, und der Platz ist gesichert. Die Person ist aus dem Land des Turniers: Schick diese Daten an den Verband, damit er sie bei der EMA anmeldet.`,
  requestBodyOther: (t, p) => `${p} hat sich ohne EMA-Nummer für ${t} angemeldet, und der Platz ist gesichert. Die Person ist aus einem anderen Land, daher kann nur ihr eigener Verband sie anmelden: Sie muss die Nummer über ihren Verein oder Verband bekommen. Hat sie sie beim Anmeldeschluss nicht, wird die Anmeldung automatisch entfernt.`,
  requestHint: "Sobald die Nummer da ist, lege die Person in den EMA-Spielern der Verwaltungs-App an und trag die Nummer in ihre Anmeldung unter Anmeldungen ein. Die Person bekommt eine E-Mail mit der Nummer. Antworte auf diese E-Mail, um der Person zu schreiben.",
  fieldName: "Name",
  fieldCountry: "Land",
  fieldEmail: "E-Mail",
  fieldNationalId: "Ausweisnummer",
  fieldAddress: "Adresse",
  fieldPostalCode: "Postleitzahl",
  fieldPhone: "Telefon",
  fieldPhoto: "Foto",
  noPhoto: "keins",
  assignedSubject: (t, n) => `Deine EMA-Nummer: ${n}`,
  assignedBody: (t, p, n) => `${p}, deine Anmeldung bei der EMA ist erledigt. Deine EMA-Nummer ist ${n}, und deine Anmeldung für ${t} zeigt sie jetzt. Heb sie auf: Du brauchst sie bei jedem EMA-Turnier.`,
  removedSubject: (t) => `Deine Anmeldung für ${t} wurde entfernt`,
  removedBody: (t, c) => `Die Anmeldung für ${t} ist geschlossen und deine EMA-Nummer ist nicht angekommen, daher wurde deine Anmeldung entfernt. Wenn du die Nummer hast, schreib an ${c}.`,
  orgRemovedSubject: (t) => `Anmeldungen ohne EMA-Nummer für ${t} entfernt`,
  orgRemovedBody: "Die Anmeldung ist geschlossen. Diese Personen aus anderen Ländern hatten noch keine EMA-Nummer, daher wurde ihre Anmeldung entfernt, und sie haben eine E-Mail bekommen:",
  orgSentSubject: (t, p) => `EMA-Nummer erhalten für ${t}: ${p}`,
  orgSentBody: (t, p, n, r) => `${p} hat die EMA-Nummer ${n} in die Anmeldung für ${t} eingetragen. Im EMA-Register ist ${n} ${r}. Die Anmeldung zeigt sie jetzt. Falls sie falsch ist, ändere sie unter Anmeldungen.`,
};

const sv: Texts = {
  pendingSame: "Ditt EMA-nummer är på väg och din plats är säkrad. Organisationen skickar dina uppgifter till förbundet för att registrera dig hos EMA. När registreringen kommer skriver vi till dig med ditt EMA-nummer, och din anmälan visar det.",
  pendingOther: (d) => `Ditt EMA-nummer saknas än och din plats är säkrad tills vidare. Bara förbundet i ditt eget land kan registrera dig hos EMA, och den här turneringen är i ett annat land, så organisationen kan inte göra det. Be din lokala förening, eller ditt förbund direkt, om ditt EMA-nummer. När du har det, skriv in det i din anmälan med länken nedan eller skicka det till organisationen. Om du inte har det när anmälan stänger${d ? ` (${d})` : ""} tas du bort från deltagarlistan.`,
  requestSubject: (t, p) => `Anmälan med EMA-nummer som saknas till ${t}: ${p}`,
  requestBodySame: (t, p) => `${p} har anmält sig till ${t} utan EMA-nummer och platsen är säkrad. Personen är från turneringens land: skicka de här uppgifterna till förbundet för att registrera personen hos EMA.`,
  requestBodyOther: (t, p) => `${p} har anmält sig till ${t} utan EMA-nummer och platsen är säkrad. Personen är från ett annat land, så bara det egna förbundet kan registrera personen: hen måste få numret via sin förening eller sitt förbund. Om hen inte har det när anmälan stänger tas anmälan bort automatiskt.`,
  requestHint: "När numret kommer, lägg till personen bland EMA-spelarna i administrationsappen och skriv numret i anmälan under Anmälningar. Personen får ett mejl med numret. Svara på det här mejlet för att skriva till personen.",
  fieldName: "Namn",
  fieldCountry: "Land",
  fieldEmail: "E-post",
  fieldNationalId: "ID-nummer",
  fieldAddress: "Adress",
  fieldPostalCode: "Postnummer",
  fieldPhone: "Telefon",
  fieldPhoto: "Foto",
  noPhoto: "inget",
  assignedSubject: (t, n) => `Ditt EMA-nummer: ${n}`,
  assignedBody: (t, p, n) => `${p}, din registrering hos EMA är klar. Ditt EMA-nummer är ${n} och din anmälan till ${t} visar det nu. Spara det: du behöver det i alla EMA-turneringar.`,
  removedSubject: (t) => `Din anmälan till ${t} har tagits bort`,
  removedBody: (t, c) => `Anmälan till ${t} har stängt och ditt EMA-nummer kom inte, så din anmälan har tagits bort. Om du har numret, skriv till ${c}.`,
  orgRemovedSubject: (t) => `Anmälningar utan EMA-nummer borttagna i ${t}`,
  orgRemovedBody: "Anmälan har stängt. De här personerna från andra länder hade inget EMA-nummer än, så deras anmälan har tagits bort och de har fått ett mejl:",
  orgSentSubject: (t, p) => `EMA-nummer mottaget i ${t}: ${p}`,
  orgSentBody: (t, p, n, r) => `${p} har skrivit EMA-numret ${n} i sin anmälan till ${t}. I EMA-registret är ${n} ${r}. Anmälan visar det nu. Om det är fel, ändra det under Anmälningar.`,
};

const nl: Texts = {
  pendingSame: "Je EMA-nummer is nog onderweg en je plek is gegarandeerd. De organisatie stuurt je gegevens naar de federatie om je bij de EMA in te schrijven. Als de inschrijving binnen is, sturen we je je EMA-nummer en toont je inschrijving het.",
  pendingOther: (d) => `Je EMA-nummer ontbreekt nog en je plek is voorlopig gegarandeerd. Alleen de federatie van je eigen land kan je bij de EMA inschrijven, en dit toernooi is in een ander land, dus de organisatie kan dat niet doen. Vraag je EMA-nummer aan je lokale vereniging of direct aan je federatie. Als je het hebt, vul het in je inschrijving in met de link hieronder of stuur het naar de organisatie. Als je het niet hebt wanneer de inschrijving sluit${d ? ` (${d})` : ""}, word je van de deelnemerslijst gehaald.`,
  requestSubject: (t, p) => `Inschrijving met EMA-nummer onderweg voor ${t}: ${p}`,
  requestBodySame: (t, p) => `${p} heeft zich zonder EMA-nummer ingeschreven voor ${t} en de plek is gegarandeerd. De persoon komt uit het land van het toernooi: stuur deze gegevens naar de federatie om de persoon bij de EMA in te schrijven.`,
  requestBodyOther: (t, p) => `${p} heeft zich zonder EMA-nummer ingeschreven voor ${t} en de plek is gegarandeerd. De persoon komt uit een ander land, dus alleen de eigen federatie kan de persoon inschrijven: die moet het nummer via de eigen vereniging of federatie krijgen. Als het er niet is wanneer de inschrijving sluit, wordt de inschrijving vanzelf verwijderd.`,
  requestHint: "Als het nummer binnen is, voeg de persoon toe bij de EMA-spelers van de beheerapp en vul het nummer in bij de inschrijving, onder Inschrijvingen. De persoon krijgt een e-mail met het nummer. Beantwoord deze e-mail om de persoon te schrijven.",
  fieldName: "Naam",
  fieldCountry: "Land",
  fieldEmail: "E-mail",
  fieldNationalId: "Identiteitsnummer",
  fieldAddress: "Adres",
  fieldPostalCode: "Postcode",
  fieldPhone: "Telefoon",
  fieldPhoto: "Foto",
  noPhoto: "geen",
  assignedSubject: (t, n) => `Je EMA-nummer: ${n}`,
  assignedBody: (t, p, n) => `${p}, je inschrijving bij de EMA is klaar. Je EMA-nummer is ${n} en je inschrijving voor ${t} toont het nu. Bewaar het: je hebt het nodig bij elk EMA-toernooi.`,
  removedSubject: (t) => `Je inschrijving voor ${t} is verwijderd`,
  removedBody: (t, c) => `De inschrijving voor ${t} is gesloten en je EMA-nummer is niet binnengekomen, dus je inschrijving is verwijderd. Als je het nummer hebt, schrijf naar ${c}.`,
  orgRemovedSubject: (t) => `Inschrijvingen zonder EMA-nummer verwijderd bij ${t}`,
  orgRemovedBody: "De inschrijving is gesloten. Deze personen uit andere landen hadden nog geen EMA-nummer, dus hun inschrijving is verwijderd en ze hebben een e-mail gekregen:",
  orgSentSubject: (t, p) => `EMA-nummer ontvangen voor ${t}: ${p}`,
  orgSentBody: (t, p, n, r) => `${p} heeft het EMA-nummer ${n} ingevuld bij de inschrijving voor ${t}. In het EMA-register is ${n} ${r}. De inschrijving toont het nu. Als het niet klopt, wijzig het onder Inschrijvingen.`,
};

const ru: Texts = {
  pendingSame: "Ваш номер EMA ожидается, а место за вами закреплено. Организаторы отправят ваши данные в федерацию, чтобы зарегистрировать вас в EMA. Когда регистрация придёт, мы напишем вам ваш номер EMA, и он появится в вашей регистрации.",
  pendingOther: (d) => `Ваш номер EMA ожидается, и пока место за вами закреплено. Зарегистрировать вас в EMA может только федерация вашей страны, а этот турнир проходит в другой стране, поэтому организаторы не могут это сделать. Попросите номер EMA в своей местной ассоциации или напрямую в федерации. Когда он у вас будет, впишите его в регистрацию по ссылке ниже или отправьте организаторам. Если на момент закрытия регистрации${d ? ` (${d})` : ""} номера не будет, вас уберут из списка участников.`,
  requestSubject: (t, p) => `Регистрация с ожидаемым номером EMA на ${t}: ${p}`,
  requestBodySame: (t, p) => `${p} зарегистрировался на ${t} без номера EMA, место закреплено. Человек из страны турнира: отправьте эти данные в федерацию, чтобы зарегистрировать его в EMA.`,
  requestBodyOther: (t, p) => `${p} зарегистрировался на ${t} без номера EMA, место закреплено. Человек из другой страны, поэтому зарегистрировать его может только его федерация: он должен получить номер через свою ассоциацию или федерацию. Если номера не будет на момент закрытия регистрации, регистрация удалится автоматически.`,
  requestHint: "Когда номер придёт, добавьте человека в игроков EMA в приложении управления и впишите номер в его регистрацию в разделе «Регистрация». Человек получит письмо с номером. Ответьте на это письмо, чтобы написать человеку.",
  fieldName: "Имя",
  fieldCountry: "Страна",
  fieldEmail: "Email",
  fieldNationalId: "Номер удостоверения личности",
  fieldAddress: "Адрес",
  fieldPostalCode: "Почтовый индекс",
  fieldPhone: "Телефон",
  fieldPhoto: "Фото",
  noPhoto: "нет",
  assignedSubject: (t, n) => `Ваш номер EMA: ${n}`,
  assignedBody: (t, p, n) => `${p}, ваша регистрация в EMA готова. Ваш номер EMA — ${n}, и ваша регистрация на ${t} теперь его показывает. Сохраните его: он понадобится на каждом турнире EMA.`,
  removedSubject: (t) => `Ваша регистрация на ${t} удалена`,
  removedBody: (t, c) => `Регистрация на ${t} закрыта, а ваш номер EMA так и не пришёл, поэтому ваша регистрация удалена. Если номер у вас есть, напишите на ${c}.`,
  orgRemovedSubject: (t) => `Регистрации без номера EMA удалены на ${t}`,
  orgRemovedBody: "Регистрация закрыта. У этих людей из других стран ещё не было номера EMA, поэтому их регистрация удалена, и они получили письмо:",
  orgSentSubject: (t, p) => `Получен номер EMA на ${t}: ${p}`,
  orgSentBody: (t, p, n, r) => `${p} вписал номер EMA ${n} в регистрацию на ${t}. В реестре EMA номер ${n} — это ${r}. Регистрация теперь его показывает. Если он неверный, измените его в разделе «Регистрация».`,
};

const TEXTS: Record<Language, Texts> = { en, es, fr, it, de, sv, nl, ru };

/** The details for the EMA registration, which only the organizers see. */
export type EmaRequestDetails = {
  nationalId: string;
  address: string;
  postalCode: string;
  phone: string;
  photoUrl: string | null;
};

/** The paragraph of the registration emails of a person whose EMA number is pending. */
export function emaPendingParagraph(language: Language, p: { selfManaged: boolean; closesOn: string | null }): string {
  const t = TEXTS[language];
  return p.selfManaged ? t.pendingOther(p.closesOn) : t.pendingSame;
}

/** The organization gets the person, and for the country of the tournament the details for the federation. */
export function emaRequestEmail(
  language: Language,
  p: { tournament: string; person: string; country: string; email: string; selfManaged: boolean; details: EmaRequestDetails | null },
): BuiltRegistrationEmail {
  const t = TEXTS[language];
  const lines = [`${t.fieldName}: ${p.person}`, `${t.fieldCountry}: ${p.country || "—"}`, `${t.fieldEmail}: ${p.email || "—"}`];
  if (p.details != null) {
    lines.push(
      `${t.fieldNationalId}: ${p.details.nationalId}`,
      `${t.fieldAddress}: ${p.details.address}`,
      `${t.fieldPostalCode}: ${p.details.postalCode}`,
      `${t.fieldPhone}: ${p.details.phone}`,
      `${t.fieldPhoto}: ${p.details.photoUrl ?? t.noPhoto}`,
    );
  }
  return build({
    subject: t.requestSubject(p.tournament, p.person),
    paragraphs: [
      p.selfManaged ? t.requestBodyOther(p.tournament, p.person) : t.requestBodySame(p.tournament, p.person),
      lines.join("\n"),
      t.requestHint,
    ],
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

/** The registrations closed and the person from another country had no EMA number. */
export function emaRemovedEmail(language: Language, p: { tournament: string; contact: string }): BuiltRegistrationEmail {
  const t = TEXTS[language];
  return build({ subject: t.removedSubject(p.tournament), paragraphs: [t.removedBody(p.tournament, p.contact)] });
}

/** The organization learns who went away at the close for the missing EMA number. */
export function organizationEmaRemovedEmail(language: Language, p: { tournament: string; removed: string[] }): BuiltRegistrationEmail {
  const t = TEXTS[language];
  return build({
    subject: t.orgRemovedSubject(p.tournament),
    paragraphs: [`${t.orgRemovedBody}\n${p.removed.map((person) => `• ${person}`).join("\n")}`],
  });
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
