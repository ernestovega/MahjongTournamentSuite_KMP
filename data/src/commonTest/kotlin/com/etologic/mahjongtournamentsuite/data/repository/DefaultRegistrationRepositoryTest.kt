package com.etologic.mahjongtournamentsuite.data.repository

import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.data.backend.REGISTRATION_TOKEN_HEADER
import com.etologic.mahjongtournamentsuite.data.backend.jsonResponse
import com.etologic.mahjongtournamentsuite.data.backend.mockBackendApi
import com.etologic.mahjongtournamentsuite.data.cache.PersistentCacheStore
import com.etologic.mahjongtournamentsuite.data.cache.RepositoryCache
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.AuthSession
import com.etologic.mahjongtournamentsuite.domain.model.DrawAssignment
import com.etologic.mahjongtournamentsuite.domain.model.NewRegistration
import com.etologic.mahjongtournamentsuite.domain.model.RegisterRequest
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationAccount
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationErrorCode
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtra
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraAnswer
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraOption
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraType
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationOptions
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationOptionsResult
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationPhase
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSource
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationUpdate
import com.etologic.mahjongtournamentsuite.domain.repository.AuthRepository
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The registrations as the apps read and send them (docs/registrations.md): the account or the token of the email
 * links, the token kept per tournament, the mapping of the answers and the reasons of a refusal.
 */
class DefaultRegistrationRepositoryTest {
    private class MemoryStore : PersistentCacheStore {
        val values = mutableMapOf<String, String>()
        override suspend fun read(name: String): String? = values[name]
        override suspend fun write(name: String, value: String) {
            values[name] = value
        }
        override suspend fun clear() = values.clear()
    }

    /** No account signed in: a person who registered from the web without an account. */
    private class NoSession(private val signedIn: AuthRepository = FakeAuthRepository()) : AuthRepository by signedIn {
        override suspend fun currentSession(): AuthSession? = null
    }

    /** Records which cached data a call marks old. */
    private class StaleRecorder : RepositoryCache {
        val stale = mutableListOf<String>()
        override suspend fun <T : Any> getOrLoad(ownerUid: String, key: String, refreshMode: RefreshMode, revision: suspend () -> Long, load: suspend () -> T): T = load()
        override suspend fun <T : Any> shared(key: String, maxAge: kotlin.time.Duration, fetch: suspend () -> T): T = fetch()
        override suspend fun markStale(vararg keyPrefixes: String) {
            stale += keyPrefixes
        }
        override suspend fun clear() = Unit
    }

    private val requests = mutableListOf<HttpRequestData>()
    private val tokens = MemoryStore()
    private val cache = StaleRecorder()

    private fun repository(
        auth: AuthRepository = FakeAuthRepository(),
        withCache: Boolean = true,
        nowMs: () -> Long = { 0L },
        answer: (HttpRequestData) -> Pair<HttpStatusCode, String>,
    ) = DefaultRegistrationRepository(
        backendApi = mockBackendApi { request ->
            requests += request
            val (status, body) = answer(request)
            if (status == HttpStatusCode.OK) {
                jsonResponse(body)
            } else {
                respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
            }
        },
        authRepository = auth,
        logger = Logger.withTag("DefaultRegistrationRepositoryTest"),
        tokens = tokens,
        cache = cache.takeIf { withCache },
        nowMs = nowMs,
    )

    private fun ok(body: String) = HttpStatusCode.OK to body

    private val HttpRequestData.json: JsonObject get() = Json.parseToJsonElement((body as TextContent).text).jsonObject

    private val own = """{"emaId":"10990001","name":"Ana García","country":"ES","status":"WAITING","position":3,
        "email":"a***@example.test","foodRestrictions":"Vegan","manageToken":"token-new"}"""

    private val emptyList = """{"settings":{"status":"OPEN","confirmed":0,"waiting":0},"isTeams":false,"registrations":[],"teams":[]}"""

    @Test
    fun aChangeOfTheOwnRegistrationReadsThePublicListPastTheCacheForAMinute() = runTest {
        var now = 1_000L
        val repository = repository(auth = NoSession(), nowMs = { now }) { request ->
            when {
                request.method == HttpMethod.Delete -> ok("""{"ok":true}""")
                request.url.encodedPath.endsWith("/registrations") -> ok(emptyList)
                else -> ok(own)
            }
        }
        tokens.values["registration-token.t-1"] = "token-1"

        // Reading the own registration changes nothing: the list comes from the cache.
        repository.loadOwn("t-1")
        repository.loadPublicList("t-1")
        assertNull(requests.last().url.parameters["fresh"])

        // After the cancel (Ernesto, 13-dic: the own row stayed until a reload), each read is a new address.
        assertIs<AppResult.Success<Unit>>(repository.cancelOwn("t-1"))
        now = 2_000L
        repository.loadPublicList("t-1")
        assertEquals("2000", requests.last().url.parameters["fresh"])
        now = 3_000L
        repository.loadPublicList("t-1")
        assertEquals("3000", requests.last().url.parameters["fresh"])
        // Another tournament keeps its cache.
        repository.loadPublicList("t-2")
        assertNull(requests.last().url.parameters["fresh"])

        // Past the window the CDN has the new list: the cache serves it again.
        now = 1_000L + OWN_CHANGE_FRESH_MS + 1
        repository.loadPublicList("t-1")
        assertNull(requests.last().url.parameters["fresh"])
    }

    @Test
    fun aFailedChangeKeepsTheCacheOfThePublicList() = runTest {
        val repository = repository(auth = NoSession()) { request ->
            if (request.url.encodedPath.endsWith("/registrations")) ok(emptyList) else HttpStatusCode.Conflict to """{"error":"no"}"""
        }
        assertIs<AppResult.Failure>(repository.cancelOwn("t-1"))
        repository.loadPublicList("t-1")
        assertNull(requests.last().url.parameters["fresh"])
    }

