package com.etologic.mahjongtournamentsuite.presentation.components

/** A phone or a tablet: its main pointer is a finger. A computer with a touch screen and a mouse keeps the mouse. */
private fun primaryPointerIsCoarse(): Boolean = js("window.matchMedia('(pointer: coarse)').matches")

private val coarsePointer: Boolean by lazy { primaryPointerIsCoarse() }

internal actual val pullToRefreshByTouch: Boolean get() = coarsePointer
