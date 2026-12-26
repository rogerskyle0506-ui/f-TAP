package com.theftap.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.net.Uri
import androidx.core.content.FileProvider
import com.theftap.model.BartenderCharacter
import com.theftap.ui.components.stagePoseResFor
import java.io.File
import java.io.FileOutputStream

/**
 * Exports a compact, message-sized (240x300) transparent PNG of the active bartender cutout
 * into app cacheDir and returns a secure FileProvider content:// URI for messaging/sharing.
 */
object BartenderShareMedia {

    private const val SHARE_WIDTH_PX = 240
    private const val SHARE_HEIGHT_PX = 300
    private const val CACHE_SUBDIR = "shared_bartenders"

    fun getCompactBartenderPngUri(context: Context, character: BartenderCharacter): Uri? = runCatching {
        val appCtx = context.applicationContext
        val dir = File(appCtx.cacheDir, CACHE_SUBDIR).apply { if (!exists()) mkdirs() }
        val outFile = File(dir, "bartender_${character.id}_v1.png")

        if (!outFile.exists() || outFile.length() < 512L) {
            val resId = stagePoseResFor(character, BartenderPose.IDLE)
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val src = BitmapFactory.decodeResource(appCtx.resources, resId, opts)
                ?: return@runCatching null
            try {
                val scale = minOf(
                    SHARE_WIDTH_PX.toFloat() / src.width.coerceAtLeast(1),
                    SHARE_HEIGHT_PX.toFloat() / src.height.coerceAtLeast(1)
                )
                val dstW = (src.width * scale).toInt().coerceAtLeast(1)
                val dstH = (src.height * scale).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(src, dstW, dstH, true)
                val canvasBmp = Bitmap.createBitmap(SHARE_WIDTH_PX, SHARE_HEIGHT_PX, Bitmap.Config.ARGB_8888)
                try {
                    val canvas = Canvas(canvasBmp)
                    val left = (SHARE_WIDTH_PX - dstW) / 2f
                    val top = (SHARE_HEIGHT_PX - dstH).toFloat()
                    canvas.drawBitmap(scaled, left, top, null)
                    FileOutputStream(outFile).use { fos ->
                        canvasBmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
                        fos.flush()
                    }
                } finally {
                    if (scaled !== src) scaled.recycle()
                    canvasBmp.recycle()
                }
            } finally {
                src.recycle()
            }
        }

        FileProvider.getUriForFile(appCtx, "${appCtx.packageName}.fileprovider", outFile)
    }.getOrNull()
}
