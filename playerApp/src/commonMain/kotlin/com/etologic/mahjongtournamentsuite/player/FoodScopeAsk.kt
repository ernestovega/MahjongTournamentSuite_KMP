package com.etologic.mahjongtournamentsuite.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.etologic.mahjongtournamentsuite.presentation.components.FoodScope
import com.etologic.mahjongtournamentsuite.presentation.components.FoodScopeDialog
import com.etologic.mahjongtournamentsuite.presentation.components.FoodScopeQuestion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * Asks a signed-in person who changed its food restrictions in a registration where the change goes: only this
 * tournament or its profile too, and which of its other registrations change too (Ernesto, 2026-12-02). Without an
 * account, without a change or with nothing to ask, the save goes on at once and the profile keeps the change.
 */
internal class FoodScopeAsk(
    private val presenter: PlayerRegistrationPresenter,
    private val tournamentId: String,
    private val scope: CoroutineScope,
) {
    var question by mutableStateOf<FoodScopeQuestion?>(null)
        private set
    private var onAnswer: ((FoodScope) -> Unit)? = null
    private var onCancel: (() -> Unit)? = null

    /** Runs [save] with where the [food] goes, after asking when [changed]. [cancel] runs when the person goes back. */
    fun ask(food: String, changed: Boolean, cancel: () -> Unit, save: (FoodScope) -> Unit) {
        scope.launch {
            val asked = if (changed) presenter.foodQuestion(food, tournamentId) else null
            if (asked == null) {
                save(FoodScope(profile = true, tournaments = emptyList()))
            } else {
                onAnswer = save
                onCancel = cancel
                question = asked
            }
        }
    }

    private fun close(answer: FoodScope?) {
        val save = onAnswer
        val cancel = onCancel
        question = null
        onAnswer = null
        onCancel = null
        if (answer != null) save?.invoke(answer) else cancel?.invoke()
    }

    @Composable
    fun Dialog() {
        question?.let { FoodScopeDialog(it, inRegistration = true, onConfirm = { answer -> close(answer) }, onDismiss = { close(null) }) }
    }
}

@Composable
internal fun rememberFoodScopeAsk(tournamentId: String): FoodScopeAsk {
    val presenter = koinInject<PlayerRegistrationPresenter>()
    val scope = rememberCoroutineScope()
    return remember(tournamentId) { FoodScopeAsk(presenter, tournamentId, scope) }
}
