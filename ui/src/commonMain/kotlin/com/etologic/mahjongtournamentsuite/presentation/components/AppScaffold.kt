package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.HorizontalAlignmentLine
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.etologic.mahjongtournamentsuite.presentation.telemetry.ReportScreenLoading
import com.etologic.mahjongtournamentsuite.presentation.theme.LocalMtsAdminApp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.action_back
import mahjongtournamentsuite.ui.generated.resources.menu
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedIconButton as IconButton

private val AppTopBarSidePadding = MtsTheme.spacing.sm

/** The width in dp under which the top bar buttons show only their icons. */
private const val TopBarLabelsMinWidthDp = 600
private val AppLoadingBarHeight = 4.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(
    title: String,
    subtitle: String? = null,
    /**
     * In place of [title] when it does not fit even at its smallest size, such as the short name of a tournament.
     * Its tooltip still shows the full [title].
     */
    shortTitle: String? = null,
    /** In place of [subtitle] when it does not fit even at its smallest size. */
    shortSubtitle: String? = null,
    /** Drawn in place of [subtitle], for a subtitle with more than text, such as a flag. */
    subtitleContent: @Composable (() -> Unit)? = null,
    /** Left of the title and the subtitle, as tall as both, such as the photo of a player. */
    titleLeading: @Composable (() -> Unit)? = null,
    titleAction: @Composable (() -> Unit)? = null,
    isLoading: Boolean = false,
    /**
     * True while the screen has nothing to show yet, on its first load. The logo with a progress below it covers
     * the content, as on the splash and the loading page of the web, in place of a text such as "Loading…".
     * Later loads, such as a refresh or a save, only show the bar below the top bar.
     */
    contentLoading: Boolean = false,
    showProgress: Boolean = isLoading && !contentLoading,
    /**
     * Pulling the content down from its top loads it again, on Android, iOS and the web on a touch screen. Every screen
     * with a list from the server passes it. While it loads, the app logo with a progress below it stays at the top.
     */
    pullToRefresh: PullToRefresh? = null,
    onBack: (() -> Unit)? = null,
    navigationIcon: @Composable (() -> Unit)? = null,
    leadingActions: @Composable (() -> Unit)? = null,
    /**
     * Left of the title, after the back button. On a narrow screen they go into the three-dots menu
     * when the back button is present, and they stay visible when it is not.
     */
    rootLeadingActions: @Composable (() -> Unit)? = null,
    /**
     * Buttons that never go into a menu, such as the switch to the other app inside a tournament (Ernesto,
     * 2026-12-14): always left of the title, after the other buttons, and on a narrow screen after the back button.
     */
    pinnedActions: @Composable (() -> Unit)? = null,
    /**
     * Right of the title. On a narrow screen they go into the three-dots menu. Pass null, never an empty lambda,
     * when the screen or the role of the user has no buttons here: an empty lambda shows a menu that opens nothing.
     */
    actions: @Composable (() -> Unit)? = null,
    /** The main action at the right end of the bar, such as Save. It never goes into a menu (proposal 2026-12-20). */
    primaryAction: @Composable (() -> Unit)? = null,
    floatingActionButton: @Composable (() -> Unit)? = null,
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    /** A short message at the bottom, such as "Link copied", in place of a dialog. Usually a SnackbarHost. */
    snackbarHost: @Composable () -> Unit = {},
    autoFocusFirst: Boolean = true,
    /** The faint app logo behind the content. By default it shows while the screen loads. The web never shows it. */
    showBackgroundLogo: Boolean = isLoading,
    content: @Composable () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val contentFocus = remember { FocusRequester() }
    // The time until the content shows. Telemetry counts it, and the benchmark reads it on the web.
    ReportScreenLoading(isLoading)

    LaunchedEffect(Unit) {
        if (autoFocusFirst) {
            // Wait until the first layout pass. Web focus changes can otherwise
            // run while Compose is still measuring the focus group.
            // The first control of the content gets the focus, not the Back button of the top bar. Since Compose 1.13
            // the content can still have no focus target after the first frame, so try a few frames.
            repeat(AUTO_FOCUS_FRAMES) {
                withFrameNanos { }
                if (runCatching { contentFocus.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            }
            // A content with nothing to focus: the first control of the screen, as before.
            focusManager.moveFocus(FocusDirection.Next)
        }
    }

    val adaptive = LocalAdaptiveTopBar.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compact = adaptive && maxWidth.value < TopBarCompactWidthDp
        // On a phone the top bar buttons lose their labels and keep the icons.
        val topBarLabels = maxWidth.value >= TopBarLabelsMinWidthDp
        Scaffold(
            modifier = Modifier.appFocusGroup(),
            topBar = {
                CompositionLocalProvider(LocalTopBarLabels provides topBarLabels) {
                    // The progress bar covers the bottom edge of the top bar. It takes no height, so the content under it does not move.
                    Box {
                        // The player top bar has no extra padding. The top bar already has 4 dp, and the buttons have their own 12 dp,
                        // so the icons line up with the 16 dp of the content.
                        val sidePadding = if (rootLeadingActions != null) 0.dp else AppTopBarSidePadding
                        val shownTitle = TopBarText(title, shortTitle)
                        val shownSubtitle = subtitle?.let { TopBarText(it, shortSubtitle) }
                        val titleContent: @Composable () -> Unit = {
                            TopBarTitle(shownTitle, shownSubtitle, subtitleContent, titleLeading, titleAction, isLoading)
                        }

                        val navigationContent: @Composable () -> Unit = {
                            Row(
                                modifier = Modifier.padding(start = sidePadding),
                                horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                when {
                                    navigationIcon != null -> {
                                        CompositionLocalProvider(LocalAppButtonsEnabled provides !isLoading) {
                                            navigationIcon()
                                        }
                                    }
                                    onBack != null -> {
                                        AppBackButton(onClick = onBack)
                                    }
                                }

                                if (leadingActions != null) {
                                    CompositionLocalProvider(LocalAppButtonsEnabled provides !isLoading) {
                                        leadingActions()
                                    }
                                }
                                if (rootLeadingActions != null) {
                                    CompositionLocalProvider(LocalAppButtonsEnabled provides !isLoading) {
                                        rootLeadingActions()
                                    }
                                }
                                if (pinnedActions != null) {
                                    CompositionLocalProvider(LocalAppButtonsEnabled provides !isLoading) {
                                        pinnedActions()
                                    }
                                }
                            }
                        }

                        val actionsContent: @Composable () -> Unit = {
                            if (actions != null) {
                                Box(
                                    modifier = Modifier.padding(end = sidePadding),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
                                    ) {
                                        CompositionLocalProvider(LocalAppButtonsEnabled provides !isLoading) {
                                            actions()
                                        }
                                    }
                                }
                            }
                        }

                        val colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MtsTheme.colors.header,
                            titleContentColor = MtsTheme.colors.onHeader,
                            navigationIconContentColor = MtsTheme.colors.onHeaderMuted,
                            actionIconContentColor = MtsTheme.colors.onHeaderMuted,
                        )

                        // With a big text the bar grows, so the title is never cut at the bottom (Ernesto, 2026-12-12).
                        val barHeight = topBarHeight(hasSubtitle = shownSubtitle != null || subtitleContent != null)
                        when {
                            compact -> {
                                // On a phone the bar never has more than two icons: one at the left and one at the right.
                                // The left one is the back button. Without a back button it is the buttons left of the
                                // title, or one menu with them. With a back button those buttons go first in the
                                // three-dots menu at the right, so there is never a second menu at the left.
                                val hasBack = onBack != null && navigationIcon == null
                                val leftButtons: (@Composable () -> Unit)? =
                                    if (navigationIcon == null && leadingActions == null && rootLeadingActions == null) {
                                        null
                                    } else {
                                        {
                                            navigationIcon?.invoke()
                                            leadingActions?.invoke()
                                            rootLeadingActions?.invoke()
                                        }
                                    }
                                val hasLeftIcon = hasBack || leftButtons != null
                                val hasMenuButtons = actions != null || (hasBack && leftButtons != null)
                                // The title button, such as the pencil, joins the menu when the bar already has two icons.
                                val titleActionInMenu = titleAction != null && hasLeftIcon && hasMenuButtons
                                CompositionLocalProvider(LocalTopBarLabels provides false) {
                                    CenterAlignedTopAppBar(
                                        title = if (titleActionInMenu) {
                                            { TopBarTitle(shownTitle, shownSubtitle, subtitleContent, titleLeading, titleAction = null, isLoading) }
                                        } else {
                                            titleContent
                                        },
                                        navigationIcon = {
                                            Row(modifier = Modifier.padding(start = sidePadding), verticalAlignment = Alignment.CenterVertically) {
                                                when {
                                                    hasBack -> AppBackButton(onClick = onBack, showLabel = false)
                                                    // The root buttons of the player stay visible while they fit. More buttons share one menu.
                                                    rootLeadingActions != null && navigationIcon == null && leadingActions == null -> {
                                                        val rightIcons = if (hasMenuButtons || titleAction != null) 1 else 0
                                                        TopBarIconsOrMenu(maxIcons = 2 - rightIcons, isLoading = isLoading, content = rootLeadingActions)
                                                    }
                                                    leftButtons != null -> {
                                                        // Its icon is not the three dots, so it does not look like the menu at the right.
                                                        TopBarOverflowMenu(isLoading, icon = Icons.Default.Menu, content = leftButtons)
                                                    }
                                                }
                                                // Always at the left, after the back button (Ernesto, 2026-12-14).
                                                if (pinnedActions != null) {
                                                    CompositionLocalProvider(LocalAppButtonsEnabled provides !isLoading) {
                                                        pinnedActions()
                                                    }
                                                }
                                            }
                                        },
                                        actions = {
                                            if (hasMenuButtons || titleActionInMenu) {
                                                TopBarOverflowMenu(isLoading) {
                                                    if (hasBack) leftButtons?.invoke()
                                                    if (titleActionInMenu) titleAction()
                                                    actions?.invoke()
                                                }
                                            }
                                            if (primaryAction != null) {
                                                Box(Modifier.padding(end = sidePadding)) {
                                                    CompositionLocalProvider(LocalAppButtonsEnabled provides !isLoading) { primaryAction() }
                                                }
                                            }
                                        },
                                        colors = colors,
                                        expandedHeight = barHeight,
                                    )
                                }
                            }
                            else -> CenterAlignedTopAppBar(
                                title = titleContent,
                                navigationIcon = navigationContent,
                                actions = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        actionsContent()
                                        if (primaryAction != null) {
                                            Box(Modifier.padding(end = sidePadding)) {
                                                CompositionLocalProvider(LocalAppButtonsEnabled provides !isLoading) { primaryAction() }
                                            }
                                        }
                                    }
                                },
                                colors = colors,
                                expandedHeight = barHeight,
                            )
                        }

                        // A pull of the list shows its own indicator, the logo with the progress, so the bar stays hidden.
                        if (showProgress && pullToRefresh?.isRefreshing != true) {
                            SlowLinearLoadingIndicator(Modifier.align(Alignment.BottomCenter))
                        }
                    }
                }
            },
            floatingActionButton = {
                CompositionLocalProvider(LocalAppButtonsEnabled provides !isLoading) {
                    floatingActionButton?.invoke()
                }
            },
            floatingActionButtonPosition = floatingActionButtonPosition,
            snackbarHost = snackbarHost,
            containerColor = MaterialTheme.colorScheme.background,
        ) { padding ->
            PullToRefreshArea(
                pullToRefresh,
                enabled = !contentLoading,
                modifier = Modifier.padding(padding).focusRequester(contentFocus).focusGroup(),
            ) {
                // The content stays in the same place whether the logo shows or not, so it keeps its state.
                AppBackground(showLogo = showBackgroundLogo && showsLoadingBackgroundLogo && !contentLoading) {
                    CompositionLocalProvider(LocalAppButtonsEnabled provides !isLoading) {
                        content()
                    }
                }
                // Over the content, so the content keeps its state.
                if (contentLoading) AppLoading()
            }
        }
    }
}