    @Test
    fun registeringAndConfirmingAlsoReadThePublicListFresh() = runTest {
        val repository = repository(auth = NoSession(), nowMs = { 5L }) { request ->
            if (request.url.encodedPath.endsWith("/registrations") && request.method == HttpMethod.Get) ok(emptyList) else ok(own)
        }
        repository.confirm("t-1", "token")
        repository.loadPublicList("t-1")
        assertEquals("5", requests.last().url.parameters["fresh"])
    }

    @Test
    fun thePublicListReadsSettingsPeopleAndTeams() = runTest {
        val list = assertIs<AppResult.Success<*>>(
            repository {
                ok(
                    """{"settings":{"status":"CLOSED","maxPlayers":0,"closesOn":"","slug":"6thmmc","confirmed":2,"waiting":1},
                    "isTeams":true,
                    "registrations":[{"emaId":"1","name":"A","country":"ES","status":"CONFIRMED","position":1,"teamId":"t1"},
                                     {"emaId":"2","name":"B","country":"FR","status":"WAITING","position":1},
                                     {"emaId":"3","name":"C","country":"IT","status":"SOMETHING_NEW","position":2}],
                    "teams":[{"id":"t1","name":"Dragons","captainEmaId":"1","members":["1"]}]}""",
                )
            }.loadPublicList("tournament 1"),
        ).value as com.etologic.mahjongtournamentsuite.domain.model.TournamentRegistrations

        assertEquals("/functions/public/tournaments/tournament%201/registrations", requests.single().url.encodedPath)
        assertEquals(RegistrationPhase.CLOSED, list.settings.status)
        assertNull(list.settings.maxPlayers, "0 places is no limit")
        assertNull(list.settings.closesOn, "an empty date is no date")
        assertEquals("6thmmc", list.settings.slug)
        assertTrue(list.isTeams)
        assertEquals(listOf("1", "3"), list.confirmed.map { it.emaId }, "an unknown status counts as confirmed")
        assertEquals(listOf("2"), list.waiting.map { it.emaId })
        // A status that this version of the app does not know is shown as confirmed.
        assertEquals(RegistrationStatus.CONFIRMED, list.registrations[2].status)
        assertEquals("Dragons", list.teams.single().name)
    }

    @Test
    fun theShortLinkIsReadInLowerCaseWithoutSpaces() = runTest {
        val id = repository { ok("""{"tournamentId":"abc123"}""") }.resolveLink("  6thMMC ")

        assertEquals(AppResult.Success("abc123"), id)
        assertEquals("/functions/public/registration-links/6thmmc", requests.single().url.encodedPath)
    }

    @Test
    fun aPersonWithoutAccountRegistersAndTheTokenOfTheLinksIsKeptForThatTournament() = runTest {
        val repository = repository(auth = NoSession()) { ok("""{"status":"PENDING","emailHint":"a***@example.test","manageToken":"token-1"}""") }

        val result = assertIs<AppResult.Success<*>>(
            repository.register("t-1", RegisterRequest(" 10990001 ", " ana@example.test ", " Vegan ", consent = true)),
        ).value as com.etologic.mahjongtournamentsuite.domain.model.RegisterResult

        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("/functions/registrations/t-1", request.url.encodedPath)
        assertNull(request.headers[HttpHeaders.Authorization], "no account, no bearer")
        assertEquals("10990001", request.json["emaId"]?.jsonPrimitive?.content)
        assertEquals("ana@example.test", request.json["email"]?.jsonPrimitive?.content)
        assertEquals("Vegan", request.json["foodRestrictions"]?.jsonPrimitive?.content)
        assertEquals(JsonPrimitive(true), request.json["consent"])
        assertEquals(RegistrationStatus.PENDING, result.status)
        assertEquals("token-1", tokens.values["registration-token.t-1"])

        // The next call of the person sends the token of that tournament.
        requests.clear()
        repository.loadOwn("t-1")
        assertEquals("token-1", requests.single().headers[REGISTRATION_TOKEN_HEADER])
    }

    @Test
    fun aBlankTokenIsNotKeptAndTheNameOfTheTokenHasOnlySafeCharacters() = runTest {
        val repository = repository(auth = NoSession(), withCache = false) { ok("""{"status":"PENDING","emailHint":"a***@example.test","manageToken":" "}""") }

        assertIs<AppResult.Success<*>>(repository.register("t/1 x", RegisterRequest("10990001", "ana@example.test", "", consent = true)))
        assertNull(tokens.values["registration-token.t1x"])

        tokens.values["registration-token.t1x"] = " "
        assertEquals(AppResult.Success(null), repository.loadOwn("t/1 x"), "a blank token is no token")
        assertEquals(1, requests.size)
        assertTrue(cache.stale.isEmpty(), "without a cache nothing is marked old")
    }

    @Test
    fun withoutAccountAndWithoutTokenThereIsNoOwnRegistrationToAskFor() = runTest {
        val result = repository(auth = NoSession()) { error("no call expected") }.loadOwn("t-1")

        assertEquals(AppResult.Success(null), result)
        assertTrue(requests.isEmpty())
    }

