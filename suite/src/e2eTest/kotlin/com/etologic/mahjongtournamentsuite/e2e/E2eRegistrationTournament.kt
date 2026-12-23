package com.etologic.mahjongtournamentsuite.e2e

/** A tournament of a test with its registrations open, made and filled through the API of the local backend. */
object E2eRegistrationTournament {
    private val token by lazy { E2eApi.signIn(E2eAccounts.ADMIN) }

    /**
     * Makes the tournament [name] with [maxPlayers] places, after removing any earlier one, accepts the food terms of its
     * club and returns its id. [extras]
     * are the extra options of its form, as the JSON of the API, with a fee of 30 €.
     */
    fun create(name: String, maxPlayers: Int = 4, isTeams: Boolean = false, extras: List<String> = emptyList()): String {
        E2eApi.deleteTournamentsNamed(name)
        val body = """{"name":"$name","shortName":"E2E REG","organizerIds":["seed-org-test-club"],"eventStartDate":"2027-02-20",""" +
            """"eventEndDate":"2027-02-21","hostCountry":"ES","hostCity":"Madrid","venueName":"Club","venueAddress":"Calle 1",""" +
            """"contactEmail":"org@example.test","isTeams":$isTeams,"numRounds":2,"roundSchedules":[{"roundId":1,"date":"2027-02-20",""" +
            """"startTime":"11:00"},{"roundId":2,"date":"2027-02-20","startTime":"12:00"}],"timeZone":"Europe/Madrid",""" +
            """"registration":{"maxPlayers":$maxPlayers,"closesOn":null,"slug":"e2e-reg-${currentTimeMillis() % 1_000_000}"}}"""
        val reply = E2eApi.call("POST", "/tournaments", token, body)
        check(reply.status in 200..299) { "The tournament was not created: ${reply.status} ${reply.body}" }
        val id = reply.json().getString("id")
        // The club accepts to use the food restrictions only for the food, or the organizers would not see them.
        val terms = E2eApi.call("POST", "/tournaments/$id/registrations/food-terms", token, "{}")
        check(terms.status in 200..299) { "The food terms were not accepted: ${terms.status} ${terms.body}" }
        if (extras.isNotEmpty()) {
            val options = E2eApi.call("PUT", "/tournaments/$id/registration-options", token, """{"feeCents":3000,"currency":"EUR","extras":[${extras.joinToString(",")}]}""")
            check(options.status in 200..299) { "The options were not saved: ${options.status} ${options.body}" }
        }
        return id
    }

    /** Registers the EMA player [emaId], with no email to the person. */
    fun add(tournamentId: String, emaId: String) {
        val reply = E2eApi.call("POST", "/tournaments/$tournamentId/registrations", token, """{"emaId":"$emaId","notify":false}""")
        check(reply.status in 200..299) { "$emaId was not registered: ${reply.status} ${reply.body}" }
    }

    /** The organizer puts the registered person [emaId] in the team [teamName], made when it does not exist. */
    fun setTeam(tournamentId: String, emaId: String, teamName: String) {
        val reply = E2eApi.call("PUT", "/tournaments/$tournamentId/registrations/$emaId", token, """{"teamName":"$teamName"}""")
        check(reply.status in 200..299) { "$emaId got no team: ${reply.status} ${reply.body}" }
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