/** A text of the top bar, and the [short] one that takes its place when it does not fit. */
private class TopBarText(val full: String, short: String?) {
    val short: String? = short?.takeIf { it.isNotBlank() && it != full }
}

/** The title and the subtitle of the top bar, with the picture at the left and the title button at the right. */
@Composable
private fun TopBarTitle(
    title: TopBarText,
    subtitle: TopBarText?,
    subtitleContent: @Composable (() -> Unit)?,
    titleLeading: @Composable (() -> Unit)?,
    titleAction: @Composable (() -> Unit)?,
    isLoading: Boolean,
) {
    // In the admin app a white ADMIN label goes above the title, not beside it, so a long title keeps its width
    // (Ernesto, 2026-11-30).
    if (LocalMtsAdminApp.current) {
        AdminTitleLayout(
            label = { AdminAppLabel() },
            title = { TopBarTitleRow(title, subtitle, subtitleContent, titleLeading, titleAction, isLoading) },
        )
    } else {
        TopBarTitleRow(title, subtitle, subtitleContent, titleLeading, titleAction, isLoading)
    }
}

/** The ADMIN label of the admin app's top bar: white text with no background, like the title (Ernesto, 2026-11-30). */
@Composable
private fun AdminAppLabel() {
    Box(modifier = Modifier.padding(vertical = 1.dp)) {
        Text(
            text = ADMIN_LABEL,
            style = adminLabelStyle(),
            color = MtsTheme.colors.onHeader,
            maxLines = 1,
        )
    }
}

