package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.theme.readableContentColorOn
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

fun formatHexRgb(argb: Int): String {
    val rgb = argb and 0x00FFFFFF
    return "#%06X".format(rgb)
}

private fun parseHexRgb(raw: String): Int? {
    val cleaned = raw.trim().removePrefix("#")
    if (cleaned.length != 6) return null
    val rgb = cleaned.toIntOrNull(16) ?: return null
    return (0xFF shl 24) or (rgb and 0x00FFFFFF)
}

/**
 * Generates an anti-aliased full-spectrum 360-degree Hue + Saturation disc bitmap once.
 * Combined with the Brightness (Value) slider, this exposes all 16,777,216 24-bit RGB colors.
 */
private fun buildHsvWheelBitmap(diameterPx: Int = 260): ImageBitmap {
    val bmp = Bitmap.createBitmap(diameterPx, diameterPx, Bitmap.Config.ARGB_8888)
    val radius = diameterPx / 2f
    val hsv = FloatArray(3)
    hsv[2] = 1f
    val pixels = IntArray(diameterPx * diameterPx)

    for (y in 0 until diameterPx) {
        val dy = (y + 0.5f) - radius
        val rowOffset = y * diameterPx
        for (x in 0 until diameterPx) {
            val dx = (x + 0.5f) - radius
            val dist = hypot(dx, dy)
            if (dist <= radius) {
                val angleDeg = ((Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()) + 360f) % 360f
                hsv[0] = angleDeg
                hsv[1] = (dist / radius).coerceIn(0f, 1f)
                val rgb = AndroidColor.HSVToColor(hsv)
                val edgeAlpha = ((radius - dist).coerceIn(0f, 1.5f) / 1.5f * 255f).roundToInt().coerceIn(0, 255)
                pixels[rowOffset + x] = (edgeAlpha shl 24) or (rgb and 0x00FFFFFF)
            } else {
                pixels[rowOffset + x] = 0
            }
        }
    }
    bmp.setPixels(pixels, 0, diameterPx, 0, 0, diameterPx, diameterPx)
    return bmp.asImageBitmap()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeColorPickerSheet(
    initialArgb: Int,
    onApplyColor: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val wheelBitmap = remember { buildHsvWheelBitmap(260) }

    val initialHsv = remember(initialArgb) {
        FloatArray(3).also { AndroidColor.colorToHSV(initialArgb or 0xFF000000.toInt(), it) }
    }

    var hue by remember(initialArgb) { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember(initialArgb) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(initialArgb) { mutableFloatStateOf(initialHsv[2]) }
    var hexInput by remember(initialArgb) { mutableStateOf(formatHexRgb(initialArgb).removePrefix("#")) }
    var hexError by remember { mutableStateOf(false) }

    val currentArgb = AndroidColor.HSVToColor(floatArrayOf(hue, saturation, value))
    val currentColor = Color(currentArgb)
    val onCurrentColor = readableContentColorOn(currentColor)
    val fullValueColor = Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, 1f)))

    fun syncFromHsv(h: Float, s: Float, v: Float) {
        hue = ((h % 360f) + 360f) % 360f
        saturation = s.coerceIn(0f, 1f)
        value = v.coerceIn(0f, 1f)
        val argb = AndroidColor.HSVToColor(floatArrayOf(hue, saturation, value))
        hexInput = formatHexRgb(argb).removePrefix("#")
        hexError = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Custom Theme Color",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "16.7 million colors · Wheel & HEX code",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = currentColor,
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = onCurrentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 16M Interactive HSV Color Wheel
            Box(
                modifier = Modifier
                    .size(236.dp)
                    .testTag("custom_color_wheel"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val radius = min(cx, cy).coerceAtLeast(1f)
                                val dx = offset.x - cx
                                val dy = offset.y - cy
                                val dist = hypot(dx, dy).coerceAtMost(radius)
                                val angle = ((Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()) + 360f) % 360f
                                syncFromHsv(angle, dist / radius, value)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val radius = min(cx, cy).coerceAtLeast(1f)
                                val dx = change.position.x - cx
                                val dy = change.position.y - cy
                                val dist = hypot(dx, dy).coerceAtMost(radius)
                                val angle = ((Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()) + 360f) % 360f
                                syncFromHsv(angle, dist / radius, value)
                            }
                        }
                ) {
                    val diameter = min(size.width, size.height)
                    val radius = diameter / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val left = (center.x - radius).roundToInt()
                    val top = (center.y - radius).roundToInt()
                    val sizeInt = diameter.roundToInt().coerceAtLeast(1)

                    drawImage(
                        image = wheelBitmap,
                        dstOffset = IntOffset(left, top),
                        dstSize = IntSize(sizeInt, sizeInt)
                    )

                    // Apply live brightness (Value) dimming cleanly over the disc
                    if (value < 0.995f) {
                        drawCircle(
                            color = Color.Black.copy(alpha = (1f - value).coerceIn(0f, 1f)),
                            radius = radius,
                            center = center
                        )
                    }

                    // Crisp outer rim
                    drawCircle(
                        color = Color.White.copy(alpha = 0.25f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )

                    // Reticle position from polar (hue, saturation)
                    val rad = Math.toRadians(hue.toDouble())
                    val thumbX = center.x + (cos(rad) * saturation * radius).toFloat()
                    val thumbY = center.y + (sin(rad) * saturation * radius).toFloat()
                    val thumbCenter = Offset(thumbX, thumbY)

                    drawCircle(
                        color = Color.Black.copy(alpha = 0.45f),
                        radius = 15.dp.toPx(),
                        center = thumbCenter
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 13.5.dp.toPx(),
                        center = thumbCenter
                    )
                    drawCircle(
                        color = currentColor,
                        radius = 10.dp.toPx(),
                        center = thumbCenter
                    )
                }
            }

            // Brightness / Value Slider (gives access to every dark/mid/vivid shade of all 16.7M colors)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Brightness",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${(value * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .testTag("custom_color_brightness_bar")
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val v = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                                syncFromHsv(hue, saturation, v)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val v = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                                syncFromHsv(hue, saturation, v)
                            }
                        }
                ) {
                    val barHeight = 16.dp.toPx()
                    val barTop = (size.height - barHeight) / 2f
                    val corner = CornerRadius(barHeight / 2f, barHeight / 2f)

                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(Color.Black, fullValueColor)),
                        topLeft = Offset(0f, barTop),
                        size = androidx.compose.ui.geometry.Size(size.width, barHeight),
                        cornerRadius = corner
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.25f),
                        topLeft = Offset(0f, barTop),
                        size = androidx.compose.ui.geometry.Size(size.width, barHeight),
                        cornerRadius = corner,
                        style = Stroke(width = 1.dp.toPx())
                    )

                    val thumbRadius = 13.dp.toPx()
                    val thumbX = (value * (size.width - thumbRadius * 2f) + thumbRadius)
                        .coerceIn(thumbRadius, size.width - thumbRadius)
                    val thumbCenter = Offset(thumbX, size.height / 2f)

                    drawCircle(
                        color = Color.Black.copy(alpha = 0.35f),
                        radius = thumbRadius + 1.5.dp.toPx(),
                        center = thumbCenter
                    )
                    drawCircle(
                        color = Color.White,
                        radius = thumbRadius,
                        center = thumbCenter
                    )
                    drawCircle(
                        color = currentColor,
                        radius = thumbRadius - 3.dp.toPx(),
                        center = thumbCenter
                    )
                }
            }

            // HEX Code Input + Live RGB Readout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        val filtered = raw.uppercase()
                            .removePrefix("#")
                            .filter { it in '0'..'9' || it in 'A'..'F' }
                            .take(6)
                        hexInput = filtered
                        val parsed = parseHexRgb(filtered)
                        if (parsed != null) {
                            val hsv = FloatArray(3)
                            AndroidColor.colorToHSV(parsed, hsv)
                            hue = hsv[0]
                            saturation = hsv[1]
                            value = hsv[2]
                            hexError = false
                        } else {
                            hexError = filtered.isNotEmpty()
                        }
                    },
                    label = { Text("HEX Code") },
                    prefix = {
                        Text(
                            text = "#",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    singleLine = true,
                    isError = hexError,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_color_hex_input")
                )

                val r = AndroidColor.red(currentArgb)
                val g = AndroidColor.green(currentArgb)
                val b = AndroidColor.blue(currentArgb)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "RGB",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$r, $g, $b",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("custom_color_cancel_button")
                ) {
                    Text("Cancel", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = {
                        onApplyColor(currentColor.toArgb())
                        onDismiss()
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = currentColor,
                        contentColor = onCurrentColor
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("custom_color_apply_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Apply ${formatHexRgb(currentArgb)}",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
