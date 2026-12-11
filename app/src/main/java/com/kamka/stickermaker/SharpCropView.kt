package com.kamka.stickermaker

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

class SharpCropView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var sourceBitmap: Bitmap? = null
    private val drawPath = Path()
    private var hasPath = false

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#03DAC5")
        style = Paint.Style.STROKE
        strokeWidth = 6f
        strokeJoin = Paint.Join.MITER
        strokeCap = Paint.Cap.SQUARE
    }

    private val fillHintPaint = Paint().apply {
        color = Color.argb(35, 3, 218, 197)
        style = Paint.Style.FILL
    }

    fun setImage(bitmap: Bitmap) {
        sourceBitmap = bitmap
        clearPath()
        invalidate()
    }

    fun clearPath() {
        drawPath.reset()
        hasPath = false
        invalidate()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (sourceBitmap == null) return false
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                drawPath.reset()
                drawPath.moveTo(event.x, event.y)
                hasPath = true
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                drawPath.lineTo(event.x, event.y)
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> {
                drawPath.close()
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bmp = sourceBitmap ?: return

        val scale = minOf(width.toFloat() / bmp.width, height.toFloat() / bmp.height)
        val drawW = bmp.width * scale
        val drawH = bmp.height * scale
        val left = (width - drawW) / 2f
        val top = (height - drawH) / 2f
        val destRect = RectF(left, top, left + drawW, top + drawH)

        canvas.drawBitmap(bmp, null, destRect, null)

        if (hasPath) {
            canvas.drawPath(drawPath, fillHintPaint)
            canvas.drawPath(drawPath, strokePaint)
        }
    }

    fun exportSharpSticker(caption: String, addWhiteBorder: Boolean = true): Bitmap? {
        val bmp = sourceBitmap ?: return null
        if (!hasPath) return null

        val viewScale = minOf(width.toFloat() / bmp.width, height.toFloat() / bmp.height)
        val drawW = bmp.width * viewScale
        val drawH = bmp.height * viewScale
        val left = (width - drawW) / 2f
        val top = (height - drawH) / 2f

        val outSize = 512
        val result = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        val mappedPath = Path(drawPath)
        val matrix = Matrix()

        // Path'i görüntü koordinatına çevir, sonra 512x512 tuvale ortalayarak ölçekle
        matrix.postTranslate(-left, -top)
        matrix.postScale(1f / viewScale, 1f / viewScale)

        val bounds = RectF()
        mappedPath.computeBounds(bounds, true)
        if (bounds.width() <= 1f || bounds.height() <= 1f) return null

        val pad = 36f
        val fitScale = minOf((outSize - pad * 2) / bounds.width(), (outSize - pad * 2) / bounds.height())

        val finalMatrix = Matrix()
        finalMatrix.postTranslate(-left, -top)
        finalMatrix.postScale(1f / viewScale, 1f / viewScale)
        finalMatrix.postTranslate(-bounds.left, -bounds.top)
        finalMatrix.postScale(fitScale, fitScale)
        val finalW = bounds.width() * fitScale
        val finalH = bounds.height() * fitScale
        finalMatrix.postTranslate((outSize - finalW) / 2f, (outSize - finalH) / 2f)

        val sharpCutPath = Path(drawPath)
        sharpCutPath.transform(finalMatrix)

        // Orijinal görseli aynı dönüşümle çiz
        val imgMatrix = Matrix()
        imgMatrix.postTranslate(-left, -top)
        imgMatrix.postScale(1f / viewScale, 1f / viewScale)
        imgMatrix.postTranslate(-bounds.left, -bounds.top)
        imgMatrix.postScale(fitScale, fitScale)
        imgMatrix.postTranslate((outSize - finalW) / 2f, (outSize - finalH) / 2f)

        val cutBitmap = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
        val cutCanvas = Canvas(cutBitmap)
        cutCanvas.save()
        cutCanvas.clipPath(sharpCutPath)
        cutCanvas.drawBitmap(bmp, imgMatrix, null)
        cutCanvas.restore()

        if (addWhiteBorder) {
            val borderPaint = Paint().apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 10f
                strokeJoin = Paint.Join.MITER
                strokeCap = Paint.Cap.SQUARE
            }
            canvas.drawPath(sharpCutPath, borderPaint)
        }

        canvas.drawBitmap(cutBitmap, 0f, 0f, null)

        if (caption.isNotBlank()) {
            val textPaintStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 42f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                style = Paint.Style.STROKE
                strokeWidth = 8f
            }
            val textPaintFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 42f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                style = Paint.Style.FILL
            }
            val yPos = outSize - 24f
            canvas.drawText(caption.uppercase(), outSize / 2f, yPos, textPaintStroke)
            canvas.drawText(caption.uppercase(), outSize / 2f, yPos, textPaintFill)
        }

        return result
    }
}
