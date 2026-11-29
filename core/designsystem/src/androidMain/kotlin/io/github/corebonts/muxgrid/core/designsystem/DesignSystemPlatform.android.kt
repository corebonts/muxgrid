package io.github.corebonts.muxgrid.core.designsystem

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle

@Composable
actual fun rememberMuxStringResolver(): MuxStringResolver {
    val resources = LocalResources.current
    return remember(resources) {
        MuxStringResolver { id -> resources.getString(id) }
    }
}

@Composable
actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    BackHandler(enabled = enabled, onBack = onBack)
}

@Composable
actual fun rememberClipboardCopier(): (label: String, text: String, toastMessage: String?) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { label, text, toastMessage ->
            copyTextToClipboard(
                context = context,
                label = label,
                text = text,
                toastMessage = toastMessage,
            )
        }
    }
}

@Composable
actual fun defaultDetailModalSplitLayout(): Boolean =
    LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

@Composable
actual fun LaunchedEffectWhileActive(
    key1: Any?,
    key2: Any?,
    block: suspend () -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, key1, key2) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            block()
        }
    }
}

@Composable
actual fun Modifier.desktopHover(cornerRadius: Dp, enabled: Boolean): Modifier = this
