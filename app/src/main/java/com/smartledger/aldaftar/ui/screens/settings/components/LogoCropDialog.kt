package com.smartledger.aldaftar.ui.screens.settings.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartledger.aldaftar.R
import com.smartledger.aldaftar.ui.components.MizanAnimatedDialog
import com.smartledger.aldaftar.ui.components.MizanDialogActions
import com.smartledger.aldaftar.ui.components.MizanDialogCard
import com.smartledger.aldaftar.ui.components.MizanDialogHeader
import com.smartledger.aldaftar.ui.components.mizanPressScale
import com.smartledger.aldaftar.ui.theme.CairoFontFamily
import com.smartledger.aldaftar.ui.theme.MizanDialogTokens

@Composable
fun LogoCropDialog(
    editingBitmap: Bitmap,
    cropShapeIsCircle: Boolean,
    onCropShapeChange: (Boolean) -> Unit,
    activeThemeColor: Color,
    onRotate: () -> Unit,
    onDismiss: () -> Unit,
    onApply: (scale: Float, offsetX: Float, offsetY: Float) -> Unit
) {
    val density = LocalDensity.current.density
    val haptic = LocalHapticFeedback.current
    val kPx = 200f * density
    val centerPx = kPx / 2f

    var scale by remember { mutableStateOf(1f) }
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }

    val w = editingBitmap.width.toFloat()
    val h = editingBitmap.height.toFloat()
    val s0 = kPx / Math.min(w, h)
    val wDraw = w * s0
    val hDraw = h * s0
    val x0 = (kPx - wDraw) / 2f
    val y0 = (kPx - hDraw) / 2f

    MizanAnimatedDialog(
        onDismissRequest = onDismiss,
        dismissOnClickOutside = false
    ) { dismissDialog ->
        MizanDialogCard(
            maxWidth = MizanDialogTokens.maxWidth,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
        ) {
            MizanDialogHeader(
                title = stringResource(id = R.string.biz_crop_title),
                icon = Icons.Default.Crop,
                iconTint = activeThemeColor,
                onCloseClick = dismissDialog
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant, if (cropShapeIsCircle) CircleShape else RoundedCornerShape(8.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, if (cropShapeIsCircle) CircleShape else RoundedCornerShape(8.dp))
                        .clip(if (cropShapeIsCircle) CircleShape else RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = editingBitmap.asImageBitmap(),
                        contentDescription = stringResource(id = R.string.biz_crop_preview_desc),
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offsetX,
                                translationY = offsetY
                            )
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    scale = (scale * zoom).coerceIn(1f, 5f)
                                    val maxTx = (centerPx - x0) * scale - centerPx
                                    val minTx = centerPx - (x0 + wDraw - centerPx) * scale
                                    val maxTy = (centerPx - y0) * scale - centerPx
                                    val minTy = centerPx - (y0 + hDraw - centerPx) * scale
                                    offsetX = (offsetX + pan.x).coerceIn(minTx, maxTx)
                                    offsetY = (offsetY + pan.y).coerceIn(minTy, maxTy)
                                }
                            },
                        contentScale = ContentScale.Crop
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.biz_zoom_and_pan),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = CairoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = String.format(java.util.Locale.ENGLISH, "%.1fx", scale),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = CairoFontFamily,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            color = activeThemeColor
                        )
                    }
                    Slider(
                        value = scale,
                        onValueChange = { newScale ->
                            scale = newScale
                            val maxTx = (centerPx - x0) * scale - centerPx
                            val minTx = centerPx - (x0 + wDraw - centerPx) * scale
                            val maxTy = (centerPx - y0) * scale - centerPx
                            val minTy = centerPx - (y0 + hDraw - centerPx) * scale
                            offsetX = offsetX.coerceIn(minTx, maxTx)
                            offsetY = offsetY.coerceIn(minTy, maxTy)
                        },
                        valueRange = 1f..5f,
                        colors = SliderDefaults.colors(
                            thumbColor = activeThemeColor,
                            activeTrackColor = activeThemeColor,
                            inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCropShapeChange(false)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .mizanPressScale(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!cropShapeIsCircle) activeThemeColor else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (!cropShapeIsCircle) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.biz_crop_square),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = CairoFontFamily
                        )
                    }

                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCropShapeChange(true)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .mizanPressScale(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (cropShapeIsCircle) activeThemeColor else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (cropShapeIsCircle) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.biz_crop_circle),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = CairoFontFamily
                        )
                    }

                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRotate()
                            scale = 1f
                            offsetX = 0f
                            offsetY = 0f
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .mizanPressScale(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(id = R.string.biz_rotate),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = CairoFontFamily
                        )
                    }
                }

                MizanDialogActions(
                    confirmText = stringResource(id = R.string.biz_btn_apply),
                    onConfirm = { onApply(scale, offsetX, offsetY) },
                    confirmIcon = Icons.Default.Check,
                    confirmContainerColor = activeThemeColor,
                    confirmContentColor = MaterialTheme.colorScheme.onPrimary,
                    cancelText = stringResource(id = R.string.biz_btn_cancel),
                    onCancel = dismissDialog
                )
            }
        }
    }
}
