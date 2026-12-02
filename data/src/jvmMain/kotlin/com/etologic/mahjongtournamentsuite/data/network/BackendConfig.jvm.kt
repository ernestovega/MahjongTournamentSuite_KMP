package com.etologic.mahjongtournamentsuite.data.network

import com.etologic.mahjongtournamentsuite.data.platform.DesktopPlatform

actual fun functionsBaseUrlPlatform(): String = DesktopPlatform.backendUrlOverride ?: PublicSite.apiThroughHosting(functionsDirectUrlPlatform())

actual fun functionsDirectUrlPlatform(): String = DesktopPlatform.backendUrlOverride ?: PublicSite.PRODUCTION_FUNCTIONS

actual fun publicSiteUrlPlatform(): String = PublicSite.PRODUCTION
