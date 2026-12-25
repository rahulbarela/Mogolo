package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.*
import com.example.ui.theme.*

val StudioPrimaryGradient = Brush.horizontalGradient(
    colors = listOf(NeonMagenta, NeonPurple)
)

val StudioRenderGradient = Brush.horizontalGradient(
    colors = listOf(NeonMagentaDeep, NeonMagenta, NeonPurple, NeonViolet)
)

@Composable
fun StudioCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorder)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun StudioGradientButton(
    text: String,
    icon: ImageVector?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    brush: Brush = StudioPrimaryGradient,
    height: androidx.compose.ui.unit.Dp = 48.dp,
    testTag: String = ""
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .height(height)
            .clip(shape)
            .background(
                brush = if (enabled) brush else Brush.horizontalGradient(
                    listOf(StudioSurfaceHighest, StudioSurfaceHighest)
                )
            )
            .border(
                width = 1.dp,
                color = if (enabled) Color.White.copy(alpha = 0.14f) else StudioBorder,
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) TextPrimary else TextDisabled,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) TextPrimary else TextDisabled,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StudioSquareIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = TextSecondary,
    containerColor: Color = StudioSurfaceHigh,
    testTag: String = ""
) {
    Surface(
        modifier = modifier
            .size(48.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, StudioBorder),
        onClick = onClick
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun TemplateThumbnailCard(
    template: FrameTemplate,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) GoldAccent else StudioBorder,
        label = "template_border"
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(64.dp)
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                Brush.verticalGradient(listOf(template.bgStartColor, template.bgEndColor))
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .testTag("template_${template.id}")
    ) {
        if (template.backgroundDrawableRes != null) {
            val previewPainter = if (LocalInspectionMode.current) {
                painterResource(template.backgroundDrawableRes)
            } else null
            AsyncImage(
                model = template.backgroundDrawableRes,
                contentDescription = template.name,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Miniature top & bottom band indicators
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .background(template.topBandColor.copy(alpha = 0.9f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(template.borderColor)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 34.dp, height = 18.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .border(0.75.dp, template.borderColor.copy(alpha = 0.8f), RoundedCornerShape(3.dp))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(template.borderColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .background(template.bottomBandColor.copy(alpha = 0.92f))
            )
        }

        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(GoldAccent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected template",
                    tint = Color.Black,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }
}

@Composable
fun BandTextEditorRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    selectedColor: Color,
    onColorClick: () -> Unit,
    isBold: Boolean,
    onBoldChange: (Boolean) -> Unit,
    inputTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(StudioPrimaryGradient),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Title,
                contentDescription = null,
                tint = TextPrimary,
                modifier = Modifier.size(18.dp)
            )
        }

        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.width(66.dp),
            maxLines = 2,
            lineHeight = 13.sp
        )

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodySmall.copy(
                color = TextPrimary,
                fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = StudioBgAlt,
                unfocusedContainerColor = StudioBgAlt,
                focusedBorderColor = NeonMagenta,
                unfocusedBorderColor = StudioBorder,
                cursorColor = NeonMagenta
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag(inputTag)
        )

        // Color swatch with guaranteed 48dp touch area
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(selectedColor)
                .border(1.5.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                .clickable(onClick = onColorClick)
                .testTag("${inputTag}_color")
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Checkbox(
                checked = isBold,
                onCheckedChange = onBoldChange,
                colors = CheckboxDefaults.colors(
                    checkedColor = NeonMagenta,
                    uncheckedColor = StudioBorder,
                    checkmarkColor = TextPrimary
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("${inputTag}_bold")
            )
            Text(
                text = "Bold",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                fontSize = 9.sp,
                modifier = Modifier.offset(y = (-8).dp)
            )
        }
    }
}

