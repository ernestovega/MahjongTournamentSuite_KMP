package com.etologic.mahjongtournamentsuite.presentation.components

/**
 * Whether the lists move with a finger: Android, iOS and a web page on a touch screen. Only there does pulling a list
 * down from its top load it again. A mouse wheel or a trackpad does not pull, so the desktop and the web with a mouse
 * keep their usual reload: the lists check for changes while they are on screen, and the web page reloads with F5.
 */
internal expect val pullToRefreshByTouch: Boolean