@Composable
private fun adminLabelStyle(): TextStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 12.sp, letterSpacing = 0.8.sp).emphasized()

/**
 * The height of the top bar: the usual one, or more when the user made the text bigger, so the ADMIN label, the title
 * and the subtitle fit with their margins (Ernesto, 2026-12-12). The texts are measured, never shrunk.
 */
@Composable
private fun topBarHeight(hasSubtitle: Boolean): Dp {
    val density = LocalDensity.current
    if (density.fontScale <= 1f) return TopAppBarDefaults.TopAppBarExpandedHeight
    val measurer = rememberTextMeasurer()
    // Like every title, the title of the bar grows with the letters only a little (Ernesto, 15-dic-2026).
    val titleStyle = MaterialTheme.typography.titleLarge.holdingTitle()
    val subtitleStyle = MaterialTheme.typography.bodySmall
    val labelStyle = adminLabelStyle()
    val admin = LocalMtsAdminApp.current
    val subtitleGap = MtsTheme.spacing.xxs
    val needed = remember(density, titleStyle, subtitleStyle, labelStyle, admin, hasSubtitle, subtitleGap) {
        fun heightOf(style: TextStyle) = measurer.measure("Ág", style, maxLines = 1, softWrap = false).size.height
        with(density) {
            var total = heightOf(titleStyle) + (TopBarTextMargin * 2).roundToPx()
            if (hasSubtitle) total += heightOf(subtitleStyle) + subtitleGap.roundToPx()
            if (admin) total += heightOf(labelStyle) + (2.dp + AdminLabelGap).roundToPx()
            total.toDp()
        }
    }
    return maxOf(TopAppBarDefaults.TopAppBarExpandedHeight, needed)
}

