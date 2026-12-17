package com.etologic.mahjongtournamentsuite.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import com.etologic.mahjongtournamentsuite.presentation.theme.LocalMtsWindowWidth
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsWindowWidth

/**
 * Goes to the ranking [kind]: with its tab on a big screen, or with the arrow after the shown ranking on a phone (which
 * shows [kind] when it is the next one).
 */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.chooseRankingKind(kind: RankingKind) {
    waitForIdle()
    val tab = rankingKindTabTag(kind)
    if (onAllNodesWithTag(tab).fetchSemanticsNodes().isNotEmpty()) {
        onNodeWithTag(tab).performSemanticsAction(SemanticsActions.OnClick)
    } else {
        onNodeWithTag(RANKING_NEXT_TAG).performSemanticsAction(SemanticsActions.OnClick)
    }
    waitForIdle()
}

/** [content] laid out as on a phone (compact width), whatever the size of the window of the test. */
@Composable
internal fun AsOnAPhone(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalMtsWindowWidth provides MtsWindowWidth.Compact, content = content)
}
