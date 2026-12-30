package com.dientuki.blaster

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.BatteryManager
import android.os.ParcelFileDescriptor
import android.os.Process
import android.os.SystemClock
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.dientuki.blaster.tags.formatOfPath
import java.io.IOException
import java.nio.ByteOrder
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext

private const val WORK_NAME = "loudness"
private const val PERIOD_MINUTES = 15L
private const val RETRY_SECONDS = 10L
private const val TURN_MS = 9 * 60_000L
private const val CHECK_MS = 1_000L
private const val WAIT_US = 10_000L
private const val SILENT_WAITS = 500

private val background = Executors.newSingleThreadExecutor { task ->
    Thread {
        Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
        task.run()
    }
}.asCoroutineDispatcher()

private class Interrupted(val reason: String) : Exception()

// Spec 004, REQ-2 NFR-1
fun scheduleLoudnessWork(context: Context) {
    val work = PeriodicWorkRequestBuilder<LoudnessWorker>(PERIOD_MINUTES, TimeUnit.MINUTES)
        .setConstraints(Constraints.Builder().setRequiresCharging(true).build())
        .setBackoffCriteria(BackoffPolicy.LINEAR, RETRY_SECONDS, TimeUnit.SECONDS)
        .build()
    WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, work)
}

// Spec 004, NFR-5
fun isCut(files: FolderFiles, file: ScanFile, heardMs: Long): Boolean =
    ParcelFileDescriptor.AutoCloseInputStream(files.open(file) ?: throw IOException("Cannot open ${file.path}")).use {
        formatOfPath(file.path).isCut(it.channel, heardMs)
    }

// Spec 004, REQ-1 REQ-2 REQ-3 REQ-4 REQ-7 NFR-2 NFR-3 NFR-5 NFR-6 NFR-8
class LoudnessWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    private val app get() = applicationContext as BlasterApplication

    override suspend fun doWork(): Result {
        obstacle()?.let {
            Log.i(PLAYBACK_LOG, "Loudness: not measuring, $it")
            return Result.success()
        }
        val started = SystemClock.elapsedRealtime()
        app.loudness.measureAlbums()
        val connected = app.libraryFolders.connected().map { it.uri.toString() }
        val pending = app.loudness.pending(connected)
        if (pending.isEmpty()) return Result.success()
        Log.i(PLAYBACK_LOG, "Loudness: start, ${pending.size} songs pending")
        return try {
            pending.forEach { measure(it, started) }
            Log.i(PLAYBACK_LOG, "Loudness: stop, no song left")
            Result.success()
        } catch (stop: Interrupted) {
            Log.i(PLAYBACK_LOG, "Loudness: stop, ${stop.reason}")
            if (SystemClock.elapsedRealtime() - started >= TURN_MS) Result.retry() else Result.success()
        } catch (stop: CancellationException) {
            Log.i(PLAYBACK_LOG, "Loudness: stop, ended by Android")
            throw stop
        }
    }

    private suspend fun measure(song: PendingSong, started: Long) {
        val began = SystemClock.elapsedRealtime()
        val meter = try {
            withContext(background) {
                var checked = began
                decode(song.file) {
                    val now = SystemClock.elapsedRealtime()
                    if (isStopped) throw Interrupted("ended by Android")
                    if (now - checked < CHECK_MS) return@decode
                    checked = now
                    if (now - started >= TURN_MS) throw Interrupted("the turn is over")
                    obstacle()?.let { throw Interrupted(it) }
                }
            }
        } catch (stop: Interrupted) {
            throw stop
        } catch (stop: CancellationException) {
            throw stop
        } catch (failure: Exception) {
            Log.i(PLAYBACK_LOG, "Loudness: ${song.file.path}: $failure")
            null
        }
        // Spec 004, NFR-6
        try {
            if (meter == null && !reachable(song.file)) return leftPending(song)
            app.loudness.measured(song, meter)
        } catch (failure: IOException) {
            return leftPending(song)
        } catch (failure: SecurityException) {
            return leftPending(song)
        }
        Log.i(PLAYBACK_LOG, "Loudness: ${song.file.path}: ${SystemClock.elapsedRealtime() - began} ms")
    }

    private fun leftPending(song: PendingSong) {
        Log.i(PLAYBACK_LOG, "Loudness: ${song.file.path}: out of reach, left pending")
    }

    private suspend fun reachable(file: ScanFile): Boolean =
        app.libraryFolders.isConnected(file.folder) &&
            runCatching { app.folderFiles.open(file)?.use { true } == true }.getOrDefault(false)

    // Spec 004, REQ-2 REQ-3
    private fun obstacle(): String? {
        val locked = applicationContext.getSystemService(KeyguardManager::class.java).isKeyguardLocked
        val battery = applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val plugged = (battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
        return when {
            !locked -> "unlocked"
            !plugged -> "unplugged"
            else -> null
        }
    }

    private fun decode(file: ScanFile, check: () -> Unit): LoudnessMeter {
        val source = app.folderFiles.open(file) ?: throw IOException("Cannot open ${file.path}")
        source.use {
            val extractor = MediaExtractor()
            var codec: MediaCodec? = null
            try {
                extractor.setDataSource(it.fileDescriptor)
                val index = (0 until extractor.trackCount).first { track ->
                    extractor.getTrackFormat(track).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
                }
                val input = extractor.getTrackFormat(index)
                extractor.selectTrack(index)
                codec = MediaCodec.createDecoderByType(input.getString(MediaFormat.KEY_MIME)!!)
                codec.configure(input, null, null, 0)
                codec.start()
                return drain(extractor, codec, check)
            } finally {
                codec?.release()
                extractor.release()
            }
        }
    }

    private fun drain(extractor: MediaExtractor, codec: MediaCodec, check: () -> Unit): LoudnessMeter {
        val info = MediaCodec.BufferInfo()
        var meter: LoudnessMeter? = null
        var float = false
        var fed = false
        var silent = 0
        while (true) {
            check()
            while (!fed) {
                val slot = codec.dequeueInputBuffer(0)
                if (slot < 0) break
                val size = extractor.readSampleData(codec.getInputBuffer(slot)!!, 0)
                if (size < 0) {
                    codec.queueInputBuffer(slot, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    fed = true
                } else {
                    codec.queueInputBuffer(slot, 0, size, extractor.sampleTime, 0)
                    extractor.advance()
                }
            }
            val slot = codec.dequeueOutputBuffer(info, WAIT_US)
            if (slot < 0) {
                if (++silent > SILENT_WAITS) throw IOException("The decoder stopped answering")
                continue
            }
            silent = 0
            if (info.size > 0) {
                if (meter == null) {
                    val format = codec.getOutputFormat(slot)
                    val encoding = if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                        format.getInteger(MediaFormat.KEY_PCM_ENCODING)
                    } else {
                        AudioFormat.ENCODING_PCM_16BIT
                    }
                    float = encoding == AudioFormat.ENCODING_PCM_FLOAT
                    if (!float && encoding != AudioFormat.ENCODING_PCM_16BIT) throw IOException("Sound of kind $encoding")
                    meter = LoudnessMeter(
                        format.getInteger(MediaFormat.KEY_SAMPLE_RATE),
                        format.getInteger(MediaFormat.KEY_CHANNEL_COUNT),
                    )
                }
                val sound = codec.getOutputBuffer(slot)!!.order(ByteOrder.nativeOrder())
                sound.position(info.offset).limit(info.offset + info.size)
                meter.add(sound, float)
            }
            codec.releaseOutputBuffer(slot, false)
            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                return meter ?: throw IOException("No sound")
            }
        }
    }
}
