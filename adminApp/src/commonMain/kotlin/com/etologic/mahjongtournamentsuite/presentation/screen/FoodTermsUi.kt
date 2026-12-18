package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCheckboxRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsNotice
import com.etologic.mahjongtournamentsuite.presentation.components.MtsNoticeTone
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.reg_food_terms_1
import mahjongtournamentsuite.adminapp.generated.resources.reg_food_terms_2
import mahjongtournamentsuite.adminapp.generated.resources.reg_food_terms_3
import mahjongtournamentsuite.adminapp.generated.resources.reg_food_terms_4
import mahjongtournamentsuite.adminapp.generated.resources.reg_food_terms_accept
import mahjongtournamentsuite.adminapp.generated.resources.reg_food_terms_check
import mahjongtournamentsuite.adminapp.generated.resources.reg_food_terms_hidden
import mahjongtournamentsuite.adminapp.generated.resources.reg_food_terms_intro
import mahjongtournamentsuite.adminapp.generated.resources.reg_food_terms_open
import mahjongtournamentsuite.adminapp.generated.resources.reg_food_terms_title
import org.jetbrains.compose.resources.stringResource

internal const val FOOD_TERMS_NOTICE_TAG = "registrations-food-terms"
internal const val FOOD_TERMS_ACCEPT_TAG = "registrations-food-terms-accept"
internal const val FOOD_TERMS_CHECK_TAG = "registrations-food-terms-check"

/**
 * The food restrictions stay hidden until the organization commits to use them only for the food of its tournaments
 * (Ernesto, 2026-12-18). The notice opens [FoodTermsDialog].
 */
@Composable
internal fun FoodTermsNotice(enabled: Boolean, onOpen: () -> Unit) {
    MtsNotice(
        text = stringResource(Res.string.reg_food_terms_hidden),
        tone = MtsNoticeTone.Warning,
        modifier = Modifier.testTag(FOOD_TERMS_NOTICE_TAG),
        icon = Icons.Default.Restaurant,
        action = {
            FocusedButton(enabled = enabled, onClick = onOpen) { ButtonText(stringResource(Res.string.reg_food_terms_open)) }
        },
    )
}

/** The commitment of the organization, with its box. It is accepted once for every tournament of the organization. */
@Composable
internal fun FoodTermsDialog(onAccept: () -> Unit, onDismiss: () -> Unit) {
    var checked by remember { mutableStateOf(false) }
    TrackedDialog("FoodTerms") {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { ClosableDialogTitle(stringResource(Res.string.reg_food_terms_title), onClose = onDismiss) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                    MtsDialogText(stringResource(Res.string.reg_food_terms_intro))
                    listOf(Res.string.reg_food_terms_1, Res.string.reg_food_terms_2, Res.string.reg_food_terms_3, Res.string.reg_food_terms_4)
                        .forEach { MtsDialogText("• " + stringResource(it)) }
                    MtsCheckboxRow(
                        text = stringResource(Res.string.reg_food_terms_check),
                        checked = checked,
                        onCheckedChange = { checked = it },
                        modifier = Modifier.testTag(FOOD_TERMS_CHECK_TAG),
                    )
                }
            },
            confirmButton = {
                MtsDialogButtons {
                    FocusedButton(
                        enabled = checked,
                        onClick = onAccept,
                        buttonModifier = Modifier.testTag(FOOD_TERMS_ACCEPT_TAG),
                    ) { ButtonText(stringResource(Res.string.reg_food_terms_accept)) }
                }
            },
        )
    }
}