@Composable
fun BlockerSelectorCard(
    selectedOption: BlockerOption,
    selectedPosition: BlockerPosition,
    onSelectOption: (BlockerOption) -> Unit,
    onSelectPosition: (BlockerPosition) -> Unit
) {
    StudioCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = GoldAccent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Blocker Video (Built-in)",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BlockerChip(
                label = "None",
                selected = selectedOption == BlockerOption.NONE,
                activeColor = StudioSurfaceHighest,
                borderActiveColor = TextSecondary,
                onClick = { onSelectOption(BlockerOption.NONE) },
                modifier = Modifier.weight(0.85f)
            )
            BlockerChip(
                label = "Blocker 1",
                selected = selectedOption == BlockerOption.ONE,
                activeColor = BlockerBlue,
                borderActiveColor = BlockerBlueBright,
                onClick = { onSelectOption(BlockerOption.ONE) },
                modifier = Modifier.weight(1f)
            )
            BlockerChip(
                label = "Blocker 2",
                selected = selectedOption == BlockerOption.TWO,
                activeColor = BlockerGreenDeep,
                borderActiveColor = BlockerGreen,
                onClick = { onSelectOption(BlockerOption.TWO) },
                modifier = Modifier.weight(1f)
            )
            BlockerChip(
                label = "Blocker 3",
                selected = selectedOption == BlockerOption.THREE,
                activeColor = BlockerRoseDeep,
                borderActiveColor = BlockerRose,
                onClick = { onSelectOption(BlockerOption.THREE) },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "It sits at:",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            BlockerPosition.entries.forEach { pos ->
                val isSelected = selectedPosition == pos
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) NeonMagentaDeep else StudioSurfaceHigh,
                    border = BorderStroke(1.dp, if (isSelected) NeonMagenta else StudioBorder),
                    onClick = { onSelectPosition(pos) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("blocker_pos_${pos.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = pos.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) TextPrimary else TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BlockerChip(
    label: String,
    selected: Boolean,
    activeColor: Color,
    borderActiveColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag("blocker_${label.lowercase().replace(" ", "_")}"),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) activeColor else activeColor.copy(alpha = 0.22f),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) Color.White.copy(alpha = 0.9f) else borderActiveColor.copy(alpha = 0.5f)
        ),
        onClick = onClick
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                maxLines = 1,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun RenderStatusFooter(
    renderState: RenderState,
    onCancel: () -> Unit,
    onOpenOutput: () -> Unit,
    onShareOutput: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = StudioBgAlt,
        border = BorderStroke(1.dp, StudioBorderSoft)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    val dotColor = when (renderState.phase) {
                        RenderPhase.COMPLETED -> BlockerGreen
                        RenderPhase.FAILED -> BlockerRose
                        RenderPhase.PREPARING, RenderPhase.RENDERING, RenderPhase.SAVING -> NeonMagenta
                        else -> NeonPurple
                    }
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Text(
                        text = renderState.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (renderState.phase == RenderPhase.FAILED) BlockerRose else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                when (renderState.phase) {
                    RenderPhase.PREPARING, RenderPhase.RENDERING, RenderPhase.SAVING -> {
                        TextButton(
                            onClick = onCancel,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("cancel_render_button")
                        ) {
                            Text("CANCEL", color = BlockerRose, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    RenderPhase.COMPLETED -> {
                        Row {
                            IconButton(onClick = onOpenOutput, modifier = Modifier.testTag("play_output_btn")) {
                                Icon(Icons.Rounded.PlayCircle, contentDescription = "Play rendered video", tint = BlockerGreen)
                            }
                            IconButton(onClick = onShareOutput, modifier = Modifier.testTag("share_output_btn")) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share rendered video", tint = CyanAccent)
                            }
                        }
                    }
                    else -> {
                        Text(
                            text = "${renderState.progressPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldBright
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { (renderState.progressPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = when (renderState.phase) {
                    RenderPhase.COMPLETED -> BlockerGreen
                    RenderPhase.FAILED -> BlockerRose
                    else -> NeonMagenta
                },
                trackColor = StudioSurfaceHighest
            )
        }
    }
}
