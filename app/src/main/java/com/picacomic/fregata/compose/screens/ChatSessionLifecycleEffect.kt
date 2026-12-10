package com.picacomic.fregata.compose.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

@Composable
internal fun ChatSessionLifecycleEffect(
    session: Any?,
    onStart: () -> Unit,
    onLeave: () -> Unit,
) {
    if (session == null) return
    val activity = LocalContext.current.chatActivity()
    DisposableEffect(session, activity) {
        onStart()
        onDispose {
            // The ViewModel and restored page keep the session across Activity recreation.
            if (activity?.isChangingConfigurations != true) onLeave()
        }
    }
}

private tailrec fun Context.chatActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> if (baseContext === this) null else baseContext.chatActivity()
    else -> null
}