    @Test
    fun aSignedInPersonSendsTheAccountAndTheSavedToken() = runTest {
        tokens.values["registration-token.t-1"] = "token-old"
        val result = assertIs<AppResult.Success<*>>(repository { ok(own) }.loadOwn("t-1")).value
            as com.etologic.mahjongtournamentsuite.domain.model.OwnRegistration

        val request = requests.single()
        assertEquals("Bearer id-token", request.headers[HttpHeaders.Authorization])
        assertEquals("token-old", request.headers[REGISTRATION_TOKEN_HEADER])
        assertEquals("/functions/registrations/t-1/me", request.url.encodedPath)
        assertEquals(RegistrationStatus.WAITING, result.status)
        assertEquals(3, result.position)
    }

    @Test
    fun theAccountOfAnEmaNumberIsAskedWithTheSessionWhenThereIsOne() = runTest {
        val signedIn = repository { ok("""{"hasAccount":true,"foodRestrictions":"Celiac"}""") }.loadAccount("t-1", " 10990001 ")
        assertEquals(AppResult.Success(RegistrationAccount(hasAccount = true, foodRestrictions = "Celiac")), signedIn)
        assertEquals("/functions/registrations/t-1/account/10990001", requests.single().url.encodedPath)
        assertEquals("Bearer id-token", requests.single().headers[HttpHeaders.Authorization])
        requests.clear()

        val guest = repository(auth = NoSession()) { ok("""{"hasAccount":false,"foodRestrictions":null}""") }.loadAccount("t-1", "10990002")
        assertEquals(AppResult.Success(RegistrationAccount(hasAccount = false)), guest)
        assertEquals(null, requests.single().headers[HttpHeaders.Authorization])
    }

    @Test
    fun aRegistrationThatNeedsTheSignInSaysSo() = runTest {
        val result = repository(auth = NoSession()) { HttpStatusCode.Conflict to """{"details":{"code":"SIGN_IN_REQUIRED"}}""" }
            .register("t-1", RegisterRequest("10990001", "a@b.es", "", false))
        assertEquals(AppResult.Failure(AppError.Registration(RegistrationErrorCode.SIGN_IN_REQUIRED, emptyList())), result)
    }

    @Test
    fun aRegistrationThatIsGoneForgetsTheTokenAndShowsNone() = runTest {
        tokens.values["registration-token.t-1"] = "token-old"
        val result = repository(auth = NoSession()) { HttpStatusCode.NotFound to """{"error":"Not found"}""" }.loadOwn("t-1")

        assertEquals(AppResult.Success(null), result)
        assertEquals("", tokens.values["registration-token.t-1"], "the token of a removed registration is worth nothing")
    }

    @Test
    fun confirmingKeepsTheNewTokenAndCancellingForgetsIt() = runTest {
        val repository = repository(auth = NoSession()) { request ->
            if (request.method == HttpMethod.Delete) ok("""{"ok":true}""") else ok(own)
        }

        repository.confirm("t-1", " token-email ")
        assertEquals("token-email", requests.last().json["token"]?.jsonPrimitive?.content)
        assertEquals("token-new", tokens.values["registration-token.t-1"])

        assertIs<AppResult.Success<Unit>>(repository.cancelOwn("t-1"))
        assertEquals(HttpMethod.Delete, requests.last().method)
        assertEquals("token-new", requests.last().headers[REGISTRATION_TOKEN_HEADER])
        assertEquals("", tokens.values["registration-token.t-1"])
    }

    @Test
    fun theTokensOfTwoTournamentsDoNotMix() = runTest {
        tokens.values["registration-token.t-1"] = "token-1"
        tokens.values["registration-token.t-2"] = "token-2"
        val repository = repository(auth = NoSession()) { ok(own) }

        repository.loadOwn("t-2")

        assertEquals("token-2", requests.single().headers[REGISTRATION_TOKEN_HEADER])
    }

    @Test
    fun theTeamCallsGoToTheTeamOfThePerson() = runTest {
        val repository = repository { ok(own) }

        repository.createTeam("t-1", " Dragons ")
        repository.renameTeam("t-1", " Tigers ")
        repository.addTeamMember("t-1", " 10990002 ")
        repository.removeTeamMember("t-1", "10990002")
        repository.leaveTeam("t-1")

        assertEquals(
            listOf(
                "POST /functions/registrations/t-1/me/team",
                "PUT /functions/registrations/t-1/me/team",
                "POST /functions/registrations/t-1/me/team/members",
                "DELETE /functions/registrations/t-1/me/team/members/10990002",
                "DELETE /functions/registrations/t-1/me/team",
            ),
            requests.map { "${it.method.value} ${it.url.encodedPath}" },
        )
        assertEquals("Dragons", requests[0].json["name"]?.jsonPrimitive?.content)
        assertEquals("Tigers", requests[1].json["name"]?.jsonPrimitive?.content)
        assertEquals("10990002", requests[2].json["emaId"]?.jsonPrimitive?.content)
    }

    @Test
    fun theOrganizerReadsTheFullListWithEmailsSourceAndPublicLink() = runTest {
        val list = assertIs<AppResult.Success<*>>(
            repository {
                ok(
                    """{"settings":{"status":"OPEN","maxPlayers":64,"slug":"6thmmc","confirmed":1},"isTeams":false,"drawPending":true,
                    "publicLink":"https://mts.example/6thmmc",
                    "registrations":[{"emaId":"1","name":"A","status":"CONFIRMED","position":1,"email":"a@example.test","paid":true,
                        "source":"IMPORT","registeredAt":"2026-11-20T10:00:00Z","hasAccount":true,"sharedEmail":true},
                        {"emaId":"2","name":"B","status":"PENDING","position":0,"source":"UNKNOWN"}]}""",
                )
            }.loadAdminList("t-1"),
        ).value as com.etologic.mahjongtournamentsuite.domain.model.AdminRegistrations

        assertEquals("/functions/tournaments/t-1/registrations", requests.single().url.encodedPath)
        assertEquals("Bearer id-token", requests.single().headers[HttpHeaders.Authorization])
        assertEquals(64, list.settings.maxPlayers)
        assertTrue(list.drawPending)
        assertEquals("https://mts.example/6thmmc", list.publicLink)
        with(list.registrations[0]) {
            assertEquals("a@example.test", email)
            assertTrue(paid)
            assertEquals(RegistrationSource.IMPORT, source)
            assertTrue(hasAccount)
            assertTrue(sharedEmail)
        }
        assertEquals(RegistrationSource.SELF, list.registrations[1].source, "an unknown source is a self registration")
        assertEquals(RegistrationStatus.PENDING, list.registrations[1].status)
    }