/** The space kept above and below the texts of a top bar that grew with a big text. */
private val TopBarTextMargin = 6.dp

/** The same word in every language, like the name of a role. */
private const val ADMIN_LABEL = "ADMIN"

private val AdminSubtitleLift = 3.dp

/** The height of the top bar. The bar grows with its title, so the title takes this height and no more. */
private val AdminTitleHeight = 64.dp

/** The space between the ADMIN label and the title that sets where the title goes, as it always did. */
private val AdminLabelGap = 1.dp

/**
 * The ADMIN label and the title in the height of the bar. The title stays where it always was, and the label goes
 * halfway between the top edge and the capital letters of the title, so it never seems to touch the edge
 * (Ernesto, 2026-11-30).
 */
@Composable
private fun AdminTitleLayout(label: @Composable () -> Unit, title: @Composable () -> Unit) {
    Layout(contents = listOf(label, title)) { (labelMeasurables, titleMeasurables), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0, maxHeight = Constraints.Infinity)
        val labelPlaceable = labelMeasurables.first().measure(loose)
        val titlePlaceable = titleMeasurables.first().measure(loose)
        // As tall as the bar, which grows with a big text, so the title is never cut (Ernesto, 2026-12-12).
        val height = maxOf(AdminTitleHeight.roundToPx(), labelPlaceable.height + AdminLabelGap.roundToPx() + titlePlaceable.height)
            .coerceAtMost(constraints.maxHeight)
        // The label, the gap and the title centered together in the bar, as before: only the label moves.
        val labelGap = AdminLabelGap.roundToPx()
        val titleY = ((height - labelPlaceable.height - labelGap - titlePlaceable.height) / 2).coerceAtLeast(0) + labelPlaceable.height + labelGap
        // The top of the capital letters of the title, inside the title. Without it, the top of the title.
        val capTop = titlePlaceable[TitleCapTop].takeIf { it != AlignmentLine.Unspecified } ?: 0
        val labelY = ((titleY + capTop - labelPlaceable.height) / 2f).roundToInt().coerceAtLeast(0)
        val width = maxOf(labelPlaceable.width, titlePlaceable.width)
        layout(width, height) {
            labelPlaceable.place((width - labelPlaceable.width) / 2, labelY)
            titlePlaceable.place((width - titlePlaceable.width) / 2, titleY)
        }
    }
}

