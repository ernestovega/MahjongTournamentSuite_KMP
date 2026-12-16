package com.etologic.mahjongtournamentsuite.presentation.screenshots

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.DatePeriod
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.PlayerLevel
import com.etologic.mahjongtournamentsuite.domain.model.PlayerStatistics
import com.etologic.mahjongtournamentsuite.domain.model.RankingTable
import com.etologic.mahjongtournamentsuite.domain.model.RivalTally
import com.etologic.mahjongtournamentsuite.domain.model.TableResult
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.UserProfile
import com.etologic.mahjongtournamentsuite.domain.model.displayName
import com.etologic.mahjongtournamentsuite.domain.usecase.CalculateStatisticsUseCase
import com.etologic.mahjongtournamentsuite.domain.usecase.PersonStatisticsData
import com.etologic.mahjongtournamentsuite.domain.usecase.PlayerProfile
import com.etologic.mahjongtournamentsuite.domain.usecase.Standing
import com.etologic.mahjongtournamentsuite.domain.usecase.headToHead
import com.etologic.mahjongtournamentsuite.presentation.components.AppEmptyState
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.AppSuccessDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppTextButton
import com.etologic.mahjongtournamentsuite.presentation.components.AppTopBarButton
import com.etologic.mahjongtournamentsuite.presentation.components.BigNumber
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ChickenIcon
import com.etologic.mahjongtournamentsuite.presentation.components.ComparePlacesCard
import com.etologic.mahjongtournamentsuite.presentation.components.CompareSkillsCard
import com.etologic.mahjongtournamentsuite.presentation.components.CompareTournamentsCard
import com.etologic.mahjongtournamentsuite.presentation.components.ComparisonCard
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableDivider
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableHeaderRow
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableRow
import com.etologic.mahjongtournamentsuite.presentation.components.DateField
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedButton
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedExtendedFloatingActionButton
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedOutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedTextButton
import com.etologic.mahjongtournamentsuite.presentation.components.EdgeTagged
import com.etologic.mahjongtournamentsuite.presentation.components.FitNumber
import com.etologic.mahjongtournamentsuite.presentation.components.HeadToHeadCard
import com.etologic.mahjongtournamentsuite.presentation.components.HeadToHeadPlacesCard
import com.etologic.mahjongtournamentsuite.presentation.components.HeadToHeadSkillsCard
import com.etologic.mahjongtournamentsuite.presentation.components.LastPlaceIcon
import com.etologic.mahjongtournamentsuite.presentation.components.LeadersCard
import com.etologic.mahjongtournamentsuite.presentation.components.LevelChangeTag
import com.etologic.mahjongtournamentsuite.presentation.components.LevelMedal
import com.etologic.mahjongtournamentsuite.presentation.components.LevelMedalTag
import com.etologic.mahjongtournamentsuite.presentation.components.LevelRibbonBadge
import com.etologic.mahjongtournamentsuite.presentation.components.LocalAppVersion
import com.etologic.mahjongtournamentsuite.presentation.components.MenuChoiceButton
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCornerRibbon
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDivider
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSearchBox
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSectionDivider
import com.etologic.mahjongtournamentsuite.presentation.components.NameText
import com.etologic.mahjongtournamentsuite.presentation.components.NumberAndFlagEdgeTag
import com.etologic.mahjongtournamentsuite.presentation.components.PasswordResetConfirmDialog
import com.etologic.mahjongtournamentsuite.presentation.components.PhotoPublicNoticeDialog
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerStandingCard
import com.etologic.mahjongtournamentsuite.presentation.components.PositionTrophy
import com.etologic.mahjongtournamentsuite.presentation.components.ProfileDialog
import com.etologic.mahjongtournamentsuite.presentation.components.ProfileEmaEditor
import com.etologic.mahjongtournamentsuite.presentation.components.ProvideCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.SeatDisplay
import com.etologic.mahjongtournamentsuite.presentation.components.SeatWind
import com.etologic.mahjongtournamentsuite.presentation.components.SectionCard
import com.etologic.mahjongtournamentsuite.presentation.components.SelectField
import com.etologic.mahjongtournamentsuite.presentation.components.SelectOption
import com.etologic.mahjongtournamentsuite.presentation.components.SharedTablesCard
import com.etologic.mahjongtournamentsuite.presentation.components.SignInForm
import com.etologic.mahjongtournamentsuite.presentation.components.SignOutConfirmDialog
import com.etologic.mahjongtournamentsuite.presentation.components.StatCard
import com.etologic.mahjongtournamentsuite.presentation.components.StatGrid
import com.etologic.mahjongtournamentsuite.presentation.components.StatRow
import com.etologic.mahjongtournamentsuite.presentation.components.StatSection
import com.etologic.mahjongtournamentsuite.presentation.components.StatisticsFilterBar
import com.etologic.mahjongtournamentsuite.presentation.components.StatisticsFilters
import com.etologic.mahjongtournamentsuite.presentation.components.StatisticsFiltersDialog
import com.etologic.mahjongtournamentsuite.presentation.components.SuiteAppChooserDialog
import com.etologic.mahjongtournamentsuite.presentation.components.SupportForm
import com.etologic.mahjongtournamentsuite.presentation.components.TableSeatsView
import com.etologic.mahjongtournamentsuite.presentation.components.WindEdgeTag
import com.etologic.mahjongtournamentsuite.presentation.components.WindIcon
import com.etologic.mahjongtournamentsuite.presentation.components.bleedHorizontally
import com.etologic.mahjongtournamentsuite.presentation.components.dataTableColumnWidth
import com.etologic.mahjongtournamentsuite.presentation.components.dataTableHeaderStyle
import com.etologic.mahjongtournamentsuite.presentation.language.AiTranslationNotice
import com.etologic.mahjongtournamentsuite.presentation.language.AppLanguage
import com.etologic.mahjongtournamentsuite.presentation.language.LanguageController
import com.etologic.mahjongtournamentsuite.presentation.language.LocalLanguageController
import com.etologic.mahjongtournamentsuite.presentation.telemetry.AnalyticsConsent
import com.etologic.mahjongtournamentsuite.presentation.telemetry.ConsentScreen
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalAnalyticsConsent
import com.etologic.mahjongtournamentsuite.presentation.theme.LocalThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsSpacing
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import com.etologic.mahjongtournamentsuite.screenshots.Variant
import com.etologic.mahjongtournamentsuite.screenshots.componentDialogVariants
import com.etologic.mahjongtournamentsuite.screenshots.componentVariants
import com.etologic.mahjongtournamentsuite.screenshots.dialogVariants
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData
import com.etologic.mahjongtournamentsuite.screenshots.narrowInEveryLanguage
import com.etologic.mahjongtournamentsuite.screenshots.screenshots
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.photo_public_notice_hide
import mahjongtournamentsuite.ui.generated.resources.photo_public_notice_text
import org.jetbrains.compose.resources.stringResource
import kotlin.test.Test