    @Test
    fun theOrganizerAddsChangesAndRemovesRegistrations() = runTest {
        val repository = repository { request ->
            if (request.method == HttpMethod.Delete) ok("""{"ok":true}""") else ok("""{"emaId":"10990001","status":"CONFIRMED"}""")
        }

        repository.adminAdd("t-1", NewRegistration(emaId = " 10990001 ", email = " a@example.test ", status = RegistrationStatus.WAITING, teamName = " Dragons ", notify = false))
        repository.adminUpdate("t-1", "10990001", RegistrationUpdate(paid = true, foodRestrictions = " Vegan "))
        repository.adminRemove("t-1", "10990001", notify = true)

        val (add, update, remove) = requests
        assertEquals("/functions/tournaments/t-1/registrations", add.url.encodedPath)
        assertEquals("10990001", add.json["emaId"]?.jsonPrimitive?.content)
        assertEquals("WAITING", add.json["status"]?.jsonPrimitive?.content)
        assertEquals("Dragons", add.json["teamName"]?.jsonPrimitive?.content)
        assertEquals(JsonPrimitive(false), add.json["notify"])

        assertEquals(HttpMethod.Put, update.method)
        assertEquals("/functions/tournaments/t-1/registrations/10990001", update.url.encodedPath)
        assertEquals(JsonPrimitive(true), update.json["paid"])
        assertEquals("Vegan", update.json["foodRestrictions"]?.jsonPrimitive?.content)

        assertEquals(HttpMethod.Delete, remove.method)
        assertEquals("true", remove.url.parameters["notify"])
    }

    @Test
    fun everyChangeOfThePlacesMarksTheTournamentListOld() = runTest {
        val repository = repository { request ->
            if (request.method == HttpMethod.Delete) ok("""{"ok":true}""") else ok("""{"emaId":"10990001","status":"CONFIRMED"}""")
        }

        repository.adminAdd("t-1", NewRegistration(emaId = "10990001", email = "a@example.test"))
        repository.adminUpdate("t-1", "10990001", RegistrationUpdate(paid = true))
        repository.adminRemove("t-1", "10990001", notify = false)

        // The list of tournaments shows how many people have a place and how many wait.
        assertEquals(List(3) { "global:tournaments" }, cache.stale)
    }

    @Test
    fun theDrawMarksTheWholeTournamentOld() = runTest {
        val repository = repository { ok("""{"id":"t-1","name":"Open","isTeams":false,"numPlayers":4,"numRounds":1}""") }

        repository.makeDraw("t-1", numTries = 1, players = emptyList(), tables = emptyList(), assignments = listOf(DrawAssignment(1, "10990001")))

        assertEquals(listOf("global:tournaments", "tournament:t-1:"), cache.stale)
    }

    @Test
    fun theDrawWorksWithoutACache() = runTest {
        val repository = repository(withCache = false) { ok("""{"id":"t-1","name":"Open","isTeams":false,"numPlayers":4,"numRounds":1}""") }

        assertIs<AppResult.Success<*>>(repository.makeDraw("t-1", numTries = 1, players = emptyList(), tables = emptyList(), assignments = emptyList()))
        assertTrue(cache.stale.isEmpty())
    }

    @Test
    fun aFailedChangeMarksNothingOld() = runTest {
        repository { HttpStatusCode.Conflict to """{"message":"No"}""" }.adminRemove("t-1", "10990001", notify = false)

        assertTrue(cache.stale.isEmpty())
    }

    @Test
    fun theSettingsAreSentWithTheSlugTrimmed() = runTest {
        val saved = repository { ok("""{"status":"CLOSED","maxPlayers":40,"closesOn":"2027-01-31","slug":"bcn27"}""") }
            .updateSettings("t-1", RegistrationSettings(RegistrationPhase.CLOSED, maxPlayers = 40, closesOn = "2027-01-31", slug = " bcn27 "))

        val request = requests.single()
        assertEquals(HttpMethod.Put, request.method)
        assertEquals("/functions/tournaments/t-1/registration-settings", request.url.encodedPath)
        assertEquals("CLOSED", request.json["status"]?.jsonPrimitive?.content)
        assertEquals("bcn27", request.json["slug"]?.jsonPrimitive?.content)
        assertEquals(RegistrationPhase.CLOSED, assertIs<AppResult.Success<RegistrationSettings>>(saved).value.status)
    }