/** The top of the capital letters of the top bar title, measured from its baseline. */
private val TitleCapTop = HorizontalAlignmentLine { a, b -> minOf(a, b) }

/** The height of the capital letters of the title font, in parts of its size. */
private const val TitleCapHeightRatio = 0.77f

@Composable
private fun TopBarTitleRow(
    title: TopBarText,
    subtitle: TopBarText?,
    subtitleContent: @Composable (() -> Unit)?,
    titleLeading: @Composable (() -> Unit)?,
    titleAction: @Composable (() -> Unit)?,
    isLoading: Boolean,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(if (titleLeading != null) MtsTheme.spacing.sm else MtsTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (titleLeading != null) titleLeading()
        Box(modifier = Modifier.weight(1f, fill = false)) {
            if (subtitle == null && subtitleContent == null) {
                EllipsizedTitleText(title, style = LocalTextStyle.current.holdingTitle(), marksCapTop = true)
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xxs),
                    // With a picture on the left, the texts line up on its side.
                    horizontalAlignment = if (titleLeading != null) Alignment.Start else Alignment.CenterHorizontally,
                ) {
                    EllipsizedTitleText(title, style = LocalTextStyle.current.holdingTitle(), marksCapTop = true)
                    // Under the ADMIN label the subtitle goes a little up, so the space above the label and below the
                    // subtitle look the same (Ernesto, 2026-11-30).
                    Box(Modifier.offset(y = if (LocalMtsAdminApp.current) -AdminSubtitleLift else 0.dp)) {
                        if (subtitleContent != null) {
                            ProvideTextStyle(MaterialTheme.typography.bodySmall) { subtitleContent() }
                        } else if (subtitle != null) {
                            EllipsizedTitleText(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                minFontSize = TopBarSubtitleMinFontSize,
                                // Same color as the title, in the light and the dark theme.
                                color = LocalContentColor.current,
                            )
                        }
                    }
                }
            }
        }
        if (titleAction != null) {
            CompositionLocalProvider(LocalAppButtonsEnabled provides !isLoading) {
                titleAction()
            }
        }
    }
}

/**
 * The top bar buttons in a row while there are at most [maxIcons] of them. With more, one menu holds them all,
 * so that the bar keeps its maximum of two icons on a phone.
 */
@Composable
private fun TopBarIconsOrMenu(maxIcons: Int, isLoading: Boolean, content: @Composable () -> Unit) {
    SubcomposeLayout { constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val icons = subcompose("icons") {
            CompositionLocalProvider(LocalAppButtonsEnabled provides !isLoading) { content() }
        }
        val placeables = if (icons.size <= maxIcons) {
            icons.map { it.measure(loose) }
        } else {
            subcompose("menu") { TopBarOverflowMenu(isLoading, icon = Icons.Default.Menu, content = content) }.map { it.measure(loose) }
        }
        val height = placeables.maxOfOrNull { it.height } ?: 0
        layout(placeables.sumOf { it.width }, height) {
            var x = 0
            placeables.forEach {
                it.placeRelative(x, (height - it.height) / 2)
                x += it.width
            }
        }
    }
}

/** The smallest sizes of the title and the subtitle of the top bar. Under them the text ends with "…". */
private val TopBarTitleMinFontSize = 15.sp
private val TopBarSubtitleMinFontSize = 10.sp
private const val TopBarFontSizeStep = 0.5f