/** The shared components of both apps (module ui), each one in its states, light and dark. */
@OptIn(ExperimentalTestApi::class)
class UiComponentsScreenshotTest {
    /** A component in the theme of the apps. [scroll] false is for content that fills the window itself. */
    private fun component(
        name: String,
        scroll: Boolean = true,
        variants: List<Variant> = componentVariants,
        content: @Composable () -> Unit,
    ) = screenshots("components/$name", variants) { variant ->
        val preference = if (variant.dark) ThemePreference.Dark else ThemePreference.Light
        CompositionLocalProvider(LocalThemeController provides ThemeController(preference, variant.dark, {})) {
            MtsTheme(useDarkTheme = variant.dark) {
                ProvideCompactLayout {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        if (scroll) {
                            Column(
                                Modifier.verticalScroll(rememberScrollState()).padding(MtsTheme.layout.screenGutter),
                                verticalArrangement = Arrangement.spacedBy(MtsSpacing.lg),
                            ) { content() }
                        } else {
                            content()
                        }
                    }
                }
            }
        }
    }

    @Test
    fun buttons() = component("buttons") {
        Row(horizontalArrangement = Arrangement.spacedBy(MtsSpacing.sm)) {
            DebouncedButton(onClick = {}) { Text("Save") }
            DebouncedButton(onClick = {}, enabled = false) { Text("Disabled") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(MtsSpacing.sm)) {
            DebouncedOutlinedButton(onClick = {}) { Text("Cancel") }
            DebouncedOutlinedButton(onClick = {}, enabled = false) { Text("Disabled") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(MtsSpacing.sm)) {
            DebouncedTextButton(onClick = {}) { Text("Text button") }
            AppTextButton(onClick = {}) { Text("App text button") }
        }
        DebouncedExtendedFloatingActionButton(onClick = {}) {
            Icon(Icons.Default.Add, null)
            Text("New tournament")
        }
    }

    /**
     * The look of 2026-12-09 (thread of the oriental touch): a raised card on the edge of a mahjong tile, the divider with
     * the green diamond and the corner ribbons of the marks.
     */
    @Test
    fun tilesDividerAndRibbons() = component("tiles-divider-ribbons") {
        listOf("Playing" to MaterialTheme.colorScheme.tertiary, "Registered" to MtsTheme.colors.ribbonRegistered, "Waiting list" to MtsTheme.colors.warning).forEach { (word, color) ->
            Box(Modifier.fillMaxWidth()) {
                MtsCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(MtsSpacing.lg), verticalArrangement = Arrangement.spacedBy(MtsSpacing.xs)) {
                        Text("Madrid Open 2026", style = MaterialTheme.typography.titleMedium)
                        Text("May 16 - 17, 2026")
                    }
                }
                Box(Modifier.matchParentSize()) { MtsCornerRibbon(word, color, Modifier.align(Alignment.TopEnd)) }
            }
        }
        MtsSectionDivider()
        // The list of the sample keeps the same room above and below each line (Ernesto, 14-dic-2026).
        Column {
            Text("A list: continuous lines between the items", Modifier.padding(vertical = MtsSpacing.sm))
            MtsDivider()
            Text("Second item", Modifier.padding(vertical = MtsSpacing.sm))
        }
        MtsCard(Modifier.fillMaxWidth()) {
            Text("A card without a mark", Modifier.padding(MtsSpacing.lg))
        }
    }

    /**
     * The pieces for older players (5 to 9-dic-2026): a name in up to two lines that ends in "…", a number that always
     * shows whole, the tags on the top edge of a card (number with flag, wind) and the choice of one round from a list.
     */
    @Test
    fun namesNumbersAndEdgeTags() = component("names-numbers-edge-tags") {
        Box(Modifier.width(200.dp)) { NameText("María de los Ángeles Fernández de la Concepción") }
        Box(Modifier.width(200.dp)) { NameText("Ana Ruiz") }
        // A slot narrower than the number: the number still shows whole, centered on its slot.
        Box(Modifier.padding(start = 48.dp).width(40.dp)) { FitNumber("-12345", emphasized = true) }
        Box(Modifier.padding(start = 48.dp).width(40.dp)) { FitNumber("+3.5") }
        EdgeTagged(
            modifier = Modifier.fillMaxWidth(),
            startTags = { NumberAndFlagEdgeTag(11, "ES") },
            endTags = { WindEdgeTag(SeatWind.EAST) },
        ) { topInset ->
            MtsCard(Modifier.fillMaxWidth()) {
                NameText("Lucía Martínez", Modifier.padding(start = MtsSpacing.lg, end = MtsSpacing.lg, top = MtsSpacing.md + topInset, bottom = MtsSpacing.md))
            }
        }
        EdgeTagged(
            modifier = Modifier.fillMaxWidth(),
            startTags = { NumberAndFlagEdgeTag(12, null, highlighted = true) },
            endTags = { WindEdgeTag(SeatWind.NORTH, highlighted = true) },
        ) { topInset ->
            MtsCard(Modifier.fillMaxWidth()) {
                NameText("Lucía Fernández", Modifier.padding(start = MtsSpacing.lg, end = MtsSpacing.lg, top = MtsSpacing.md + topInset, bottom = MtsSpacing.md))
            }
        }
        MenuChoiceButton(
            options = listOf(SelectOption(0, "Whole tournament")) + (1..3).map { SelectOption(it, "Round $it") },
            selected = 2,
            onSelect = {},
        )
    }

    /**
     * The one search field: open while it fits beside its buttons, with an X only when it has text; folded into a
     * magnifier button at the right when it does not fit.
     */
    @Test
    fun searchBox() = component("search-box") {
        MtsSearchBox(value = "", onValueChange = {}, searchDescription = "Search", clearDescription = "Clear")
        MtsSearchBox(value = "madrid", onValueChange = {}, searchDescription = "Search", clearDescription = "Clear")
        MtsSearchBox(value = "", onValueChange = {}, searchDescription = "Search", clearDescription = "Clear") { iconOnly ->
            DebouncedOutlinedButton(onClick = {}) { ButtonText(if (iconOnly) "2" else "Filters 2") }
        }
        // Narrow: it does not fit beside the button and folds into a magnifier.
        Box(Modifier.width(220.dp)) {
            MtsSearchBox(value = "", onValueChange = {}, searchDescription = "Search", clearDescription = "Clear") { iconOnly ->
                DebouncedOutlinedButton(onClick = {}) { ButtonText(if (iconOnly) "2" else "Filters 2") }
            }
        }
        // Narrow with text: open, and the button shows only its short form.
        Box(Modifier.width(220.dp)) {
            MtsSearchBox(value = "madrid", onValueChange = {}, searchDescription = "Search", clearDescription = "Clear") { iconOnly ->
                DebouncedOutlinedButton(onClick = {}) { ButtonText(if (iconOnly) "2" else "Filters 2") }
            }
        }
    }

    @Test
    fun topBar() = component("top-bar", scroll = false) {
        AppScaffold(
            title = "Madrid Open 2026",
            subtitle = "Round 3",
            onBack = {},
            actions = {
                AppTopBarButton(text = "Players", icon = Icons.Default.Person, onClick = {})
                AppTopBarButton(text = "Teams", icon = Icons.Default.Groups, onClick = {})
                AppTopBarButton(text = "Statistics", icon = Icons.Default.QueryStats, onClick = {})
            },
        ) {
            Column(Modifier.padding(MtsTheme.layout.screenGutter), verticalArrangement = Arrangement.spacedBy(MtsSpacing.lg)) {
                SectionCard(title = "Section card", subtitle = "With a subtitle") { Text("The content of the card.") }
                SectionCard(title = "Centered title", centerTitle = true) { Text("Another card.") }
            }
        }
    }

    @Test
    fun fields() = component("fields") {
        val options = listOf(SelectOption("ES", "Spain"), SelectOption("FR", "France"), SelectOption("DE", "Germany"))
        SelectField(label = "Country", options = options, selected = "ES", onSelect = {})
        SelectField(label = "Country", options = options, selected = null, onSelect = {}, required = true)
        SelectField(label = "Country", options = options, selected = null, onSelect = {}, isError = true, supportingText = "Choose a country")
        SelectField(label = "Search", options = options, selected = null, onSelect = {}, compact = true)
        SelectField(label = "Disabled", options = options, selected = "FR", onSelect = {}, enabled = false)
        DateField(label = "First day", value = "2026-05-16", onChange = {})
        DateField(label = "Last day", value = "", onChange = {})
    }

    @Test
    fun dataTable() = component("data-table") {
        SectionCard(title = "Players") {
            // The short columns take the width of their widest word, as the screens do; the name takes the rest.
            val idWidth = dataTableColumnWidth("ID", "1", "2", "3")
            val pointsWidth = dataTableColumnWidth("Points", "12", "9", "7")
            // The rows touch their dividers and reach the edges of the card, so a selected row is lit whole (Ernesto,
            // 14-dic-2026), as the tables of the screens, which have no card around them.
            Column(Modifier.bleedHorizontally(MtsTheme.layout.cardPadding)) {
                // Column titles bold and centred, as every table draws them (the widths are measured in that style).
                DataTableHeaderRow(contentPadding = PaddingValues(horizontal = MtsTheme.layout.cardPadding + 12.dp, vertical = 8.dp)) {
                    Text("ID", Modifier.width(idWidth), style = dataTableHeaderStyle())
                    Text("Name", Modifier.weight(1f), style = dataTableHeaderStyle())
                    Text("Points", Modifier.width(pointsWidth), style = dataTableHeaderStyle())
                }
                DataTableDivider()
                listOf(Triple(1, "Lucía Martín", "12"), Triple(2, "Hugo García", "9"), Triple(3, "Claire Dubois", "7")).forEachIndexed { index, (id, name, points) ->
                    DataTableRow(onClick = {}, highlighted = index == 0, contentPadding = PaddingValues(horizontal = MtsTheme.layout.cardPadding + 12.dp, vertical = 10.dp)) {
                        Text("$id", Modifier.width(idWidth), textAlign = TextAlign.Center)
                        Text(name, Modifier.weight(1f), textAlign = TextAlign.Center)
                        Text(points, Modifier.width(pointsWidth), textAlign = TextAlign.Center)
                    }
                    DataTableDivider()
                }
            }
        }
    }

    @Test
    fun levels() = component("levels") {
        Row(horizontalArrangement = Arrangement.spacedBy(MtsSpacing.md)) {
            PlayerLevel.entries.forEach { LevelMedal(it, size = MtsSpacing.xxxl) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(MtsSpacing.md)) {
            PlayerLevel.entries.forEach { LevelMedal(it, size = MtsSpacing.xxxl, laurel = true) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(MtsSpacing.md)) {
            LevelRibbonBadge(PlayerLevel.EXPERT)
            LevelRibbonBadge(PlayerLevel.MASTER)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(MtsSpacing.md)) {
            LevelMedalTag(PlayerLevel.ADVANCED, skillScore = 52.4, provisional = false)
            LevelMedalTag(PlayerLevel.BEGINNER, skillScore = 12.0, provisional = true)
            LevelChangeTag(1.8)
            LevelChangeTag(-0.6)
        }
    }

    @Test
    fun tableSeats() = component("table-seats") {
        Row(horizontalArrangement = Arrangement.spacedBy(MtsSpacing.md)) {
            SeatWind.entries.forEach { WindIcon(it) }
            ChickenIcon()
        }
        Row(horizontalArrangement = Arrangement.spacedBy(MtsSpacing.md)) {
            (1..4).forEach { PositionTrophy(it) }
            LastPlaceIcon()
        }
        Row(horizontalArrangement = Arrangement.spacedBy(MtsSpacing.sm)) {
            listOf("ES", "FR", "DE", "IT", "NL", "PT", "EU", "").forEach { CountryFlag(it) }
        }
        TableSeatsView(
            seats = listOf(
                SeatDisplay("LUCÍA MARTÍN", "37", "2", isMine = true, slotId = 1, country = "ES", level = PlayerLevel.ADVANCED),
                SeatDisplay("HUGO GARCÍA", "93", "4", slotId = 2, country = "ES", level = PlayerLevel.EXPERT),
                SeatDisplay("CLAIRE DUBOIS", "-266", "0", penalty = -10, slotId = 3, country = "FR"),
                SeatDisplay("JONAS BECKER", "136", "1", slotId = 4, country = "DE", level = PlayerLevel.BEGINNER),
            ),
            handNumber = 9,
            centerLabel = "Hand 9",
            showPoints = true,
        )
    }

    @Test
    fun statistics() = component("statistics") {
        StatGrid {
            BigNumber("Tables", "8 of 16")
            BigNumber("Players", "16")
            BigNumber("Hands", "128", info = "Hands with a result")
            BigNumber("Win rate", "24", suffix = "%")
        }
        PlayerStandingCard(position = 2, points = 11.5, score = 214)
        StatCard(title = "Hands", info = "Every hand of the tournament") {
            // The rows follow each other with no gap, as in a StatSection: each one ends with its divider.
            Column {
                StatRow("Won by discard", "62")
                StatRow("Won by self-draw", "46")
                StatRow("Draws", "20")
            }
        }
        StatSection("Section") { StatRow("Best hand", "88") }
        AppEmptyState(Icons.Default.QueryStats, "No statistics yet", "The statistics show when the first hand is saved.")
    }

    @Test
    fun signInForm() = component("sign-in-form", scroll = false) {
        SignInForm(
            email = "ada@example.test",
            onEmailChange = {},
            password = "secret",
            onPasswordChange = {},
            isLoading = false,
            errorMessage = null,
            infoMessage = null,
            emailRequester = remember { FocusRequester() },
            onSubmit = {},
            onForgotPassword = {},
            onErrorDismiss = {},
            onNeedHelp = {},
        )
    }

    @Test
    fun supportForm() = component("support-form", scroll = false) {
        SupportForm(app = "player", initialEmail = "lucia@example.test", onSend = { AppResult.Success(Unit) }, onBack = {})
    }

    /** The top players: a spider chart with the best player of each stat at its corners, over the average player. */
    @Test
    fun statisticsTopPlayers() = component("statistics-top-players", variants = componentVariants + narrowInEveryLanguage) {
        val players = ScreenshotData.tournamentPlayers()
        val tables = (1..4).flatMap { round ->
            (1..4).map { table -> ScreenshotData.table(ScreenshotData.ONGOING, round, table).let { (state, hands) -> RankingTable(state, hands) } }
        }
        val statistics = CalculateStatisticsUseCase()(players, tables, ScreenshotData.ONGOING)
        val byEma = ScreenshotData.players.associateBy { it.emaId }
        val names = players.associate { it.id to (it.assignedEmaId?.let(byEma::get)?.displayName ?: "Player ${it.id}") }
        LeadersCard(statistics, names, photos = emptyMap(), onOpenPlayer = {})
    }

    @Test
    fun statisticsFilterBar() = component("statistics-filter-bar") {
        StatisticsFilterBar(
            filters = StatisticsFilters(
                emaId = ScreenshotData.players.first().emaId,
                rivalEmaId = ScreenshotData.players[1].emaId,
                tournamentCountry = "ES",
                period = DatePeriod.Dates("2025-01-01", "2026-12-31"),
            ),
            onChange = {},
            players = ScreenshotData.players,
            tournaments = ScreenshotData.tournaments,
        )
        StatisticsFilterBar(filters = StatisticsFilters(), onChange = {}, players = ScreenshotData.players, tournaments = ScreenshotData.tournaments)
        StatisticsFilterBar(
            filters = StatisticsFilters(tournamentId = ScreenshotData.tournaments.first().id, playerCountry = ""),
            onChange = {},
            players = ScreenshotData.players,
            tournaments = ScreenshotData.tournaments,
        )
    }

    /** Two players who shared three tables in two tournaments. */
    private fun headToHeadSample(): Triple<PersonStatisticsData, PersonStatisticsData, List<Tournament>> {
        val (first, second) = ScreenshotData.tournaments.take(2)
        val ana = ScreenshotData.players[0]
        val bea = ScreenshotData.players[1]
        fun result(t: Tournament, round: Int, table: Int, place: Int, points: Double, rival: String, behind: Int, dealIns: Int, selfDraws: Int, won: Int, best: Int) = TableResult(
            tournamentId = t.id, roundId = round, tableId = table, seat = 0, position = place, score = ((points - 2) * 25).toInt(), points = points,
            hasHands = true, handsPlayed = 16, handsWon = won, selfDraws = selfDraws, bestHand = best,
            dealIns = dealIns + 1, winningScoreSum = won * (8 + best / 4),
            rivals = listOf(RivalTally(rival, tablesBehind = behind, discardLosses = dealIns, selfDrawLosses = 0)),
        )
        val mine = listOf(
            first to listOf(result(first, 2, 4, 1, 4.0, bea.emaId, 0, 1, 2, 5, 48), result(first, 5, 1, 3, 1.0, bea.emaId, 1, 2, 0, 2, 16)),
            second to listOf(result(second, 3, 7, 2, 2.0, bea.emaId, 0, 0, 1, 3, 24)),
        )
        val theirs = listOf(
            first to listOf(result(first, 2, 4, 4, 0.0, ana.emaId, 1, 0, 0, 1, 8), result(first, 5, 1, 1, 4.0, ana.emaId, 0, 0, 3, 6, 64)),
            second to listOf(result(second, 3, 7, 3, 1.0, ana.emaId, 1, 1, 0, 2, 12)),
        )
        fun person(player: Player, parts: List<Pair<Tournament, List<TableResult>>>) = PersonStatisticsData(
            player.emaId,
            PlayerProfile(player.displayName, player.emaId, player.country, null),
            PlayerStatistics(0, parts.flatMap { it.second }),
            parts.map { it.first to PlayerStatistics(0, it.second) },
        )
        val me = person(ana, mine)
        val rival = person(bea, theirs)
        return Triple(me, rival, listOf(first, second))
    }

    @Test
    fun headToHead() = component("statistics-head-to-head", variants = componentDialogVariants) {
        val (me, rival) = headToHeadSample()
        val h2h = headToHead(me, rival.emaId, rival)
        HeadToHeadCard(h2h, me.profile, rival.profile, Modifier.fillMaxWidth())
        SharedTablesCard(h2h, me.profile, rival.profile, Modifier.fillMaxWidth(), onOpenTable = {})
    }

    @Test
    fun headToHeadCharts() = component("statistics-head-to-head-charts", variants = componentDialogVariants) {
        val (me, rival, tournaments) = headToHeadSample()
        val (first, second) = tournaments
        HeadToHeadSkillsCard(me.overall, rival.overall, me.profile, rival.profile, Modifier.fillMaxWidth())
        HeadToHeadPlacesCard(
            listOf(second, first),
            mine = mapOf(second.id to Standing(rank = 4, of = 40, points = 9.0, score = 30), first.id to Standing(rank = 7, of = 60, points = 12.0, score = 80)),
            theirs = mapOf(second.id to Standing(rank = 11, of = 40, points = 7.0, score = -10), first.id to Standing(rank = 2, of = 60, points = 17.0, score = 150)),
            me = me.profile,
            rival = rival.profile,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    @Test
    fun comparison() = component("statistics-comparison", variants = componentDialogVariants) {
        val (me, rival) = headToHeadSample()
        CompareSkillsCard(me.overall, rival.overall, me.profile, rival.profile, Modifier.fillMaxWidth())
        ComparePlacesCard(me.overall, rival.overall, me.profile, rival.profile, Modifier.fillMaxWidth())
    }

    @Test
    fun comparisonTable() = component("statistics-comparison-table", variants = componentDialogVariants) {
        val (me, rival) = headToHeadSample()
        ComparisonCard(me.overall, rival.overall, me.profile, rival.profile, Modifier.fillMaxWidth())
    }

    @Test
    fun comparisonTournaments() = component("statistics-comparison-tournaments", variants = componentDialogVariants) {
        val (me, rival, tournaments) = headToHeadSample()
        val (first, second) = tournaments
        CompareTournamentsCard(
            mine = listOf(second to Standing(rank = 4, of = 40, points = 9.0, score = 30), first to null),
            theirs = listOf(second to Standing(rank = 11, of = 40, points = 7.0, score = -10), first to Standing(rank = 2, of = 60, points = 17.0, score = 150)),
            me = me.profile,
            rival = rival.profile,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    @Test
    fun statisticsFiltersDialog() = component("dialog-statistics-filters", variants = componentDialogVariants) {
        StatisticsFiltersDialog(
            filters = StatisticsFilters(
                emaId = ScreenshotData.players.first().emaId,
                rivalEmaId = ScreenshotData.players[1].emaId,
                tournamentCountry = "ES",
                period = DatePeriod.Month(2025, 10),
            ),
            players = ScreenshotData.players,
            tournaments = ScreenshotData.tournaments,
            onApply = {},
            onDismiss = {},
            opponents = ScreenshotData.players.drop(1).take(3).map { it.emaId }.toSet(),
        )
    }

    @Test
    fun errorDialog() = component("dialog-error", variants = componentDialogVariants) { AppErrorDialog(message = "The server did not answer. Try again in a moment.", onDismiss = {}) }

    @Test
    fun successDialog() = component("dialog-success", variants = componentDialogVariants) { AppSuccessDialog(message = "The invitations are sent.", onDismiss = {}) }

    @Test
    fun signOutDialog() = component("dialog-sign-out", variants = componentDialogVariants) { SignOutConfirmDialog(onConfirm = {}, onDismiss = {}) }

    @Test
    fun appChooserDialog() = component("dialog-app-chooser", variants = componentDialogVariants) { SuiteAppChooserDialog(onChoose = {}) }

    @Test
    fun passwordResetConfirmDialog() = component("dialog-password-reset-confirm", variants = componentDialogVariants) {
        PasswordResetConfirmDialog(email = "lucia@example.test", onConfirm = {}, onDismiss = {})
    }

    @Test
    fun aiTranslationDialog() = component("dialog-ai-translation", variants = componentDialogVariants) {
        CompositionLocalProvider(LocalLanguageController provides LanguageController(AppLanguage.Spanish, showAiNotice = true) {}) {
            AiTranslationNotice(onContact = {})
        }
    }

    @Test
    fun consentScreen() = component("consent-screen", scroll = false, variants = dialogVariants) {
        ConsentScreen(onAnswer = {})
    }

    @Test
    fun consentScreenWithDetails() = component("consent-screen-details", scroll = false, variants = dialogVariants) {
        ConsentScreen(onAnswer = {}, initiallyShowDetails = true)
    }

    @Test
    fun profileDialog() = component("dialog-profile", variants = dialogVariants) {
        // With the analytics switch and every account action: logout and delete the account.
        CompositionLocalProvider(LocalAnalyticsConsent provides AnalyticsConsent(true) {}, LocalAppVersion provides "1.0.300") {
            ProfileDialog(
                profile = UserProfile(uid = "player-1", email = "lucia@example.test", alias = "Lucía", emaId = "04010001"),
                onSaveAlias = { AppResult.Success(it.let { alias -> UserProfile("player-1", "lucia@example.test", alias) }) },
                onSavePhoto = { _, _ -> error("unused") },
                onRemovePhoto = { error("unused") },
                onSaved = {},
                onDismiss = {},
                onSignOut = {},
                onDeleteAccount = { AppResult.Success(Unit) },
                // With the switch that hides the photo from the public.
                onSetPublicPhoto = { error("unused") },
            )
        }
    }

    @Test
    fun profileDialogOfASuperAdmin() = component("dialog-profile-super-admin", variants = dialogVariants) {
        // A super admin without EMA number: the field shows anyway, with a pencil that changes it (Ernesto, 2026-12-14).
        CompositionLocalProvider(LocalAppVersion provides "1.0.300") {
            ProfileDialog(
                profile = UserProfile(uid = "admin-1", email = "admin@example.test", alias = "Ernesto", emaId = null),
                onSaveAlias = { error("unused") },
                onSavePhoto = { _, _ -> error("unused") },
                onRemovePhoto = { error("unused") },
                onSaved = {},
                onDismiss = {},
                onSignOut = {},
                emaEditor = ProfileEmaEditor(loadPlayers = { emptyList() }, save = { error("unused") }),
            )
        }
    }

    @Test
    fun photoPublicNoticeDialog() = component("dialog-photo-public-notice", variants = dialogVariants) {
        PhotoPublicNoticeDialog(
            text = stringResource(Res.string.photo_public_notice_text) + "\n\n" + stringResource(Res.string.photo_public_notice_hide),
            onAccept = {},
            onDismiss = {},
        )
    }
}
