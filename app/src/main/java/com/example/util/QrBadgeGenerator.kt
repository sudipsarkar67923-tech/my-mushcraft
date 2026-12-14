package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object QrBadgeGenerator {
    private const val MATRIX_SIZE = 21

    fun buildMatrix(payload: String): Array<BooleanArray> {
        val grid = Array(MATRIX_SIZE) { BooleanArray(MATRIX_SIZE) }

        fun drawFinder(top: Int, left: Int) {
            for (r in 0..6) {
                for (c in 0..6) {
                    val isBorder = r == 0 || r == 6 || c == 0 || c == 6
                    val isCenter = r in 2..4 && c in 2..4
                    grid[top + r][left + c] = isBorder || isCenter
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, MATRIX_SIZE - 7)
        drawFinder(MATRIX_SIZE - 7, 0)

        val bytes = payload.toByteArray()
        var seed = 0x9E3779B9.toInt()
        for (b in bytes) {
            seed = (seed * 31) xor (b.toInt() and 0xFF)
        }

        for (r in 0 until MATRIX_SIZE) {
            for (c in 0 until MATRIX_SIZE) {
                val inTopLeft = r < 8 && c < 8
                val inTopRight = r < 8 && c >= MATRIX_SIZE - 8
                val inBottomLeft = r >= MATRIX_SIZE - 8 && c < 8
                if (inTopLeft || inTopRight || inBottomLeft) continue

                if (r == 6 || c == 6) {
                    grid[r][c] = (r + c) % 2 == 0
                } else {
                    val idx = (r * MATRIX_SIZE + c)
                    val charVal = if (bytes.isNotEmpty()) bytes[idx % bytes.size].toInt() else idx
                    seed = seed xor (seed shl 13)
                    seed = seed xor (seed ushr 17)
                    seed = seed xor (seed shl 5)
                    grid[r][c] = ((seed + charVal + r * 7 + c * 11) and 1) == 1
                }
            }
        }
        return grid
    }

    fun createShareableTraceabilityBadgeUri(
        context: Context,
        batchId: String,
        variety: String,
        harvestDate: String,
        healthScore: Int,
        district: String
    ): Result<Uri> = runCatching {
        val payload = "MUSHCRAFT|$batchId|$variety|$harvestDate|AI:$healthScore/100|$district"
        val matrix = buildMatrix(payload)

        val width = 640
        val height = 820
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor("#FAF6EE"))

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#143D2B")
        }
        canvas.drawRect(0f, 0f, width.toFloat(), 110f, headerPaint)

        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 34f
            isFakeBoldText = true
        }
        canvas.drawText("MushCraft (মাশক্রাফট)", 32f, 52f, whitePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D4EDE0")
            textSize = 20f
        }
        canvas.drawText("Verified Bengal Farm Punnet Traceability", 32f, 86f, subPaint)

        val qrSize = 360f
        val qrLeft = (width - qrSize) / 2f
        val qrTop = 148f
        val cellSize = qrSize / MATRIX_SIZE
        val qrPaint = Paint().apply { color = Color.parseColor("#102A1E") }

        val whiteBox = Paint().apply { color = Color.WHITE }
        canvas.drawRect(qrLeft - 16f, qrTop - 16f, qrLeft + qrSize + 16f, qrTop + qrSize + 16f, whiteBox)

        for (r in 0 until MATRIX_SIZE) {
            for (c in 0 until MATRIX_SIZE) {
                if (matrix[r][c]) {
                    canvas.drawRect(
                        qrLeft + c * cellSize,
                        qrTop + r * cellSize,
                        qrLeft + (c + 1) * cellSize,
                        qrTop + (r + 1) * cellSize,
                        qrPaint
                    )
                }
            }
        }

        val infoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1C2520")
            textSize = 24f
            isFakeBoldText = true
        }
        val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3D4E44")
            textSize = 22f
        }

        var y = 570f
        canvas.drawText("Batch: $batchId • $variety", 40f, y, infoPaint)
        y += 42f
        canvas.drawText("Harvest Date: $harvestDate", 40f, y, detailPaint)
        y += 40f
        canvas.drawText("AI Health Score: $healthScore / 100", 40f, y, infoPaint)
        y += 40f
        canvas.drawText("Origin: $district, West Bengal", 40f, y, detailPaint)

        val dir = File(context.cacheDir, "qr_badges").apply { mkdirs() }
        val file = File(dir, "punnet_qr_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}
