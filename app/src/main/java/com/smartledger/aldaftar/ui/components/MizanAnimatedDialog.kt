package com.smartledger.aldaftar.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
<<<<<<< HEAD
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
=======
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
<<<<<<< HEAD
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
=======
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.smartledger.aldaftar.ui.theme.MizanDialogTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
<<<<<<< HEAD
 * Common animated dialog wrapper implementing [MizanDialogTokens] / [MizanAnimationTokens]:
 * Enter: 160ms fade / gentle scale (0.97 -> 1.0)
 * Exit: 120ms fade & scale (1.0 -> 0.97)
 * Uses a single [WindowInsets.safeDrawing] pass with decorFitsSystemWindows = false
 * so Android does not double-resize the dialog window and cause IME jitter.
=======
 * Common animated dialog wrapper implementing Mizan Motion Tokens:
 * Enter: 120ms (Fade In + Scale 0.92 -> 1.0)
 * Exit: 90ms (Fade Out + Subtle Scale 1.0 -> 0.98)
 * Ensures exit animation completes gracefully before dismissing composition.
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
 */
@Composable
fun MizanAnimatedDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    properties: DialogProperties = DialogProperties(
        usePlatformDefaultWidth = false,
<<<<<<< HEAD
        decorFitsSystemWindows = false
=======
        decorFitsSystemWindows = true
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
    ),
    content: @Composable (dismissWithAnimation: () -> Unit) -> Unit
) {
    var isVisible by remember { mutableStateOf(false) }
    var isDismissing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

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

        BackHandler(enabled = true) {
            dismissWithAnimation()
        }

<<<<<<< HEAD
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            if (properties.dismissOnClickOutside) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = dismissWithAnimation
                        )
                )
            }

            AnimatedVisibility(
                visible = isVisible,
                enter = fadeIn(
                    animationSpec = tween(
                        durationMillis = MizanDialogTokens.enterDuration,
                        easing = FastOutSlowInEasing
                    )
                ) + scaleIn(
                    initialScale = 0.97f,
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
                    targetScale = 0.97f,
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
=======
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
            content(dismissWithAnimation)
>>>>>>> b9fc9b943399dcfaa8d8de6a47a0fbd3b155f6c4
        }
    }
}
