package com.example.render

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.data.WallpaperRepository
import com.example.model.BackdropPreset
import com.example.model.BackgroundTransform
import com.example.model.DesignStyle
import com.example.model.EpochDayUtil
import com.example.model.PlacementScreen
import com.example.model.TextAlignOption
import com.example.model.WallpaperConfig
import com.example.model.WallpaperTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Shared normalized proportion constants so the interactive Compose preview canvas
 * and the exported Bitmap rendered for WallpaperManager match 1:1.
 */
object WallpaperDesignMetrics {
    const val COUNT_FONT_WIDTH_RATIO = 0.145f
    const val EVENT_FONT_WIDTH_RATIO = 0.056f
    const val SUBTITLE_FONT_WIDTH_RATIO = 0.032f
    const val MAX_TEXT_WIDTH_FRACTION = 0.84f
}

object WallpaperRenderer {

    suspend fun applyWallpaper(
        context: Context,
        config: WallpaperConfig
    ): Result<Long> = withContext(Dispatchers.Default) {
        runCatching {
            val manager = WallpaperManager.getInstance(context)
            when (config.wallpaperTarget) {
                WallpaperTarget.HOME -> {
                    val homeBitmap = renderWallpaperBitmap(context, config, PlacementScreen.HOME)
                    try {
                        manager.setBitmap(homeBitmap, null, true, WallpaperManager.FLAG_SYSTEM)
                    } finally {
                        if (!homeBitmap.isRecycled) homeBitmap.recycle()
                    }
                }

                WallpaperTarget.LOCK -> {
                    val lockBitmap = renderWallpaperBitmap(context, config, PlacementScreen.LOCK)
                    try {
                        manager.setBitmap(lockBitmap, null, true, WallpaperManager.FLAG_LOCK)
                    } finally {
                        if (!lockBitmap.isRecycled) lockBitmap.recycle()
                    }
                }

                WallpaperTarget.BOTH -> {
                    if (config.separateScreenLayouts) {
                        val homeBitmap = renderWallpaperBitmap(context, config, PlacementScreen.HOME)
                        try {
                            manager.setBitmap(homeBitmap, null, true, WallpaperManager.FLAG_SYSTEM)
                        } finally {
                            if (!homeBitmap.isRecycled) homeBitmap.recycle()
                        }

                        val lockBitmap = renderWallpaperBitmap(context, config, PlacementScreen.LOCK)
                        try {
                            manager.setBitmap(lockBitmap, null, true, WallpaperManager.FLAG_LOCK)
                        } finally {
                            if (!lockBitmap.isRecycled) lockBitmap.recycle()
                        }
                    } else {
                        val sharedBitmap = renderWallpaperBitmap(context, config, PlacementScreen.HOME)
                        try {
                            manager.setBitmap(
                                sharedBitmap,
                                null,
                                true,
                                WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                            )
                        } finally {
                            if (!sharedBitmap.isRecycled) sharedBitmap.recycle()
                        }
                    }
                }
            }
            val now = System.currentTimeMillis()
            val today = EpochDayUtil.todayEpochDay()
            WallpaperRepository(context.applicationContext).markWallpaperApplied(now, today)
            now
        }
    }

