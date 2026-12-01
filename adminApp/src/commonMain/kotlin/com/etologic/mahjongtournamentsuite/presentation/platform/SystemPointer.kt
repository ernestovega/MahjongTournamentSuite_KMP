package com.etologic.mahjongtournamentsuite.presentation.platform

import androidx.compose.ui.Modifier

/**
 * Hides the arrow of the mouse over this element while [hidden], so the app can draw its own pointer there: the mallet
 * of the gong. Touch screens have no arrow, so there it changes nothing.
 */
expect fun Modifier.hideSystemPointer(hidden: Boolean): Modifier
