package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.data.model.BlockerOption
import com.example.data.model.FrameTemplate
import com.example.data.model.ShortsConfig
import com.example.data.model.VideoEditConfig
import java.io.File
import java.io.FileOutputStream

object OverlayBitmapFactory {

    /**
     * Generates a transparent-center overlay PNG bitmap with the selected template's
     * top banner band, bottom banner band, colored bold text, and glowing frame border.
     */
    fun createEditorOverlayBitmap(
        width: Int,
        height: Int,
        template: FrameTemplate,
        config: VideoEditConfig
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val topBandHeight = if (config.fullScreen) height * 0.13f else height * 0.17f
        val bottomBandHeight = if (config.fullScreen) height * 0.11f else height * 0.15f
        val sideFrameWidth = if (config.fullScreen) width * 0.008f else width * 0.09f

        // Top Band Gradient
        val topPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), topBandHeight,
                template.topBandColor.toArgb(),
                template.bgEndColor.copy(alpha = 0.96f).toArgb(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), topBandHeight, topPaint)

        // Bottom Band Gradient
        val bottomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, height - bottomBandHeight, width.toFloat(), height.toFloat(),
                template.bgStartColor.copy(alpha = 0.96f).toArgb(),
                template.bottomBandColor.toArgb(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, height - bottomBandHeight, width.toFloat(), height.toFloat(), bottomPaint)

        // Side Frames for Half-Screen Mode
        if (!config.fullScreen) {
            val sidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, height.toFloat(),
                    template.bgStartColor.copy(alpha = 0.94f).toArgb(),
                    template.bgEndColor.copy(alpha = 0.94f).toArgb(),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, topBandHeight, sideFrameWidth, height - bottomBandHeight, sidePaint)
            canvas.drawRect(width - sideFrameWidth, topBandHeight, width.toFloat(), height - bottomBandHeight, sidePaint)
        }

        // Accent Border Lines
        val strokeW = (height * 0.008f).coerceAtLeast(3f)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = template.borderColor.toArgb()
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, topBandHeight - strokeW, width.toFloat(), topBandHeight, borderPaint)
        canvas.drawRect(0f, height - bottomBandHeight, width.toFloat(), height - bottomBandHeight + strokeW, borderPaint)

        if (!config.fullScreen) {
            val innerRect = RectF(
                sideFrameWidth,
                topBandHeight,
                width - sideFrameWidth,
                height - bottomBandHeight
            )
            val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = template.borderColor.toArgb()
                style = Paint.Style.STROKE
                strokeWidth = strokeW
            }
            canvas.drawRect(innerRect, outlinePaint)
        }

        // Subtle outer border
        val outerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = template.borderColor.copy(alpha = 0.7f).toArgb()
            style = Paint.Style.STROKE
            strokeWidth = strokeW * 0.8f
        }
        canvas.drawRect(
            strokeW * 0.4f,
            strokeW * 0.4f,
            width - strokeW * 0.4f,
            height - strokeW * 0.4f,
            outerBorderPaint
        )

        // Draw Top Band Text
        drawCenteredBandText(
            canvas = canvas,
            text = config.topBandText.trim(),
            color = config.topTextColor,
            isBold = config.topTextBold,
            boxWidth = width * 0.92f,
            centerX = width / 2f,
            centerY = (topBandHeight - strokeW) / 2f,
            textSize = topBandHeight * 0.40f
        )

        // Draw Bottom Band Text
        drawCenteredBandText(
            canvas = canvas,
            text = config.bottomBandText.trim(),
            color = config.bottomTextColor,
            isBold = config.bottomTextBold,
            boxWidth = width * 0.90f,
            centerX = width / 2f,
            centerY = height - (bottomBandHeight - strokeW) / 2f,
            textSize = bottomBandHeight * 0.36f
        )

        return bitmap
    }

    /**
     * Generates a vertical 9:16 overlay PNG bitmap for the SHORTS studio mode.
     */
    fun createShortsOverlayBitmap(
        width: Int,
        height: Int,
        config: ShortsConfig
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val topHeight = height * 0.16f
        val bottomHeight = height * 0.15f

        val topPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, topHeight,
                Color(0xEE0E0D1C).toArgb(),
                Color(0xAA171232).toArgb(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), topHeight, topPaint)

        val bottomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, height - bottomHeight, 0f, height.toFloat(),
                Color(0xAA171232).toArgb(),
                Color(0xEE0E0D1C).toArgb(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, height - bottomHeight, width.toFloat(), height.toFloat(), bottomPaint)

        val barH = (height * 0.005f).coerceAtLeast(4f)
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.accentColor.toArgb()
        }
        canvas.drawRect(0f, topHeight - barH, width.toFloat(), topHeight, accentPaint)
        canvas.drawRect(0f, height - bottomHeight, width.toFloat(), height - bottomHeight + barH, accentPaint)

        drawCenteredBandText(
            canvas = canvas,
            text = config.hookTitle.trim(),
            color = config.topTextColor,
            isBold = true,
            boxWidth = width * 0.88f,
            centerX = width / 2f,
            centerY = topHeight * 0.56f,
            textSize = width * 0.068f
        )

        drawCenteredBandText(
            canvas = canvas,
            text = config.captionText.trim(),
            color = Color.White,
            isBold = true,
            boxWidth = width * 0.86f,
            centerX = width / 2f,
            centerY = height - bottomHeight * 0.52f,
            textSize = width * 0.048f
        )

        return bitmap
    }

    /**
     * Generates a built-in blocker slate PNG for Blocker Two / Blocker Three options.
     */
    fun createBlockerSlateFile(context: Context, option: BlockerOption): File {
        val dir = File(context.cacheDir, "bundled").apply { mkdirs() }
        val file = File(dir, "blocker_slate_${option.name.lowercase()}.png")
        val width = 1280
        val height = 720
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val (startColor, endColor, headline, subline) = when (option) {
            BlockerOption.TWO -> Quad(
                Color(0xFF064E3B).toArgb(),
                Color(0xFF061B1A).toArgb(),
                "LIKE & SUBSCRIBE",
                "NEXT EPISODE COMING SOON"
            )
            BlockerOption.THREE -> Quad(
                Color(0xFF881337).toArgb(),
                Color(0xFF190A1C).toArgb(),
                "FOLLOW & SHARE",
                "THANK YOU FOR WATCHING"
            )
            else -> Quad(
                Color(0xFF1E3A8A).toArgb(),
                Color(0xFF0F172A).toArgb(),
                "SUBSCRIBE NOW",
                "TURN ON NOTIFICATIONS"
            )
        }

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                startColor, endColor, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xFFFFFFFF).copy(alpha = 0.25f).toArgb()
            style = Paint.Style.STROKE
            strokeWidth = 8f
        }
        canvas.drawRoundRect(RectF(48f, 48f, width - 48f, height - 48f), 32f, 32f, borderPaint)

        // Pill badge
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xFFEC4899).toArgb()
        }
        canvas.drawRoundRect(RectF(width / 2f - 170f, height * 0.28f, width / 2f + 170f, height * 0.36f), 40f, 40f, badgePaint)
        drawCenteredBandText(
            canvas, "CREATOR STUDIO", Color.White, true, 300f, width / 2f, height * 0.32f, 26f
        )

        drawCenteredBandText(
            canvas, headline, Color(0xFFFFD54F), true, width * 0.85f, width / 2f, height * 0.50f, 76f
        )
        drawCenteredBandText(
            canvas, subline, Color(0xFFE2E8F0), false, width * 0.80f, width / 2f, height * 0.63f, 36f
        )

        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 92, out)
        }
        bitmap.recycle()
        return file
    }

    private fun drawCenteredBandText(
        canvas: Canvas,
        text: String,
        color: Color,
        isBold: Boolean,
        boxWidth: Float,
        centerX: Float,
        centerY: Float,
        textSize: Float
    ) {
        if (text.isBlank()) return
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color.toArgb()
            this.textSize = textSize.coerceAtLeast(16f)
            typeface = Typeface.create(Typeface.SANS_SERIF, if (isBold) Typeface.BOLD else Typeface.NORMAL)
            setShadowLayer(4f, 0f, 2f, android.graphics.Color.argb(180, 0, 0, 0))
        }
        val ellipsized = TextUtils.ellipsize(text, paint, boxWidth, TextUtils.TruncateAt.END).toString()
        val bounds = Rect()
        paint.getTextBounds(ellipsized, 0, ellipsized.length, bounds)
        val x = centerX - bounds.width() / 2f - bounds.left
        val y = centerY + bounds.height() / 2f - bounds.bottom
        canvas.drawText(ellipsized, x, y, paint)
    }

    private data class Quad(val a: Int, val b: Int, val c: String, val d: String)
}