    fun renderWallpaperBitmap(
        context: Context,
        config: WallpaperConfig,
        screen: PlacementScreen = PlacementScreen.HOME
    ): Bitmap {
        val metrics = context.resources.displayMetrics
        val rawW = min(metrics.widthPixels, metrics.heightPixels).coerceAtLeast(1080)
        val rawH = max(metrics.widthPixels, metrics.heightPixels).coerceAtLeast(1920)
        val aspect = rawH.toFloat() / rawW.toFloat()
        val width = rawW.coerceIn(1080, 1440)
        val height = (width * aspect).roundToInt().coerceIn(1920, 3200)

        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        // 1. Background image (center-crop with zoom/pan) or procedural Daymark gradient/abstract backdrop
        canvas.drawColor(Color.rgb(10, 11, 15))
        val screenPreset = config.backdropPresetFor(screen)
        val bgTransform = config.backgroundTransformFor(screen).clamped()
        val decodeZoomBoost = bgTransform.scale.coerceIn(1f, 2f)
        val bgBitmap = decodeBackgroundBitmap(
            context = context,
            config = config,
            screen = screen,
            reqW = (width * decodeZoomBoost).roundToInt(),
            reqH = (height * decodeZoomBoost).roundToInt()
        )
        if (bgBitmap != null) {
            drawCenterCropped(canvas, bgBitmap, width.toFloat(), height.toFloat(), bgTransform)
            bgBitmap.recycle()
        } else {
            drawProceduralBackdrop(canvas, screenPreset, width.toFloat(), height.toFloat(), bgTransform)
        }

        // 2. Scrim dimming + subtle atmospheric vignette
        val scrimAlpha = config.scrimAlphaFor(screen)
        if (scrimAlpha > 0.005f) {
            val scrimPaint = Paint().apply {
                color = Color.argb((scrimAlpha.coerceIn(0f, 0.85f) * 255).roundToInt(), 8, 10, 16)
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrimPaint)
        }
        val subtleVignette = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(
                    Color.argb(65, 6, 8, 14),
                    Color.TRANSPARENT,
                    Color.TRANSPARENT,
                    Color.argb(95, 6, 8, 14)
                ),
                floatArrayOf(0f, 0.25f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), subtleVignette)

        // 3. Load bundled Google Font Typeface
        val typeface = runCatching {
            ResourcesCompat.getFont(context, config.font.fontResId)
        }.getOrNull() ?: Typeface.DEFAULT_BOLD

        val computed = EpochDayUtil.compute(config)
        val textColor = config.textColorArgb.toInt()
        val accentColor = config.accentColorArgb.toInt()

        // 4. Draw Count Element at normalized coordinates for the target screen
        drawCountElement(
            canvas = canvas,
            canvasWidth = width.toFloat(),
            canvasHeight = height.toFloat(),
            text = computed.primaryCountText,
            config = config,
            screen = screen,
            typeface = typeface,
            textColor = textColor,
            accentColor = accentColor
        )

        // 5. Draw Event Element (+ optional subtitle & progress bar) at normalized coordinates
        drawEventElement(
            canvas = canvas,
            canvasWidth = width.toFloat(),
            canvasHeight = height.toFloat(),
            eventText = computed.eventLineText,
            subtitleText = if (config.showDateSubtitle) computed.dateSubtitleText else null,
            showProgress = config.showProgressBar || config.designStyle == DesignStyle.PROGRESS_CARD,
            progressFraction = computed.progressFraction,
            config = config,
            screen = screen,
            typeface = typeface,
            textColor = textColor,
            accentColor = accentColor
        )

