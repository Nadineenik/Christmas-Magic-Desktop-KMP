package com.nadinee.christmasmagic.desktop

import java.util.concurrent.Executors
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

object SoundEffects {
    @Volatile
    var enabled: Boolean = true

    private const val SAMPLE_RATE = 22050f
    private val format = AudioFormat(SAMPLE_RATE, 16, 1, true, false)
    private val executor = Executors.newCachedThreadPool { r ->
        Thread(r, "christmas-sfx").apply { isDaemon = true }
    }

    private fun playAsync(durationSec: Double, generator: (t: Double) -> Double) {
        if (!enabled) return
        executor.execute {
            runCatching {
                val totalSamples = (durationSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
                val bytes = ByteArray(totalSamples * 2)
                for (i in 0 until totalSamples) {
                    val t = i / SAMPLE_RATE.toDouble()
                    val s = generator(t).coerceIn(-0.95, 0.95)
                    val v = (s * 32767.0).toInt().toShort()
                    bytes[i * 2] = (v.toInt() and 0xFF).toByte()
                    bytes[i * 2 + 1] = ((v.toInt() shr 8) and 0xFF).toByte()
                }
                AudioSystem.getSourceDataLine(format).use { line ->
                    line.open(format)
                    line.start()
                    line.write(bytes, 0, bytes.size)
                    line.drain()
                }
            }
        }
    }

    fun playScoop() = playAsync(0.11) { t ->
        val env = sin((t / 0.11) * PI)
        (Random.nextDouble(-1.0, 1.0) * 0.18 + sin(2 * PI * 320 * t) * 0.05) * env
    }

    fun playSplat() = playAsync(0.16) { t ->
        val env = exp(-t * 22.0)
        val freq = 190.0 - 110.0 * (t / 0.16)
        (sin(2 * PI * freq * t) * 0.34 + Random.nextDouble(-1.0, 1.0) * 0.14) * env
    }

    fun playBell() = playAsync(0.42) { t ->
        val env = exp(-t * 7.5)
        (sin(2 * PI * 1568.0 * t) * 0.20 + sin(2 * PI * 2349.0 * t) * 0.12) * env
    }

    fun playHitCheer() = playAsync(0.45) { t ->
        val notes = listOf(523.25, 659.25, 783.99, 1046.5)
        val idx = (t / 0.09).toInt().coerceIn(0, notes.lastIndex)
        val localT = t - idx * 0.09
        val env = exp(-localT * 10.0) * (if (t > 0.38) (0.45 - t) / 0.07 else 1.0)
        sin(2 * PI * notes[idx] * t) * 0.22 * env.coerceIn(0.0, 1.0)
    }

    fun playGiftOpen() = playAsync(0.55) { t ->
        val notes = listOf(587.33, 783.99, 987.77, 1174.66, 1567.98)
        val idx = (t / 0.08).toInt().coerceIn(0, notes.lastIndex)
        val localT = t - idx * 0.08
        val env = exp(-localT * 6.5)
        (sin(2 * PI * notes[idx] * t) * 0.18 + sin(2 * PI * notes[idx] * 2.0 * t) * 0.06) * env
    }

    fun playPlowHorn() = playAsync(0.42) { t ->
        val on1 = t in 0.0..0.14
        val on2 = t in 0.20..0.38
        if (!on1 && !on2) 0.0
        else {
            val freq = if (on1) 349.23 else 440.0
            val localT = if (on1) t else (t - 0.20)
            val env = sin((localT / if (on1) 0.14 else 0.18) * PI)
            (sin(2 * PI * freq * t) * 0.18 + sin(2 * PI * freq * 1.5 * t) * 0.06) * env
        }
    }

    fun playFirework() = playAsync(0.48) { t ->
        val popEnv = exp(-t * 18.0)
        val crackleEnv = exp(-t * 6.5) * if (t > 0.05) 1.0 else 0.0
        val pop = sin(2 * PI * (120.0 - 70.0 * t) * t) * 0.26 * popEnv
        val crackle = Random.nextDouble(-1.0, 1.0) * 0.12 * crackleEnv
        pop + crackle
    }

    fun playPetHappy() = playAsync(0.28) { t ->
        val env = exp(-t * 9.0) * sin((t / 0.28) * PI)
        val freq = 660.0 + 380.0 * (t / 0.28)
        sin(2 * PI * freq * t) * 0.20 * env
    }
}
