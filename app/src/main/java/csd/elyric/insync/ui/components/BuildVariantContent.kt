package csd.elyric.insync.ui.components

import androidx.compose.runtime.Composable
import csd.elyric.insync.BuildConfig

/** 默认按当前构建类型切换内容，也可以传入 Gradle 功能开关单独控制此组件。 */
@Composable
fun BuildVariantContent(
    debug: @Composable () -> Unit,
    release: @Composable () -> Unit,
    useDebug: Boolean = BuildConfig.DEBUG,
) {
    if (useDebug) debug() else release()
}