        return output
    }

    private fun drawCountElement(
        canvas: Canvas,
        canvasWidth: Float,
        canvasHeight: Float,
        text: String,
        config: WallpaperConfig,
        screen: PlacementScreen,
        typeface: Typeface,
        textColor: Int,
        accentColor: Int
    ) {
        val transform = config.countTransformFor(screen).clamped()
        val cx = transform.xFraction * canvasWidth
        val cy = transform.yFraction * canvasHeight
        val baseSize = canvasWidth * WallpaperDesignMetrics.COUNT_FONT_WIDTH_RATIO * config.font.countScaleMultiplier

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = baseSize
            this.typeface = typeface
            letterSpacing = config.font.letterSpacingEm
            if (config.hasDropShadow) {
                setShadowLayer(baseSize * 0.14f, 0f, baseSize * 0.05f, Color.argb(155, 0, 0, 0))
            }
        }

        val maxBoxWidth = (canvasWidth * WallpaperDesignMetrics.MAX_TEXT_WIDTH_FRACTION).roundToInt()
        val measuredSingleLine = textPaint.measureText(text).roundToInt().coerceIn(1, maxBoxWidth)
        val layout = buildStaticLayout(text, textPaint, measuredSingleLine, config.textAlign)
        val contentW = layout.width.toFloat()
        val contentH = layout.height.toFloat()

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(transform.rotationDeg)
        canvas.scale(transform.scale, transform.scale)

        val padH = baseSize * 0.36f
        val padV = baseSize * 0.20f
        val rect = RectF(
            -contentW / 2f - padH,
            -contentH / 2f - padV,
            contentW / 2f + padH,
            contentH / 2f + padV
        )

        drawStyleBackdrop(
            canvas = canvas,
            rect = rect,
            style = config.designStyle,
            accentColor = accentColor,
            cornerRadius = baseSize * 0.28f,
            isCountBlock = true
        )

        canvas.save()
        canvas.translate(-contentW / 2f, -contentH / 2f)
        layout.draw(canvas)
        canvas.restore()

        if (config.designStyle == DesignStyle.EDITORIAL) {
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                strokeWidth = (canvasWidth * 0.004f).coerceAtLeast(3f)
                strokeCap = Paint.Cap.ROUND
            }
            val barHalfW = (contentW * 0.28f).coerceAtLeast(baseSize * 0.35f)
            val lineY = contentH / 2f + padV * 0.65f
            canvas.drawLine(-barHalfW, lineY, barHalfW, lineY, linePaint)
        }

        canvas.restore()
    }

    private fun drawEventElement(
        canvas: Canvas,
        canvasWidth: Float,
        canvasHeight: Float,
        eventText: String,
        subtitleText: String?,
        showProgress: Boolean,
        progressFraction: Float,
        config: WallpaperConfig,
        screen: PlacementScreen,
        typeface: Typeface,
        textColor: Int,
        accentColor: Int
    ) {
        val transform = config.eventTransformFor(screen).clamped()
        val cx = transform.xFraction * canvasWidth
        val cy = transform.yFraction * canvasHeight
        val baseSize = canvasWidth * WallpaperDesignMetrics.EVENT_FONT_WIDTH_RATIO
        val subSize = canvasWidth * WallpaperDesignMetrics.SUBTITLE_FONT_WIDTH_RATIO

        val eventPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = baseSize
            this.typeface = typeface
            letterSpacing = if (config.isUppercase) 0.12f else 0.02f
            if (config.hasDropShadow) {
                setShadowLayer(baseSize * 0.18f, 0f, baseSize * 0.06f, Color.argb(150, 0, 0, 0))
            }
        }

        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(
                205,
                Color.red(textColor),
                Color.green(textColor),
                Color.blue(textColor)
            )
            textSize = subSize
            this.typeface = Typeface.create(typeface, Typeface.NORMAL)
            letterSpacing = 0.08f
            if (config.hasDropShadow) {
                setShadowLayer(subSize * 0.16f, 0f, subSize * 0.06f, Color.argb(140, 0, 0, 0))
            }
        }

        val maxBoxWidth = (canvasWidth * WallpaperDesignMetrics.MAX_TEXT_WIDTH_FRACTION).roundToInt()
        val desiredEventW = eventPaint.measureText(eventText).roundToInt().coerceIn(1, maxBoxWidth)
        val desiredSubW = subtitleText?.let { subPaint.measureText(it).roundToInt().coerceIn(1, maxBoxWidth) } ?: 0
        val minProgressW = if (showProgress) (canvasWidth * 0.44f).roundToInt() else 0
        val blockW = max(max(desiredEventW, desiredSubW), minProgressW).coerceAtMost(maxBoxWidth)

        val eventLayout = buildStaticLayout(eventText, eventPaint, blockW, config.textAlign)
        val subLayout = subtitleText?.let { buildStaticLayout(it, subPaint, blockW, config.textAlign) }

        val gapAfterEvent = if (subLayout != null) baseSize * 0.26f else 0f
        val progressBarHeight = if (showProgress) (canvasWidth * 0.011f).coerceAtLeast(8f) else 0f
        val gapBeforeProgress = if (showProgress) baseSize * 0.36f else 0f

        val totalH = eventLayout.height +
            gapAfterEvent + (subLayout?.height ?: 0) +
            gapBeforeProgress + progressBarHeight

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(transform.rotationDeg)
        canvas.scale(transform.scale, transform.scale)

        val padH = baseSize * 0.65f
        val padV = baseSize * 0.40f
        val rect = RectF(
            -blockW / 2f - padH,
            -totalH / 2f - padV,
            blockW / 2f + padH,
            totalH / 2f + padV
        )

        drawStyleBackdrop(
            canvas = canvas,
            rect = rect,
            style = config.designStyle,
            accentColor = accentColor,
            cornerRadius = baseSize * 0.55f,
            isCountBlock = false
        )

        var cursorY = -totalH / 2f
        canvas.save()
        canvas.translate(-blockW / 2f, cursorY)
        eventLayout.draw(canvas)
        canvas.restore()
        cursorY += eventLayout.height

        if (subLayout != null) {
            cursorY += gapAfterEvent
            canvas.save()
            canvas.translate(-blockW / 2f, cursorY)
            subLayout.draw(canvas)
            canvas.restore()
            cursorY += subLayout.height
        }

        if (showProgress) {
            cursorY += gapBeforeProgress
            val trackRect = RectF(-blockW / 2f, cursorY, blockW / 2f, cursorY + progressBarHeight)
            val radius = progressBarHeight / 2f
            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(72, 255, 255, 255)
            }
            canvas.drawRoundRect(trackRect, radius, radius, trackPaint)

            val fillW = (blockW * progressFraction.coerceIn(0.04f, 1f))
            val fillRect = RectF(-blockW / 2f, cursorY, -blockW / 2f + fillW, cursorY + progressBarHeight)
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
            }
            canvas.drawRoundRect(fillRect, radius, radius, fillPaint)
        }

        canvas.restore()
    }

    private fun drawStyleBackdrop(
        canvas: Canvas,
        rect: RectF,
        style: DesignStyle,
        accentColor: Int,
        cornerRadius: Float,
        isCountBlock: Boolean
    ) {
        when (style) {
            DesignStyle.MINIMAL -> Unit

            DesignStyle.GLASS_PILL, DesignStyle.PROGRESS_CARD -> {
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(115, 16, 18, 28)
                }
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = 2.5f
                    color = Color.argb(90, 255, 255, 255)
                }
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, fillPaint)
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint)
            }

            DesignStyle.EDITORIAL -> {
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = 2.2f
                    color = Color.argb(125, 246, 244, 238)
                }
                val subtleFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(50, 12, 14, 20)
                }
                canvas.drawRoundRect(rect, 8f, 8f, subtleFill)
                canvas.drawRoundRect(rect, 8f, 8f, borderPaint)
            }

            DesignStyle.TIME_RING -> {
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(if (isCountBlock) 82 else 68, 8, 22, 46)
                }
                val outerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = if (isCountBlock) 3.2f else 2.2f
                    color = Color.argb(145, 121, 227, 232)
                }
                val pillRadius = min(rect.width(), rect.height()) / 2f
                canvas.drawRoundRect(rect, pillRadius, pillRadius, fillPaint)
                canvas.drawRoundRect(rect, pillRadius, pillRadius, outerRingPaint)

                if (isCountBlock) {
                    val accentDot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = accentColor
                    }
                    canvas.drawCircle(rect.centerX(), rect.top, 6f, accentDot)
                }
            }

            DesignStyle.BOLD_POSTER -> {
                val plaqueFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(220, 14, 16, 24)
                }
                canvas.drawRoundRect(rect, cornerRadius * 0.45f, cornerRadius * 0.45f, plaqueFill)
                val accentEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                }
                val edgeWidth = if (isCountBlock) 10f else 7f
                val barRect = RectF(
                    rect.left,
                    rect.top + cornerRadius * 0.25f,
                    rect.left + edgeWidth,
                    rect.bottom - cornerRadius * 0.25f
                )
                canvas.drawRoundRect(barRect, edgeWidth / 2f, edgeWidth / 2f, accentEdge)
            }
        }
    }

    private fun drawProceduralBackdrop(
        canvas: Canvas,
        preset: BackdropPreset,
        width: Float,
        height: Float,
        bgTransform: BackgroundTransform
    ) {
        val clamped = bgTransform.clamped()
        val startColor = preset.gradientStartArgb.toInt()
        val midColor = preset.gradientMidArgb.toInt()
        val endColor = preset.gradientEndArgb.toInt()

        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width * 0.85f, height,
                intArrayOf(startColor, midColor, endColor),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width, height, basePaint)

        canvas.save()
        canvas.translate(
            width / 2f + clamped.offsetXFraction * width,
            height / 2f + clamped.offsetYFraction * height
        )
        canvas.scale(clamped.scale, clamped.scale)
        canvas.translate(-width / 2f, -height / 2f)

        // Subtle luminous orb near upper-center for depth
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.RadialGradient(
                width * 0.78f,
                height * 0.22f,
                width * 0.85f,
                intArrayOf(Color.argb(72, 121, 227, 232), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(-width, -height, width * 2f, height * 2f, glowPaint)

        if (preset.hasAbstractTimeArcs) {
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (width * 0.0032f).coerceAtLeast(2.5f)
                color = Color.argb(46, 255, 255, 255)
            }
            val cx = width * 0.5f
            val cy = height * 0.43f
            listOf(0.24f, 0.38f, 0.54f, 0.72f).forEachIndexed { idx, factor ->
                ringPaint.alpha = (54 - idx * 10).coerceAtLeast(18)
                val r = width * factor
                val oval = RectF(cx - r, cy - r, cx + r, cy + r)
                canvas.drawArc(oval, -60f + idx * 35f, 255f, false, ringPaint)
            }
        }
        canvas.restore()
    }

    private fun buildStaticLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        align: TextAlignOption
    ): StaticLayout {
        val alignment = when (align) {
            TextAlignOption.LEFT -> Layout.Alignment.ALIGN_NORMAL
            TextAlignOption.CENTER -> Layout.Alignment.ALIGN_CENTER
            TextAlignOption.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
        }
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(1))
            .setAlignment(alignment)
            .setIncludePad(false)
            .setLineSpacing(0f, 1.08f)
            .build()
    }

    private fun decodeBackgroundBitmap(
        context: Context,
        config: WallpaperConfig,
        screen: PlacementScreen,
        reqW: Int,
        reqH: Int
    ): Bitmap? {
        val preset = config.backdropPresetFor(screen)
        val customPath = config.customPhotoPathFor(screen)
        if (preset == BackdropPreset.CUSTOM && !customPath.isNullOrBlank()) {
            val file = File(customPath)
            if (file.exists()) {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, opts)
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = calculateInSampleSize(opts.outWidth, opts.outHeight, reqW, reqH)
                }
                return BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
            }
        }
        val resId = preset.drawableResId ?: return null
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, opts)
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(opts.outWidth, opts.outHeight, reqW, reqH)
        }
        return BitmapFactory.decodeResource(context.resources, resId, decodeOpts)
    }

    private fun calculateInSampleSize(srcW: Int, srcH: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (srcH > reqH || srcW > reqW) {
            val halfH = srcH / 2
            val halfW = srcW / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun drawCenterCropped(
        canvas: Canvas,
        source: Bitmap,
        targetW: Float,
        targetH: Float,
        bgTransform: BackgroundTransform
    ) {
        val clamped = bgTransform.clamped()
        val baseScale = max(targetW / source.width.toFloat(), targetH / source.height.toFloat())
        val scaledW = source.width * baseScale
        val scaledH = source.height * baseScale
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        canvas.save()
        canvas.translate(
            targetW / 2f + clamped.offsetXFraction * targetW,
            targetH / 2f + clamped.offsetYFraction * targetH
        )
        canvas.scale(clamped.scale, clamped.scale)
        val destRect = RectF(-scaledW / 2f, -scaledH / 2f, scaledW / 2f, scaledH / 2f)
        canvas.drawBitmap(source, null, destRect, paint)
        canvas.restore()
    }
}
