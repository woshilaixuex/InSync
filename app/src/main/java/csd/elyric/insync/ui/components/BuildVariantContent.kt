package csd.elyric.insync.ui.components

import androidx.compose.runtime.Composable
import csd.elyric.insync.BuildConfig

/** Defaults to the current build type. Pass a Gradle feature flag to switch just one component. */
@Composable
fun BuildVariantContent(
    debug: @Composable () -> Unit,
    release: @Composable () -> Unit,
    useDebug: Boolean = BuildConfig.DEBUG,
) {
    if (useDebug) debug() else release()
}
