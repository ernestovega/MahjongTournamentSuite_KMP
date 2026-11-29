package com.etologic.mahjongtournamentsuite.data.telemetry

import com.etologic.mahjongtournamentsuite.data.platform.DesktopPlatform
import com.etologic.mahjongtournamentsuite.domain.AppVersion
import com.etologic.mahjongtournamentsuite.domain.telemetry.NoTelemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.Telemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryProperty
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.Locale
import java.util.Properties
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.prefs.Preferences

/**
 * The settings of Analytics for the desktop app. The desktop has no Firebase SDK, so it sends the events to the
 * Measurement Protocol of GA4, in the data stream of the web apps. See docs/telemetry.md.
 * The measurement id is public. The API secret is not in the code: the build of the data module takes it from
 * `mts.ga4.apiSecret` in local.properties (or the variable MTS_GA4_API_SECRET) and puts it in a resource.
 * Without the secret the desktop app sends nothing.
 */
internal object DesktopTelemetryConfig {
    const val MEASUREMENT_ID = "G-M6K6X05YS8"
    const val RESOURCE = "/mts-desktop-telemetry.properties"

    val apiSecret: String by lazy {
        runCatching {
            DesktopTelemetryConfig::class.java.getResourceAsStream(RESOURCE)?.use { stream ->
                Properties().apply { load(stream) }.getProperty("apiSecret")
            }
        }.getOrNull().orEmpty().trim()
    }
}

/**
 * Analytics of the desktop app. It sends nothing before the user accepted.
 */
internal class DesktopTelemetry(
    private val measurementId: String,
    private val apiSecret: String,
    private val env: String,
    /** The collect endpoint of GA4. A test sets the address of a local server. */
    private val endpoint: String = GA4_ENDPOINT,
    /** The node of the Java preferences that holds the consent and the id of the installation. A test uses its own. */
    private val preferencesNode: String = PREFERENCES_NODE,
) : Telemetry {
    private val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()
    private val clientId = readClientId(preferencesNode)
    private val sessionId = System.currentTimeMillis() / 1000
    private val properties = ConcurrentHashMap<String, String>()
    private val preferences = Preferences.userRoot().node(preferencesNode)
    private var consent = runCatching { preferences.getBoolean(CONSENT_KEY, false) }.getOrDefault(false)
    // The answer of this run counts even when the preferences cannot be saved.
    private var answered = runCatching { preferences.get(CONSENT_KEY, null) != null }.getOrDefault(false)
    private val device = desktopDevice()

    init {
        properties[TelemetryProperty.PLATFORM] = "desktop"
        properties[TelemetryProperty.ENVIRONMENT] = env
        properties[TelemetryProperty.LANGUAGE] = Locale.getDefault().language
    }

    override val requiresConsent: Boolean = true

    override fun hasConsent(): Boolean = consent

    override fun hasAnswered(): Boolean = answered

    override fun setConsent(granted: Boolean) {
        consent = granted
        answered = true
        runCatching { preferences.putBoolean(CONSENT_KEY, granted) }
    }

    override fun event(name: String, params: Map<String, Any>) {
        send(name, params)
    }

    override fun screen(name: String) {
        event("screen_view", mapOf("screen_name" to name))
    }

    /** The error log of the API takes handled errors. The decorator sends them there and counts them as events. */
    override fun error(throwable: Throwable, area: String) = Unit

    override fun userProperty(name: String, value: String?) {
        if (value == null) properties.remove(name) else properties[name] = value
    }

    private fun send(name: String, params: Map<String, Any>) {
        if (!consent) return
        runCatching {
            val body = measurementBody(clientId, properties, sessionId, name, params, device)
            val request = HttpRequest.newBuilder(
                URI("$endpoint?measurement_id=$measurementId&api_secret=$apiSecret"),
            ).timeout(Duration.ofSeconds(5)).POST(HttpRequest.BodyPublishers.ofString(body)).build()
            client.sendAsync(request, HttpResponse.BodyHandlers.discarding())
        }
    }

    /** A random id for this installation. It holds no data about the person. */
    private fun readClientId(node: String): String = runCatching {
        val preferences = Preferences.userRoot().node(node)
        preferences.get(CLIENT_ID_KEY, null) ?: UUID.randomUUID().toString().also { preferences.put(CLIENT_ID_KEY, it) }
    }.getOrElse { UUID.randomUUID().toString() }

    companion object {
        const val GA4_ENDPOINT = "https://www.google-analytics.com/mp/collect"
        const val PREFERENCES_NODE = "MahjongTournamentSuite"
        private const val CLIENT_ID_KEY = "telemetryClientId"
        private const val CONSENT_KEY = "telemetryConsent"
    }
}

