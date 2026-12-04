package com.etologic.mahjongtournamentsuite.e2e

/** A tournament of a test with its registrations open, made and filled through the API of the local backend. */
object E2eRegistrationTournament {
    private val token by lazy { E2eApi.signIn(E2eAccounts.ADMIN) }

    /** Makes the tournament [name] with [maxPlayers] places, after removing any earlier one, and returns its id. */
    fun create(name: String, maxPlayers: Int = 4): String {
        E2eApi.deleteTournamentsNamed(name)
        val body = """{"name":"$name","shortName":"E2E REG","organizerIds":["seed-org-test-club"],"eventStartDate":"2027-02-20",""" +
            """"eventEndDate":"2027-02-21","hostCountry":"ES","hostCity":"Madrid","venueName":"Club","venueAddress":"Calle 1",""" +
            """"contactEmail":"org@example.test","isTeams":false,"numRounds":2,"roundSchedules":[{"roundId":1,"date":"2027-02-20",""" +
            """"startTime":"11:00"},{"roundId":2,"date":"2027-02-20","startTime":"12:00"}],"timeZone":"Europe/Madrid",""" +
            """"registration":{"maxPlayers":$maxPlayers,"closesOn":null,"slug":"e2e-reg-${currentTimeMillis() % 1_000_000}"}}"""
        val reply = E2eApi.call("POST", "/tournaments", token, body)
        check(reply.status in 200..299) { "The tournament was not created: ${reply.status} ${reply.body}" }
        return reply.json().getString("id")
    }

    /** Registers the EMA player [emaId], with no email to the person. */
    fun add(tournamentId: String, emaId: String) {
        val reply = E2eApi.call("POST", "/tournaments/$tournamentId/registrations", token, """{"emaId":"$emaId","notify":false}""")
        check(reply.status in 200..299) { "$emaId was not registered: ${reply.status} ${reply.body}" }
    }

    /** [count] EMA numbers of the registry of the seed. */
    fun emaIds(count: Int): List<String> {
        val list = E2eApi.call("GET", "/ema-player-registry", token).json().getJSONArray("players")
        return (0 until list.length()).map { list.getJSONObject(it) }
            .filter { !it.optBoolean("disabled") && it.getString("emaId").startsWith("1000") }
            .map { it.getString("emaId") }.sorted().take(count)
    }

    fun registrations(tournamentId: String): List<org.json.JSONObject> {
        val list = E2eApi.call("GET", "/tournaments/$tournamentId/registrations", token).json().getJSONArray("registrations")
        return (0 until list.length()).map { list.getJSONObject(it) }
    }

    fun registration(tournamentId: String, emaId: String): org.json.JSONObject = registrations(tournamentId).first { it.getString("emaId") == emaId }
}
