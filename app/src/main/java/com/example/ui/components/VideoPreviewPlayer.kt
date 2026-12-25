package com.example.ui.components

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.FrameTemplate
import com.example.data.model.VideoEditConfig
import com.example.engine.MediaMetadataHelper
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun FramedVideoPreview(
    videoUri: Uri?,
    template: FrameTemplate,
    config: VideoEditConfig,
    onLoadDemoClick: () -> Unit,
    modifier: Modifier = Modifier,
    isVerticalShort: Boolean = false,
    shortHookTitle: String = "",
    shortCaption: String = "",
    shortAccent: Color = NeonMagenta,
    shortCropToFill: Boolean = false,
    shortMirror: Boolean = false
) {
    val context = LocalContext.current
    val isPreviewMode = LocalInspectionMode.current
    var isPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var showFullscreen by remember { mutableStateOf(false) }

    val exoPlayer = remember(videoUri, isPreviewMode) {
        if (isPreviewMode || videoUri == null) null
        else ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(videoUri))
            repeatMode = Player.REPEAT_MODE_ALL
            prepare()
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    durationMs = exoPlayer?.duration?.coerceAtLeast(0L) ?: 0L
                }
            }
        }
        exoPlayer?.addListener(listener)
        onDispose {
            exoPlayer?.removeListener(listener)
            exoPlayer?.release()
        }
    }

    LaunchedEffect(exoPlayer, isMuted) {
        exoPlayer?.volume = if (isMuted) 0f else 1f
    }

    LaunchedEffect(exoPlayer, isPlaying) {
        while (exoPlayer != null) {
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
            delay(400L)
        }
    }

    // Subtle live visual pulse when anti-fingerprint motion effect is enabled
    val infiniteTransition = rememberInfiniteTransition(label = "motion_preview")
    val liveScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (config.subtleMotionEffect && isPlaying) 1.05f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale_anim"
    )

    val frameContent: @Composable (Modifier) -> Unit = { boxMod ->
        Box(
            modifier = boxMod
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.verticalGradient(listOf(template.bgStartColor, template.bgEndColor))
                )
                .border(1.5.dp, if (isVerticalShort) shortAccent else template.borderColor, RoundedCornerShape(10.dp))
        ) {
            // Optional template background artwork
            if (!isVerticalShort && template.backgroundDrawableRes != null) {
                val p = if (isPreviewMode) painterResource(template.backgroundDrawableRes) else null
                AsyncImage(
                    model = template.backgroundDrawableRes,
                    contentDescription = null,
                    placeholder = p,
                    error = p,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (videoUri == null) {
                val p = if (isPreviewMode) painterResource(R.drawable.img_preview_empty_bg) else null
                AsyncImage(
                    model = R.drawable.img_preview_empty_bg,
                    contentDescription = null,
                    placeholder = p,
                    error = p,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // Top Band
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isVerticalShort) 38.dp else if (config.fullScreen) 24.dp else 28.dp)
                        .background(
                            if (isVerticalShort) Color(0xDD100E22) else template.topBandColor.copy(alpha = 0.92f)
                        )
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isVerticalShort) shortHookTitle else config.topBandText,
                        color = if (isVerticalShort) config.topTextColor else config.topTextColor,
                        fontSize = if (isVerticalShort) 11.sp else 9.sp,
                        fontWeight = if (isVerticalShort || config.topTextBold) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }

                // Accent Divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(if (isVerticalShort) shortAccent else template.borderColor)
                )

                // Video Viewport
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = if (!isVerticalShort && !config.fullScreen) 18.dp else 0.dp)
                        .background(Color.Black.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (exoPlayer != null) {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    useController = false
                                    resizeMode = if (isVerticalShort && shortCropToFill || (!isVerticalShort && config.fullScreen)) {
                                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                    } else {
                                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                                    }
                                    layoutParams = FrameLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                }
                            },
                            update = { view ->
                                view.player = exoPlayer
                                view.resizeMode = if (isVerticalShort && shortCropToFill || (!isVerticalShort && config.fullScreen)) {
                                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                } else {
                                    AspectRatioFrameLayout.RESIZE_MODE_FIT
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = if (isVerticalShort && shortMirror) -liveScale else liveScale
                                    scaleY = liveScale
                                }
                                .clickable {
                                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                }
                        )

                        if (!isPlaying) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color.Black.copy(alpha = 0.6f))
                                    .clickable { exoPlayer.play() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play preview",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(onClick = onLoadDemoClick)
                                .padding(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayCircleOutline,
                                contentDescription = "No video selected",
                                tint = NeonMagenta,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap to load demo",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Accent Divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(if (isVerticalShort) shortAccent else template.borderColor)
                )

                // Bottom Band
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isVerticalShort) 34.dp else if (config.fullScreen) 20.dp else 24.dp)
                        .background(
                            if (isVerticalShort) Color(0xDD100E22) else template.bottomBandColor.copy(alpha = 0.94f)
                        )
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isVerticalShort) shortCaption else config.bottomBandText,
                        color = if (isVerticalShort) BandWhite else config.bottomTextColor,
                        fontSize = if (isVerticalShort) 10.sp else 8.sp,
                        fontWeight = if (isVerticalShort || config.bottomTextBold) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Bottom translucent player bar
            if (exoPlayer != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() }
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play or pause preview",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "${MediaMetadataHelper.formatDuration(currentPosMs)} / ${MediaMetadataHelper.formatDuration(durationMs)}",
                        color = Color.White,
                        fontSize = 9.sp,
                        style = MaterialTheme.typography.labelSmall
                    )
                    Row {
                        IconButton(onClick = { isMuted = !isMuted }) {
                            Icon(
                                imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Toggle mute",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(onClick = { showFullscreen = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Fullscreen,
                                contentDescription = "Fullscreen preview",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    frameContent(modifier)

    if (showFullscreen && exoPlayer != null) {
        Dialog(
            onDismissRequest = { showFullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Black
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    frameContent(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(if (isVerticalShort) 9f / 16f else 16f / 9f)
                            .align(Alignment.Center)
                            .padding(8.dp)
                    )
                    IconButton(
                        onClick = { showFullscreen = false },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .statusBarsPadding()
                            .padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close fullscreen",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}