    @Test
    fun theImportSendsTheFileInBase64AndAPreviewDoesNotApplyIt() = runTest {
        val repository = repository {
            ok(
                """{"rows":[{"line":2,"emaId":"10990001","firstName":"Ana","lastName":"García","email":"a@example.test",
                "country":"ES","team":"Dragons","registryName":"Ana Garcia","sharedEmail":true,"problems":["NAME_DIFFERS"]}],"imported":0}""",
            )
        }
        val bytes = "EMA;Name\n10990001;Ana".encodeToByteArray()

        val preview = assertIs<AppResult.Success<*>>(repository.previewImport("t-1", "registrations.csv", bytes)).value
            as com.etologic.mahjongtournamentsuite.domain.model.RegistrationImport
        repository.applyImport("t-1", "registrations.csv", bytes)

        assertEquals("/functions/tournaments/t-1/registrations/import", requests[0].url.encodedPath)
        assertEquals("registrations.csv", requests[0].json["fileName"]?.jsonPrimitive?.content)
        assertEquals(Base64.Default.encode(bytes), requests[0].json.values.firstOrNull { it is JsonPrimitive && it.isString && it.content == Base64.Default.encode(bytes) }?.jsonPrimitive?.content)
        assertEquals(JsonPrimitive(false), requests[0].json["apply"])
        assertEquals(JsonPrimitive(true), requests[1].json["apply"])
        with(preview.rows.single()) {
            assertEquals(2, line)
            assertEquals("Dragons", team)
            assertEquals("Ana Garcia", registryName)
            assertTrue(sharedEmail)
            assertEquals(listOf("NAME_DIFFERS"), problems)
        }
    }

    @Test
    fun theImportSaysHowManyItReplacesAndTheRowsWithProblemsComeBackMarkedInTheList() = runTest {
        val import = assertIs<AppResult.Success<*>>(
            repository { ok("""{"rows":[{"line":3,"emaId":"12x","problems":["INVALID_EMA"]}],"imported":1,"replaced":12}""") }
                .previewImport("t-1", "registrations.csv", "x".encodeToByteArray()),
        ).value as com.etologic.mahjongtournamentsuite.domain.model.RegistrationImport
        assertEquals(12, import.replaced)
        assertEquals(1, import.imported)

        requests.clear()
        val list = assertIs<AppResult.Success<*>>(
            repository {
                ok(
                    """{"settings":{"status":"CLOSED"},"isTeams":false,"drawPending":true,
                    "registrations":[{"emaId":"row-3","name":"Ana","status":"CONFIRMED","position":1,"source":"IMPORT",
                        "problems":["INVALID_EMA","INVALID_EMAIL"],"fileEmaId":"12x"},
                        {"emaId":"10990002","name":"Bo","status":"CONFIRMED","position":2}]}""",
                )
            }.loadAdminList("t-1"),
        ).value as com.etologic.mahjongtournamentsuite.domain.model.AdminRegistrations
        with(list.registrations[0]) {
            assertEquals(listOf("INVALID_EMA", "INVALID_EMAIL"), problems)
            assertEquals("12x", fileEmaId)
            assertEquals("12x", shownEmaId)
            assertTrue(hasEmaProblem)
        }
        assertEquals(emptyList(), list.registrations[1].problems)
        assertEquals(null, list.registrations[1].fileEmaId)
    }

    @Test
    fun choosingTheRightPersonForARowOfTheImportSendsTheNewEmaNumber() = runTest {
        val repository = repository { ok("""{"emaId":"10990001","status":"CONFIRMED"}""") }

        repository.adminUpdate("t-1", "row-3", RegistrationUpdate(newEmaId = "10990001"))
        repository.adminUpdate("t-1", "10990002", RegistrationUpdate(paid = true))

        assertEquals("/functions/tournaments/t-1/registrations/row-3", requests[0].url.encodedPath)
        assertEquals("10990001", requests[0].json["newEmaId"]?.jsonPrimitive?.content)
        assertTrue(requests[1].json["newEmaId"].let { it == null || it is kotlinx.serialization.json.JsonNull }, "only a fix sends another EMA number")
    }

    @Test
    fun aRefusalWithACodeIsShownWithItsReasonAndItsDetails() = runTest {
        val incomplete = repository {
            HttpStatusCode.Conflict to """{"error":"Incomplete teams","details":{"code":"INCOMPLETE_TEAMS","emaIds":["1","2"]}}"""
        }.loadAdminList("t-1")
        assertEquals(AppError.Registration(RegistrationErrorCode.INCOMPLETE_TEAMS, listOf("1", "2")), assertIs<AppResult.Failure>(incomplete).error)

        requests.clear()
        val badCount = repository {
            HttpStatusCode.BadRequest to """{"error":"Bad count","details":{"code":"BAD_PLAYER_COUNT","confirmed":"18"}}"""
        }.loadAdminList("t-1")
        assertEquals(AppError.Registration(RegistrationErrorCode.BAD_PLAYER_COUNT, listOf("18")), assertIs<AppResult.Failure>(badCount).error)
    }

    @Test
    fun aRefusalWithoutAKnownCodeOrAServerErrorIsNotAReasonOfTheRegistrations() = runTest {
        val unknown = repository { HttpStatusCode.BadRequest to """{"error":"x","details":{"code":"A_CODE_OF_THE_FUTURE"}}""" }.loadAdminList("t-1")
        assertTrue(assertIs<AppResult.Failure>(unknown).error !is AppError.Registration)

        val serverError = repository { HttpStatusCode.InternalServerError to """{"details":{"code":"INCOMPLETE_TEAMS"}}""" }.loadAdminList("t-1")
        assertTrue(assertIs<AppResult.Failure>(serverError).error !is AppError.Registration, "a 500 is never a refusal of the organizer")

        val notJson = repository { HttpStatusCode.BadRequest to "<html>bad gateway</html>" }.loadAdminList("t-1")
        assertTrue(assertIs<AppResult.Failure>(notJson).error !is AppError.Registration)
    }