/** The body of one request to the Measurement Protocol of GA4. */
internal fun measurementBody(
    clientId: String,
    properties: Map<String, String>,
    sessionId: Long,
    name: String,
    params: Map<String, Any>,
    device: DesktopDevice? = null,
): String = JsonObject(
    listOfNotNull(
        "client_id" to JsonPrimitive(clientId),
        device?.let { "device" to it.toJson() },
        "user_properties" to JsonObject(properties.mapValues { JsonObject(mapOf("value" to JsonPrimitive(it.value))) }),
        "events" to JsonArray(
            listOf(
                JsonObject(
                    mapOf(
                        "name" to JsonPrimitive(name),
                        "params" to JsonObject(
                            params.toJsonObject() + mapOf(
                                // Without these two values GA4 does not count the event in the standard reports.
                                "session_id" to JsonPrimitive(sessionId),
                                "engagement_time_msec" to JsonPrimitive(1),
                                "app_version" to JsonPrimitive(AppVersion.admin),
                            ),
                        ),
                    ),
                ),
            ),
        ),
    ).toMap(),
).toString()

/**
 * The system of the computer, for the `device` field of the Measurement Protocol. The Measurement Protocol does not
 * read it by itself, so without it GA4 shows the system of the desktop app as "(not set)". It holds no personal data.
 * [operatingSystem] uses the names that GA4 shows for the web: Windows, Macintosh and Linux.
 */
internal data class DesktopDevice(val operatingSystem: String, val operatingSystemVersion: String, val language: String) {
    fun toJson() = JsonObject(
        mapOf(
            "category" to JsonPrimitive("desktop"),
            "operating_system" to JsonPrimitive(operatingSystem),
            "operating_system_version" to JsonPrimitive(operatingSystemVersion),
            "language" to JsonPrimitive(language),
        ),
    )
}

/**
 * The device from the Java values `os.name` and `os.version`. Windows 11 says version 10.0, but its name is
 * "Windows 11", so the version of Windows comes from the name.
 */
internal fun desktopDevice(
    osName: String = System.getProperty("os.name").orEmpty(),
    osVersion: String = System.getProperty("os.version").orEmpty(),
    language: String = Locale.getDefault().toLanguageTag(),
): DesktopDevice {
    val name = osName.trim()
    val lower = name.lowercase(Locale.ROOT)
    return when {
        lower.startsWith("windows") -> DesktopDevice(
            "Windows",
            name.substringAfter(' ', "").trim().ifEmpty { osVersion.trim() },
            language,
        )
        lower.startsWith("mac") -> DesktopDevice("Macintosh", osVersion.trim(), language)
        lower.contains("linux") -> DesktopDevice("Linux", osVersion.trim(), language)
        else -> DesktopDevice(name.ifEmpty { "(not set)" }, osVersion.trim(), language)
    }
}

/** A file in the home folder. A crash writes it, and the next start sends it. */
internal class FilePendingCrashStore(private val file: File) : PendingCrashStore {
    override fun save(json: String) {
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(json)
        }
    }

    override fun take(): String? = runCatching {
        if (file.exists()) file.readText().also { file.delete() } else null
    }.getOrNull()
}

/** The Analytics of the desktop app, or [NoTelemetry] while the measurement id or the API secret is empty. */
internal fun desktopAnalytics(measurementId: String, apiSecret: String, env: String): Telemetry = if (measurementId.isBlank() || apiSecret.isBlank()) NoTelemetry else DesktopTelemetry(measurementId, apiSecret, env)

actual fun providePlatformTelemetry(): PlatformTelemetry {
    // jpackage sets this property in an installed app. A run from the IDE or Gradle does not have it.
    val env = if (System.getProperty("jpackage.app-path") != null) "prod" else "dev"
    val analytics = desktopAnalytics(DesktopTelemetryConfig.MEASUREMENT_ID, DesktopTelemetryConfig.apiSecret, env)
    val pending = FilePendingCrashStore(File(System.getProperty("user.home"), ".mahjongtournamentsuite/pending-crash.json"))
    // The desktop app of the suite says which part is open. It has one version, the admin version, for both parts.
    val app = DesktopPlatform.currentApp ?: "admin"
    return PlatformTelemetry(analytics, app, "desktop", env, Locale.getDefault().language, pending, AppVersion.admin)
}

actual fun installCrashHandler(onCrash: (Throwable) -> Unit) {
    val previous = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
        onCrash(throwable)
        previous?.uncaughtException(thread, throwable)
    }
}
