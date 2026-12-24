package com.fruitslash

import android.content.Context
import android.media.*
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*
import kotlin.random.Random

private const val RATE = 22050

/** All audio is synthesised on first launch, so there are no asset files. */
class Audio(context: Context, private val store: Store) {
    private val pool = SoundPool.Builder().setMaxStreams(6).build()
    private val ids: Map<Sfx, Int>
    private val music: MediaPlayer

    init {
        fun wav(name: String, secs: Float, f: (Float) -> Float): String {
            val n = (secs * RATE).toInt()
            val b = ByteBuffer.allocate(44 + n * 2).order(ByteOrder.LITTLE_ENDIAN)
            b.put("RIFF".toByteArray()).putInt(36 + n * 2).put("WAVEfmt ".toByteArray()).putInt(16)
            b.putShort(1).putShort(1).putInt(RATE).putInt(RATE * 2).putShort(2).putShort(16)
            b.put("data".toByteArray()).putInt(n * 2)
            for (i in 0 until n) b.putShort((f(i / RATE.toFloat()).coerceIn(-1f, 1f) * 30000).toInt().toShort())
            return File(context.cacheDir, "$name.wav").apply { writeBytes(b.array()) }.path
        }
        fun tone(hz: Float, t: Float) = sin(2 * PI.toFloat() * hz * t)
        fun noise() = Random.nextFloat() * 2 - 1
        var low = 0f
        ids = mapOf(
            Sfx.Launch to wav("launch", 0.25f) { tone(180 + 500 * it, it) * (0.25f - it) },
            Sfx.Slice to wav("slice", 0.18f) { noise() * exp(-it * 25) * 0.7f + tone(1400 - 4000 * it, it) * (0.18f - it) },
            Sfx.Bomb to wav("bomb", 0.9f) { low += (noise() - low) * 0.08f; (low * 3 + tone(55f, it)) * exp(-it * 4) },
            Sfx.Combo to wav("combo", 0.45f) { tone(floatArrayOf(523f, 659f, 784f)[(it / 0.15f).toInt().coerceAtMost(2)], it) * 0.5f }
        ).mapValues { pool.load(it.value, 1) }
        val notes = floatArrayOf(262f, 330f, 392f, 440f, 392f, 330f, 294f, 330f, 220f, 262f, 330f, 392f, 330f, 294f, 262f, 196f)
        music = MediaPlayer().apply {
            setDataSource(wav("music", notes.size * 0.25f) {
                val i = (it / 0.25f).toInt() % notes.size
                val local = it % 0.25f
                tone(notes[i], local) * exp(-local * 12) * 0.35f + tone(notes[i / 4 * 4] / 2, it) * 0.08f
            })
            isLooping = true
            prepare()
        }
    }

    private val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator

    @Suppress("DEPRECATION")
    private fun buzz() {
        val pattern = longArrayOf(0, 250, 80, 150)
        if (Build.VERSION.SDK_INT >= 26) vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
        else vibrator.vibrate(pattern, -1)
    }

    fun play(s: Sfx) { if (s == Sfx.Bomb) buzz(); if (store.sfx) pool.play(ids.getValue(s), 1f, 1f, 1, 0, 1f) }
    fun syncMusic() { if (store.music) music.start() else pauseMusic() }
    fun pauseMusic() { if (music.isPlaying) music.pause() }
    fun release() { pool.release(); music.release() }
}