    @Test
    fun theOwnRegistrationIsSavedTrimmed() = runTest {
        tokens.values["registration-token.t-1"] = "token-old"
        val saved = assertIs<AppResult.Success<*>>(repository(auth = NoSession()) { ok(own) }.updateOwn("t-1", " Vegan ", consent = false)).value
            as com.etologic.mahjongtournamentsuite.domain.model.OwnRegistration

        val request = requests.single()
        assertEquals(HttpMethod.Put, request.method)
        assertEquals("/functions/registrations/t-1/me", request.url.encodedPath)
        assertEquals("token-old", request.headers[REGISTRATION_TOKEN_HEADER])
        assertEquals("Vegan", request.json["foodRestrictions"]?.jsonPrimitive?.content)
        assertEquals("Vegan", saved.foodRestrictions)
    }

    @Test
    fun aPersonWithoutAnEmaNumberIsRegisteredWithNoPrivateDetails() = runTest {
        val repository = repository(auth = NoSession()) { ok("""{"status":"PENDING","emailHint":"a***@b.c","manageToken":"token-ema"}""") }

        val result = assertIs<AppResult.Success<*>>(
            repository.registerWithoutEma(
                "t-1",
                com.etologic.mahjongtournamentsuite.domain.model.NoEmaRegistrationRequest(
                    name = " Ana ",
                    country = " ESP ",
                    email = " a@b.c ",
                    foodRestrictions = " Vegan ",
                    consent = true,
                    extras = mapOf("lunch" to RegistrationExtraAnswer(listOf("yes"))),
                ),
            ),
        ).value as com.etologic.mahjongtournamentsuite.domain.model.RegisterResult

        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("/functions/registrations/t-1/no-ema", request.url.encodedPath)
        val json = request.json
        assertEquals(
            listOf("Ana", "ESP", "a@b.c", "Vegan"),
            listOf("name", "country", "email", "foodRestrictions").map { json[it]?.jsonPrimitive?.content },
        )
        assertEquals(JsonPrimitive(true), json["register"])
        assertEquals(JsonPrimitive(true), json["consent"])
        assertTrue(json["extras"] is JsonObject)
        // The app asks for no private details for the EMA registration (Ernesto, 2026-12-02).
        listOf("nationalId", "address", "postalCode", "phone", "photo").forEach { assertTrue(it !in json, it) }
        assertEquals(RegistrationStatus.PENDING, result.status)
        assertEquals("token-ema", tokens.values["registration-token.t-1"])

        assertIs<AppResult.Failure>(
            repository(auth = NoSession()) { HttpStatusCode.TooManyRequests to "{}" }
                .registerWithoutEma(
                    "t-1",
                    com.etologic.mahjongtournamentsuite.domain.model.NoEmaRegistrationRequest("A", "FRA", "a@b.c", "", consent = false),
                ),
        )
    }

    @Test
    fun aPersonWithoutAPhotoOrExtrasSendsNeither() = runTest {
        repository(auth = NoSession()) { ok("""{"status":"CONFIRMED"}""") }.registerWithoutEma(
            "t-1",
            com.etologic.mahjongtournamentsuite.domain.model.NoEmaRegistrationRequest("Ana", "FRA", "a@b.c", "", consent = false),
        )

        val json = requests.single().json
        assertTrue(json["photo"] == null || json["photo"] is kotlinx.serialization.json.JsonNull)
        assertTrue(json["extras"] == null || json["extras"] is kotlinx.serialization.json.JsonNull)
        assertNull(tokens.values["registration-token.t-1"])
    }

    @Test
    fun thePersonWritesTheirOwnEmaNumberWithTheTokenOfTheTournament() = runTest {
        tokens.values["registration-token.t-1"] = "token-old"

        val saved = assertIs<AppResult.Success<*>>(
            repository(auth = NoSession()) { ok(own) }.setOwnEmaNumber("t-1", " 10990001 "),
        ).value as com.etologic.mahjongtournamentsuite.domain.model.OwnRegistration

        val request = requests.single()
        assertEquals(HttpMethod.Put, request.method)
        assertEquals("/functions/registrations/t-1/me/ema", request.url.encodedPath)
        assertEquals("token-old", request.headers[REGISTRATION_TOKEN_HEADER])
        assertEquals("10990001", request.json["emaId"]?.jsonPrimitive?.content)
        assertEquals("10990001", saved.emaId)
        assertIs<AppResult.Failure>(repository(auth = NoSession()) { HttpStatusCode.Conflict to """{"code":"HAS_EMA_NUMBER"}""" }.setOwnEmaNumber("t-1", "1"))
    }

    @Test
    fun aRegistrationWithoutATokenKeepsTheSavedOne() = runTest {
        tokens.values["registration-token.t-1"] = "token-old"

        repository { ok("""{"status":"CONFIRMED","manageToken":" "}""") }
            .register("t-1", RegisterRequest("10990001", "a@b.c", "", consent = true))

        assertEquals("token-old", tokens.values["registration-token.t-1"], "a blank token is not saved")

        repository { ok("""{"status":"CONFIRMED"}""") }.register("t-1", RegisterRequest("10990001", "a@b.c", "", consent = true))
        assertEquals("token-old", tokens.values["registration-token.t-1"], "an answer without a token keeps the saved one")
    }

    @Test
    fun aConfirmationWithoutANewTokenKeepsTheTokenOfTheLink() = runTest {
        repository(auth = NoSession()) { ok(own.replace("token-new", "")) }.confirm("t-1", " token-link ")

        assertEquals("token-link", tokens.values["registration-token.t-1"])
    }

    @Test
    fun anOwnRegistrationThatFailsForAnotherReasonKeepsTheToken() = runTest {
        tokens.values["registration-token.t-1"] = "token-old"

        assertIs<AppResult.Failure>(repository(auth = NoSession()) { HttpStatusCode.InternalServerError to "{}" }.loadOwn("t-1"))
        assertEquals("token-old", tokens.values["registration-token.t-1"])
    }

