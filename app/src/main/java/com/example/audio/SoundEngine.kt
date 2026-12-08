package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.data.WeaponType
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class SoundEngine(private val context: Context) {

    private val soundPool: SoundPool
    private var volume: Float = 0.85f
    private val loadedIds = HashMap<String, Int>()
    private var lastFootstepMs = 0L

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(12)
            .setAudioAttributes(attrs)
            .build()

        synthesizeAllSounds()
    }

    fun setVolume(vol: Float) {
        volume = vol.coerceIn(0f, 1f)
    }

    fun playWeaponShot(weapon: WeaponType) {
        play("shot_${weapon.id}", rate = 0.96f + Random.nextFloat() * 0.08f, gain = 1.0f)
    }

    fun playReload() = play("reload", gain = 0.85f)

    fun playHeadshot() = play("headshot", gain = 1.0f)

    fun playArmorPing() = play("armor_ping", rate = 0.95f + Random.nextFloat() * 0.1f, gain = 0.75f)

    fun playEnemyShot() = play("enemy_shot", rate = 0.9f + Random.nextFloat() * 0.15f, gain = 0.55f)

    fun playPlayerHit() = play("player_hit", gain = 0.9f)

    fun playVictory() = play("victory", gain = 0.9f)

    fun playFootstep() {
        val now = System.currentTimeMillis()
        if (now - lastFootstepMs > 340L) {
            lastFootstepMs = now
            play("footstep", rate = 0.9f + Random.nextFloat() * 0.2f, gain = 0.35f)
        }
    }

    private fun play(key: String, rate: Float = 1f, gain: Float = 1f) {
        if (volume <= 0.01f) return
        val id = loadedIds[key] ?: return
        val v = (volume * gain).coerceIn(0f, 1f)
        soundPool.play(id, v, v, 1, 0, rate)
    }

    private fun synthesizeAllSounds() {
        val sr = 22050
        val rng = Random(99)

        // Pistol: crisp snap
        loadBuffer("shot_${WeaponType.PISTOL.id}", sr, FloatArray((sr * 0.16f).toInt()) { i ->
            val t = i.toFloat() / sr
            val noise = (rng.nextFloat() * 2f - 1f) * exp(-t * 36f)
            val punch = sin(2f * PI.toFloat() * (180f * exp(-t * 18f) + 65f) * t) * exp(-t * 28f)
            (noise * 0.65f + punch * 0.65f).coerceIn(-1f, 1f)
        })

        // Assault Rifle: punchy mid-crack
        loadBuffer("shot_${WeaponType.ASSAULT_RIFLE.id}", sr, FloatArray((sr * 0.19f).toInt()) { i ->
            val t = i.toFloat() / sr
            val noise = (rng.nextFloat() * 2f - 1f) * exp(-t * 26f)
            val punch = sin(2f * PI.toFloat() * (145f * exp(-t * 14f) + 55f) * t) * exp(-t * 22f)
            (noise * 0.72f + punch * 0.7f).coerceIn(-1f, 1f)
        })

        // Shotgun: heavy boom
        loadBuffer("shot_${WeaponType.SHOTGUN.id}", sr, FloatArray((sr * 0.34f).toInt()) { i ->
            val t = i.toFloat() / sr
            val noise = (rng.nextFloat() * 2f - 1f) * exp(-t * 12f)
            val boom = sin(2f * PI.toFloat() * (110f * exp(-t * 10f) + 38f) * t) * exp(-t * 14f)
            (noise * 0.85f + boom * 0.85f).coerceIn(-1f, 1f)
        })

        // SMG: tight rapid pop
        loadBuffer("shot_${WeaponType.SMG.id}", sr, FloatArray((sr * 0.12f).toInt()) { i ->
            val t = i.toFloat() / sr
            val noise = (rng.nextFloat() * 2f - 1f) * exp(-t * 42f)
            val punch = sin(2f * PI.toFloat() * 210f * t) * exp(-t * 35f)
            (noise * 0.6f + punch * 0.55f).coerceIn(-1f, 1f)
        })

        // Sniper: thunderous crack + tail
        loadBuffer("shot_${WeaponType.SNIPER_RIFLE.id}", sr, FloatArray((sr * 0.45f).toInt()) { i ->
            val t = i.toFloat() / sr
            val noise = (rng.nextFloat() * 2f - 1f) * exp(-t * 9f)
            val boom = sin(2f * PI.toFloat() * (160f * exp(-t * 12f) + 42f) * t) * exp(-t * 10f)
            (noise * 0.9f + boom * 0.9f).coerceIn(-1f, 1f)
        })

        // Headshot: crisp dual-tone tactical confirm + crunch
        loadBuffer("headshot", sr, FloatArray((sr * 0.22f).toInt()) { i ->
            val t = i.toFloat() / sr
            val chime = sin(2f * PI.toFloat() * 1480f * t) * exp(-t * 18f) * 0.55f
            val chime2 = sin(2f * PI.toFloat() * 2220f * t) * exp(-t * 22f) * 0.45f
            val crunch = (rng.nextFloat() * 2f - 1f) * exp(-t * 45f) * 0.5f
            (chime + chime2 + crunch).coerceIn(-1f, 1f)
        })

        // Armor Ping: metallic ricochet
        loadBuffer("armor_ping", sr, FloatArray((sr * 0.16f).toInt()) { i ->
            val t = i.toFloat() / sr
            val ping = sin(2f * PI.toFloat() * (980f - t * 1400f) * t) * exp(-t * 24f)
            (ping * 0.7f).coerceIn(-1f, 1f)
        })

        // Reload: two-click mechanical slide
        loadBuffer("reload", sr, FloatArray((sr * 0.30f).toInt()) { i ->
            val t = i.toFloat() / sr
            val click1 = if (t < 0.05f) (rng.nextFloat() * 2f - 1f) * exp(-t * 80f) else 0f
            val click2 = if (t > 0.16f) (rng.nextFloat() * 2f - 1f) * exp(-(t - 0.16f) * 70f) else 0f
            ((click1 + click2) * 0.8f).coerceIn(-1f, 1f)
        })

        // Footstep
        loadBuffer("footstep", sr, FloatArray((sr * 0.08f).toInt()) { i ->
            val t = i.toFloat() / sr
            val thud = sin(2f * PI.toFloat() * 85f * t) * exp(-t * 45f)
            val grit = (rng.nextFloat() * 2f - 1f) * exp(-t * 60f) * 0.3f
            (thud * 0.6f + grit).coerceIn(-1f, 1f)
        })

        // Enemy shot
        loadBuffer("enemy_shot", sr, FloatArray((sr * 0.15f).toInt()) { i ->
            val t = i.toFloat() / sr
            ((rng.nextFloat() * 2f - 1f) * exp(-t * 28f) * 0.7f).coerceIn(-1f, 1f)
        })

        // Player hit
        loadBuffer("player_hit", sr, FloatArray((sr * 0.18f).toInt()) { i ->
            val t = i.toFloat() / sr
            (sin(2f * PI.toFloat() * 72f * t) * exp(-t * 18f) * 0.85f).coerceIn(-1f, 1f)
        })

        // Victory chord
        loadBuffer("victory", sr, FloatArray((sr * 0.55f).toInt()) { i ->
            val t = i.toFloat() / sr
            val c1 = sin(2f * PI.toFloat() * 523.25f * t)
            val c2 = sin(2f * PI.toFloat() * 659.25f * t)
            val c3 = sin(2f * PI.toFloat() * 783.99f * t)
            ((c1 + c2 + c3) * 0.25f * exp(-t * 4.5f)).coerceIn(-1f, 1f)
        })
    }

    private fun loadBuffer(name: String, sampleRate: Int, samples: FloatArray) {
        val file = File(context.cacheDir, "sfx_$name.wav")
        writeWav(file, sampleRate, samples)
        loadedIds[name] = soundPool.load(file.absolutePath, 1)
    }

    private fun writeWav(file: File, sampleRate: Int, samples: FloatArray) {
        val dataSize = samples.size * 2
        val totalSize = 36 + dataSize
        val bytes = ByteArray(44 + dataSize)

        fun putInt(offset: Int, v: Int) {
            bytes[offset] = (v and 0xFF).toByte()
            bytes[offset + 1] = ((v ushr 8) and 0xFF).toByte()
            bytes[offset + 2] = ((v ushr 16) and 0xFF).toByte()
            bytes[offset + 3] = ((v ushr 24) and 0xFF).toByte()
        }

        fun putShort(offset: Int, v: Int) {
            bytes[offset] = (v and 0xFF).toByte()
            bytes[offset + 1] = ((v ushr 8) and 0xFF).toByte()
        }

        "RIFF".toByteArray().copyInto(bytes, 0)
        putInt(4, totalSize)
        "WAVEfmt ".toByteArray().copyInto(bytes, 8)
        putInt(16, 16)
        putShort(20, 1)
        putShort(22, 1)
        putInt(24, sampleRate)
        putInt(28, sampleRate * 2)
        putShort(32, 2)
        putShort(34, 16)
        "data".toByteArray().copyInto(bytes, 36)
        putInt(40, dataSize)

        var idx = 44
        for (s in samples) {
            val pcm = (s.coerceIn(-1f, 1f) * 32767f).toInt()
            bytes[idx++] = (pcm and 0xFF).toByte()
            bytes[idx++] = ((pcm ushr 8) and 0xFF).toByte()
        }
        FileOutputStream(file).use { it.write(bytes) }
    }

    fun release() {
        soundPool.release()
    }
}
