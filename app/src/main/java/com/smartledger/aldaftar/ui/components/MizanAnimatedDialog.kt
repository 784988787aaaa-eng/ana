package com.smartledger.aldaftar.ui.components

import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.smartledger.aldaftar.ui.theme.MizanDialogTokens
import com.smartledger.aldaftar.ui.theme.mizanColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Common animated dialog wrapper implementing [MizanDialogTokens] / [MizanAnimationTokens]:
 * Enter: 160ms fade / gentle scale (0.97 -> 1.0)
 * Exit: 120ms fade & scale (1.0 -> 0.97)
 * Uses a single [WindowInsets.safeDrawing] pass with decorFitsSystemWindows = false
 * so Android does not double-resize the dialog window and cause IME jitter.
 * Renders a deterministic edge-to-edge dim scrim so every dialog has crisp visual focus.
 */
@Composable
fun MizanAnimatedDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    dismissOnClickOutside: Boolean = true,
    properties: DialogProperties = DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
        dismissOnClickOutside = dismissOnClickOutside
    ),
    content: @Composable (dismissWithAnimation: () -> Unit) -> Unit
) {
    val allowOutsideDismiss = dismissOnClickOutside && properties.dismissOnClickOutside
    var isVisible by remember { mutableStateOf(false) }
    var isDismissing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scrimColor = MaterialTheme.mizanColors.dialogScrim

    val dismissWithAnimation: () -> Unit = {
        hideKeyboardAndClearFocus(focusManager, keyboardController)
        if (!isDismissing) {
            isDismissing = true
            isVisible = false
            scope.launch {
                delay(MizanDialogTokens.exitDuration.toLong())
                onDismissRequest()
            }
        }
    }

    LaunchedEffect(Unit) {
        isVisible = true
    }

    DisposableEffect(Unit) {
        onDispose {
            hideKeyboardAndClearFocus(focusManager, keyboardController)
        }
    }

    Dialog(
        onDismissRequest = {
            dismissWithAnimation()
        },
        properties = properties
    ) {
        // A Compose Dialog owns a separate Android Window. Configure it
        // explicitly with SOFT_INPUT_ADJUST_RESIZE and SOFT_INPUT_STATE_UNSPECIFIED
        // so IME resize is deterministic.
        ConfigureDialogImeWindow()

        // Disable Android's inconsistent native dim behind decorFitsSystemWindows=false
        // dialogs so our edge-to-edge Compose scrim provides one uniform, crisp backdrop.
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        DisposableEffect(dialogWindow) {
            dialogWindow?.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            dialogWindow?.setDimAmount(0f)
            onDispose { }
        }

        BackHandler(enabled = true) {
            if (properties.dismissOnBackPress) {
                dismissWithAnimation()
            }
        }

        // Full-screen root owns the edge-to-edge dim scrim (including behind status/nav/IME bars).
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = isVisible,
                enter = fadeIn(
                    animationSpec = tween(
                        durationMillis = MizanDialogTokens.enterDuration,
                        easing = FastOutSlowInEasing
                    )
                ),
                exit = fadeOut(
                    animationSpec = tween(
                        durationMillis = MizanDialogTokens.exitDuration,
                        easing = FastOutLinearInEasing
                    )
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(scrimColor)
                        .then(
                            if (allowOutsideDismiss) {
                                Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = dismissWithAnimation
                                )
                            } else {
                                Modifier
                            }
                        )
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedVisibility(
                    visible = isVisible,
                    enter = fadeIn(
                        animationSpec = tween(
                            durationMillis = MizanDialogTokens.enterDuration,
                            easing = FastOutSlowInEasing
                        )
                    ) + scaleIn(
                        initialScale = MizanDialogTokens.enterScale,
                        animationSpec = tween(
                            durationMillis = MizanDialogTokens.scaleEnterDuration,
                            easing = FastOutSlowInEasing
                        )
                    ),
                    exit = fadeOut(
                        animationSpec = tween(
                            durationMillis = MizanDialogTokens.exitDuration,
                            easing = FastOutLinearInEasing
                        )
                    ) + scaleOut(
                        targetScale = MizanDialogTokens.exitScale,
                        animationSpec = tween(
                            durationMillis = MizanDialogTokens.exitDuration,
                            easing = FastOutLinearInEasing
                        )
                    ),
                    modifier = modifier
                ) {
                    Box(
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        content(dismissWithAnimation)
                    }
                }
            }
        }
    }
}

/**
 * Applies the app-wide dialog dim to a plain platform [androidx.compose.ui.window.Dialog] window,
 * so dialogs that do not use [MizanAnimatedDialog] share exactly the same backdrop strength.
 * Must be called from inside the Dialog content.
 */
@Composable
fun MizanWindowDim() {
    val dimAmount = MaterialTheme.mizanColors.dialogScrim.alpha
    val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect {
        dialogWindow?.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        dialogWindow?.setDimAmount(dimAmount)
    }
}