    @Test
    fun aSignedInPersonWhoseRegistrationIsGoneHasNoTokenToForget() = runTest {
        assertEquals(AppResult.Success(null), repository { HttpStatusCode.NotFound to "{}" }.loadOwn("t-1"))
        assertNull(tokens.values["registration-token.t-1"])
    }

    @Test
    fun anOrganizerChangeSendsOnlyTheChangedFieldsTrimmed() = runTest {
        repository { ok("""{"emaId":"1","name":"A","country":"ES","status":"CONFIRMED","position":1}""") }.adminUpdate(
            "t-1",
            "1",
            RegistrationUpdate(email = " a@b.c ", status = RegistrationStatus.WAITING, teamName = " Dragons "),
        )

        val json = requests.single().json
        assertEquals("a@b.c", json["email"]?.jsonPrimitive?.content)
        assertEquals("WAITING", json["status"]?.jsonPrimitive?.content)
        assertEquals("Dragons", json["teamName"]?.jsonPrimitive?.content)
    }

    @Test
    fun aRefusalWithACodeButWithoutItsDetailsHasNoArguments() = runTest {
        val incomplete = repository { HttpStatusCode.Conflict to """{"details":{"code":"INCOMPLETE_TEAMS"}}""" }.loadAdminList("t-1")
        assertEquals(AppError.Registration(RegistrationErrorCode.INCOMPLETE_TEAMS, emptyList()), assertIs<AppResult.Failure>(incomplete).error)

        val badCount = repository { HttpStatusCode.Conflict to """{"details":{"code":"BAD_PLAYER_COUNT"}}""" }.loadAdminList("t-1")
        assertEquals(AppError.Registration(RegistrationErrorCode.BAD_PLAYER_COUNT, emptyList()), assertIs<AppResult.Failure>(badCount).error)

        val broken = repository { HttpStatusCode.Conflict to """{"details":{"code":"INCOMPLETE_TEAMS","emaIds":"not a list"}}""" }.loadAdminList("t-1")
        assertEquals(AppError.Registration(RegistrationErrorCode.INCOMPLETE_TEAMS, emptyList()), assertIs<AppResult.Failure>(broken).error)
    }

    @Test
    fun theFeeAndTheExtraOptionsAreReadAndAnUnknownTypeIsLeftOut() = runTest {
        val list = assertIs<AppResult.Success<*>>(
            repository {
                ok(
                    """{"settings":{"status":"OPEN","feeCents":6000,"currency":"GBP","extras":[
                        {"id":"lunch","title":"Lunch","type":"YES_NO","options":[{"id":"yes"},{"id":"no","priceCents":-1500}],"defaultOptionIds":["yes"],"required":true},
                        {"id":"menu","title":"Menu","type":"ONE","options":[{"id":"fish","label":"Fish"}],"changeUntil":"2027-04-10","dependsOn":"lunch"},
                        {"id":"poll","title":"Poll","type":"SOMETHING_NEW"},
                        {"id":"note","title":"Note","type":"TEXT","changeUntil":"","dependsOn":""}]},
                    "registrations":[]}""",
                )
            }.loadPublicList("t-1"),
        ).value as com.etologic.mahjongtournamentsuite.domain.model.TournamentRegistrations

        assertEquals(6000L, list.settings.feeCents)
        assertEquals("GBP", list.settings.currency)
        assertEquals(listOf("lunch", "menu", "note"), list.settings.extras.map { it.id }, "a type that this app does not know is left out")
        val lunch = list.settings.extras[0]
        assertEquals(RegistrationExtraType.YES_NO, lunch.type)
        assertEquals(-1500L, lunch.option("no")?.priceCents)
        assertEquals(listOf("yes"), lunch.defaultOptionIds)
        assertTrue(lunch.required)
        assertEquals("2027-04-10", list.settings.extras[1].changeUntil)
        assertEquals("lunch", list.settings.extras[1].dependsOn)
        assertNull(list.settings.extras[2].changeUntil, "an empty day is no day")
        assertNull(list.settings.extras[2].dependsOn)
    }

    @Test
    fun theAnswersGoWithTheRegistrationAndComeBackWithTheOwnOne() = runTest {
        val repository = repository(auth = NoSession()) {
            ok("""{"status":"CONFIRMED","position":1,"manageToken":"token-1","emaId":"10990001","name":"Ana","country":"ES","extras":{"lunch":{"optionIds":["no"]},"note":{"text":"Late"}}}""")
        }
        repository.register("t-1", RegisterRequest("10990001", "ana@example.test", "", false, mapOf("lunch" to RegistrationExtraAnswer(listOf("no")))))
        assertEquals("no", requests.single().json["extras"]!!.jsonObject["lunch"]!!.jsonObject["optionIds"]!!.jsonArray.single().jsonPrimitive.content)

        requests.clear()
        val saved = assertIs<AppResult.Success<*>>(
            repository.updateOwn("t-1", "", consent = false, extras = mapOf("note" to RegistrationExtraAnswer(text = "Late"))),
        ).value as com.etologic.mahjongtournamentsuite.domain.model.OwnRegistration
        assertEquals("Late", requests.single().json["extras"]!!.jsonObject["note"]!!.jsonObject["text"]?.jsonPrimitive?.content)
        assertEquals(mapOf("lunch" to RegistrationExtraAnswer(listOf("no")), "note" to RegistrationExtraAnswer(text = "Late")), saved.extras)

        // Without answers the app sends no extras, so the server keeps them.
        requests.clear()
        repository.updateOwn("t-1", "Vegan", consent = true)
        assertFalse("extras" in requests.single().json)
        assertFalse("saveToProfile" in requests.single().json)
    }

