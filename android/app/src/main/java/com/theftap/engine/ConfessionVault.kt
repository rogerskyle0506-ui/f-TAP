package com.theftap.engine

import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import com.theftap.model.ConfessionClip
import java.io.File

/**
 * PHASE 3 & 8 (HARDENED): BARSTOOL CONFESSIONS
 * 100% local private voice memos stored strictly inside app cacheDir/barstool_confessions/.
 * - Strict alphanumeric ID validation prevents path traversal
 * - Guaranteed try/finally MediaMetadataRetriever & codec release prevents native memory leaks
 */
class ConfessionVault(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var activeFile: File? = null
    private var recordingStartMs: Long = 0L

    private var player: MediaPlayer? = null
    private var playingId: String? = null

    private val safeIdRegex = Regex("^[a-zA-Z0-9_-]{1,64}$")

    private fun vaultDir(): File {
        val dir = File(context.cacheDir, "barstool_confessions")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun safeConfessionFile(id: String): File? {
        if (!safeIdRegex.matches(id)) return null
        val dir = vaultDir()
        val candidate = File(dir, "$id.m4a")
        val canonicalDir = runCatching { dir.canonicalPath }.getOrNull() ?: return null
        val canonicalFile = runCatching { candidate.canonicalPath }.getOrNull() ?: return null
        return if (canonicalFile.startsWith(canonicalDir + File.separator)) candidate else null
    }

    fun listConfessions(): List<ConfessionClip> {
        val files = vaultDir().listFiles { f -> f.isFile && f.name.endsWith(".m4a") }
            ?: return emptyList()

        return files
            .sortedByDescending { it.lastModified() }
            .map { file ->
                ConfessionClip(
                    id = file.nameWithoutExtension,
                    fileName = file.name,
                    createdAtMs = file.lastModified(),
                    durationSec = readDurationSec(file),
                    sizeBytes = file.length()
                )
            }
    }

    fun startRecording(): Result<Unit> = runCatching {
        stopPlayback()
        stopRecordingInternal(deleteFile = true)

        val id = "confession_${System.currentTimeMillis()}"
        val outFile = safeConfessionFile(id) ?: throw IllegalStateException("Invalid confession path")

        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        try {
            mr.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(96000)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            recorder = mr
            activeFile = outFile
            recordingStartMs = System.currentTimeMillis()
        } catch (t: Throwable) {
            runCatching { mr.reset() }
            runCatching { mr.release() }
            runCatching { outFile.delete() }
            throw t
        }
    }

    fun stopRecording(): ConfessionClip? {
        val file = activeFile
        val elapsedSec = (((System.currentTimeMillis() - recordingStartMs) / 1000L).toInt()).coerceAtLeast(1)
        val stoppedCleanly = stopRecordingInternal(deleteFile = false)

        if (!stoppedCleanly || file == null || !file.exists() || file.length() <= 0L) {
            file?.delete()
            return null
        }

        return ConfessionClip(
            id = file.nameWithoutExtension,
            fileName = file.name,
            createdAtMs = file.lastModified(),
            durationSec = readDurationSec(file).coerceAtLeast(elapsedSec),
            sizeBytes = file.length()
        )
    }

    private fun stopRecordingInternal(deleteFile: Boolean): Boolean {
        val mr = recorder ?: return false
        var ok = true
        try {
            mr.stop()
        } catch (_: Throwable) {
            ok = false
        } finally {
            runCatching { mr.reset() }
            runCatching { mr.release() }
            recorder = null
            if (deleteFile) {
                activeFile?.delete()
            }
            activeFile = null
        }
        return ok
    }

    fun playConfession(id: String, onFinished: () -> Unit): Boolean {
        stopPlayback()
        val file = safeConfessionFile(id) ?: return false
        if (!file.exists()) return false

        val mp = MediaPlayer()
        return try {
            mp.apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    stopPlayback()
                    onFinished()
                }
                setOnErrorListener { _, _, _ ->
                    stopPlayback()
                    onFinished()
                    true
                }
                prepare()
                start()
            }
            player = mp
            playingId = id
            true
        } catch (_: Throwable) {
            runCatching { mp.release() }
            stopPlayback()
            false
        }
    }

    fun stopPlayback() {
        player?.let { mp ->
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
        player = null
        playingId = null
    }

    fun currentPlayingId(): String? = playingId

    fun deleteConfession(id: String) {
        if (playingId == id) stopPlayback()
        safeConfessionFile(id)?.delete()
    }

    fun burnAllConfessions() {
        stopPlayback()
        stopRecordingInternal(deleteFile = true)
        vaultDir().listFiles()?.forEach { it.delete() }
    }

    fun release() {
        stopPlayback()
        stopRecordingInternal(deleteFile = true)
    }

    private fun readDurationSec(file: File): Int {
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(file.absolutePath)
            val ms = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            ((ms + 500L) / 1000L).toInt().coerceAtLeast(1)
        } catch (_: Throwable) {
            1
        } finally {
            runCatching { mmr.release() }
        }
    }
}