/**
 * One-line text. A long text gets smaller, down to [minFontSize], only at the normal text size of the system. When it still does not fit, its short text takes its place,
 * and the text ends with "…" only when even that one does not fit. The tooltip shows the full text when it is cut or shortened.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EllipsizedTitleText(
    text: TopBarText,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    minFontSize: TextUnit = TopBarTitleMinFontSize,
    marksCapTop: Boolean = false,
) {
    val maxFontSize = style.fontSize.takeIf { it.isSpecified } ?: MaterialTheme.typography.titleLarge.fontSize
    // A user who made the text bigger never gets it smaller here: then the short text and "…" do the work (Ernesto,
    // 2026-12-06).
    val enlarged = LocalDensity.current.fontScale > 1f
    val smallest = if (enlarged) maxFontSize else minOf(minFontSize.value, maxFontSize.value).sp
    BoxWithConstraints {
        val measurer = rememberTextMeasurer()
        val maxWidthPx = constraints.maxWidth
        // The text and its size: the full text at the largest size that fits, else the short one, else "…" at the smallest size.
        val (shown, fontSize) = remember(text.full, text.short, style, smallest, maxFontSize, maxWidthPx) {
            fun widthOf(value: String, size: TextUnit) = measurer.measure(value, style.copy(fontSize = size), maxLines = 1, softWrap = false).size.width
            fun largestSizeThatFits(value: String): TextUnit? {
                if (!constraints.hasBoundedWidth) return maxFontSize
                var size = maxFontSize.value
                while (size >= smallest.value) {
                    if (widthOf(value, size.sp) <= maxWidthPx) return size.sp
                    size -= TopBarFontSizeStep
                }
                return null
            }
            largestSizeThatFits(text.full)?.let { text.full to it }
                ?: text.short?.let { short -> largestSizeThatFits(short)?.let { short to it } ?: (short to smallest) }
                ?: (text.full to smallest)
        }
        var isEllipsized by remember(shown) { mutableStateOf(false) }
        AppTooltipBox(text.full, enabled = isEllipsized || shown != text.full) {
            Text(
                text = shown,
                modifier = Modifier.titleLines(fontSize, marksCapTop),
                style = style,
                fontSize = fontSize,
                color = color,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { isEllipsized = it.hasVisualOverflow },
            )
        }
    }
}

/** Gives the text the [TitleCapTop] line, so the ADMIN label can keep its distance to the letters. */
private fun Modifier.titleLines(fontSize: TextUnit, capTop: Boolean): Modifier = if (!capTop) {
    this
} else {
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val baseline = placeable[FirstBaseline]
        val lines = buildMap<AlignmentLine, Int> {
            if (baseline != AlignmentLine.Unspecified) {
                if (capTop && fontSize.isSpecified) put(TitleCapTop, baseline - (TitleCapHeightRatio * fontSize.toPx()).roundToInt())
            }
        }
        layout(placeable.width, placeable.height, lines) { placeable.place(0, 0) }
    }
}

@Composable
private fun SlowLinearLoadingIndicator(
    modifier: Modifier = Modifier,
    height: Dp = AppLoadingBarHeight,
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val indicatorColor = MaterialTheme.colorScheme.tertiary
    val shape = MtsTheme.shapes.pill
    val transition = rememberInfiniteTransition(label = "app-loading")
    val phase by transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
        ),
        label = "phase",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape),
    ) {
        val barWidth = maxWidth * 0.35f
        val barOffset = maxWidth * phase
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .background(trackColor),
        )
        Box(
            modifier = Modifier
                .width(barWidth)
                .height(height)
                .offset(x = barOffset)
                .background(indicatorColor),
        )
    }
}

/** A three-dots button. Its menu shows [content] in a column. */
@Composable
private fun TopBarOverflowMenu(isLoading: Boolean, icon: ImageVector = Icons.Default.MoreVert, content: @Composable () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { menuOpen = true }) {
            Icon(icon, contentDescription = stringResource(Res.string.menu), tint = MtsTheme.colors.onHeader)
        }
        MtsDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            CompositionLocalProvider(
                LocalAppButtonsEnabled provides !isLoading,
                LocalTopBarMenu provides TopBarMenuScope { menuOpen = false },
            ) { content() }
        }
    }
}

@Composable
private fun AppBackButton(onClick: () -> Unit, showLabel: Boolean = true) {
    AppTopBarButton(text = stringResource(Res.string.action_back), icon = Icons.AutoMirrored.Filled.ArrowBack, onClick = onClick, showLabel = showLabel)
}

/** The frames the first focus waits at most for the content to be ready. */
private const val AUTO_FOCUS_FRAMES = 5