    @Test
    fun foodKeptOnlyForThisTournamentTellsTheServerToLeaveTheProfile() = runTest {
        val repository = repository(auth = NoSession()) {
            ok("""{"status":"CONFIRMED","position":1,"manageToken":"token-1","emaId":"10990001","name":"Ana","country":"ES"}""")
        }
        repository.register("t-1", RegisterRequest("10990001", "ana@example.test", "Vegan", true, saveFoodToProfile = false))
        repository.updateOwn("t-1", "Vegan", consent = true, saveFoodToProfile = false)
        repository.registerWithoutEma(
            "t-1",
            com.etologic.mahjongtournamentsuite.domain.model.NoEmaRegistrationRequest("Ana", "FRA", "a@b.c", "Vegan", consent = true, saveFoodToProfile = false),
        )
        assertEquals(listOf("false", "false", "false"), requests.map { it.json["saveToProfile"]?.jsonPrimitive?.content })
    }

    @Test
    fun theOrganizerSavesTheFeeAndTheOptionsTrimmedAndLearnsHowManyEmailsWent() = runTest {
        val result = repository {
            ok("""{"settings":{"status":"OPEN","feeCents":5000,"currency":"EUR","extras":[{"id":"abc","title":"Dinner","type":"YES_NO","options":[{"id":"yes","priceCents":3500},{"id":"no"}]}]},"notified":12}""")
        }.updateOptions(
            "t-1",
            RegistrationOptions(
                feeCents = 5000,
                currency = "EUR",
                extras = listOf(
                    RegistrationExtra(
                        id = "abc",
                        title = " Dinner ",
                        description = " At 21:30 ",
                        type = RegistrationExtraType.ONE,
                        options = listOf(RegistrationExtraOption("x", " Fish ", 100)),
                    ),
                ),
                notify = true,
            ),
        )

        val request = requests.single()
        assertEquals(HttpMethod.Put, request.method)
        assertEquals("/functions/tournaments/t-1/registration-options", request.url.encodedPath)
        assertEquals("5000", request.json["feeCents"]?.jsonPrimitive?.content)
        assertEquals(JsonPrimitive(true), request.json["notify"])
        val field = request.json["extras"]!!.jsonArray.single().jsonObject
        assertEquals("Dinner", field["title"]?.jsonPrimitive?.content)
        assertEquals("At 21:30", field["description"]?.jsonPrimitive?.content)
        assertEquals("ONE", field["type"]?.jsonPrimitive?.content)
        assertEquals("Fish", field["options"]!!.jsonArray.single().jsonObject["label"]?.jsonPrimitive?.content)
        val saved = assertIs<AppResult.Success<RegistrationOptionsResult>>(result).value
        assertEquals(12, saved.notified)
        assertEquals(3500L, saved.settings.extras.single().option("yes")?.priceCents)
    }

    @Test
    fun aTextQuestionGoesWithItsType() = runTest {
        repository { ok("""{"settings":{"status":"OPEN","extras":[]},"notified":0}""") }.updateOptions(
            "t-1",
            RegistrationOptions(feeCents = null, currency = "EUR", extras = listOf(RegistrationExtra(title = "Club", type = RegistrationExtraType.TEXT)), notify = false),
        )

        val field = requests.single().json["extras"]!!.jsonArray.single().jsonObject
        assertEquals("TEXT", field["type"]?.jsonPrimitive?.content)
    }

    @Test
    fun whatTheFeeIncludesGoesTrimmedAlsoWhenEmptyAndComesBack() = runTest {
        val repository = repository { ok("""{"settings":{"status":"OPEN","includes":[" Lunch ",""]},"notified":0}""") }
        val saved = assertIs<AppResult.Success<RegistrationOptionsResult>>(
            repository.updateOptions("t-1", RegistrationOptions(includes = listOf(" Lunch ", " ", "Trophies"))),
        ).value
        assertEquals(listOf("Lunch", "Trophies"), requests.single().json["includes"]!!.jsonArray.map { it.jsonPrimitive.content })
        assertEquals(listOf("Lunch"), saved.settings.includes)
        // An emptied list still goes, so the server takes the lines away.
        repository.updateOptions("t-1", RegistrationOptions())
        assertEquals(0, requests.last().json["includes"]!!.jsonArray.size)
    }

    @Test
    fun theOrganizerSendsTheAnswersOfAPersonOnlyWhenTheyChange() = runTest {
        val repository = repository { ok("""{"emaId":"1","name":"A","country":"ES","status":"CONFIRMED","position":1,"extras":{"lunch":{"optionIds":["yes"]}}}""") }
        val saved = assertIs<AppResult.Success<*>>(
            repository.adminUpdate("t-1", "1", RegistrationUpdate(extras = mapOf("lunch" to RegistrationExtraAnswer(listOf("yes"))))),
        ).value as com.etologic.mahjongtournamentsuite.domain.model.AdminRegistration
        assertEquals("yes", requests.single().json["extras"]!!.jsonObject["lunch"]!!.jsonObject["optionIds"]!!.jsonArray.single().jsonPrimitive.content)
        assertEquals(listOf("yes"), saved.extras["lunch"]?.optionIds)

        requests.clear()
        repository.adminUpdate("t-1", "1", RegistrationUpdate(paid = true))
        assertFalse("extras" in requests.single().json)

        requests.clear()
        repository.adminAdd("t-1", NewRegistration("2", "b@c.d", extras = mapOf("note" to RegistrationExtraAnswer(text = "Hi"))))
        assertEquals("Hi", requests.single().json["extras"]!!.jsonObject["note"]!!.jsonObject["text"]?.jsonPrimitive?.content)
    }
}
