package com.danimanx.replicant303.model

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh

data class WaveformInfo(
    val index: Int,
    val name: String,
    val family: String
)

/**
 * 60-shape VCO waveform catalog mirroring native `engine/waveform_bank.cpp`
 * and desktop Replicant303 v1.0.22. Indices 0 and 1 remain Sawtooth and Square
 * for full preset backwards-compatibility.
 */
object WaveformCatalog {
    const val COUNT = 60

    val families: List<String> = listOf(
        "ALL", "CLASSIC", "PULSE", "SYNC", "FOLD", "HARMONIC", "DIGITAL", "HYBRID"
    )

    val all: List<WaveformInfo> = listOf(
        // CLASSIC (0..5)
        WaveformInfo(0, "Sawtooth", "CLASSIC"),
        WaveformInfo(1, "Square", "CLASSIC"),
        WaveformInfo(2, "Triangle", "CLASSIC"),
        WaveformInfo(3, "Sine", "CLASSIC"),
        WaveformInfo(4, "Soft Saw", "CLASSIC"),
        WaveformInfo(5, "Skew Saw", "CLASSIC"),

        // PULSE (6..17)
        WaveformInfo(6, "Pulse 5%", "PULSE"),
        WaveformInfo(7, "Pulse 10%", "PULSE"),
        WaveformInfo(8, "Pulse 20%", "PULSE"),
        WaveformInfo(9, "Pulse 25%", "PULSE"),
        WaveformInfo(10, "Pulse 33%", "PULSE"),
        WaveformInfo(11, "Pulse 40%", "PULSE"),
        WaveformInfo(12, "Pulse 60%", "PULSE"),
        WaveformInfo(13, "Pulse 66%", "PULSE"),
        WaveformInfo(14, "Pulse 75%", "PULSE"),
        WaveformInfo(15, "Pulse 80%", "PULSE"),
        WaveformInfo(16, "Pulse 90%", "PULSE"),
        WaveformInfo(17, "Pulse 95%", "PULSE"),

        // SYNC (18..23)
        WaveformInfo(18, "Sync 2x", "SYNC"),
        WaveformInfo(19, "Sync 3x", "SYNC"),
        WaveformInfo(20, "Sync 4x", "SYNC"),
        WaveformInfo(21, "Sync 5x", "SYNC"),
        WaveformInfo(22, "Sync 7x", "SYNC"),
        WaveformInfo(23, "Sync 8x", "SYNC"),

        // FOLD (24..29)
        WaveformInfo(24, "Fold 2", "FOLD"),
        WaveformInfo(25, "Fold 3", "FOLD"),
        WaveformInfo(26, "Fold 4", "FOLD"),
        WaveformInfo(27, "Fold 5", "FOLD"),
        WaveformInfo(28, "Fold Sine", "FOLD"),
        WaveformInfo(29, "Rectified", "FOLD"),

        // HARMONIC (30..39)
        WaveformInfo(30, "Odd Stack", "HARMONIC"),
        WaveformInfo(31, "Even Stack", "HARMONIC"),
        WaveformInfo(32, "Organ", "HARMONIC"),
        WaveformInfo(33, "Octaves", "HARMONIC"),
        WaveformInfo(34, "Fifths", "HARMONIC"),
        WaveformInfo(35, "Bell", "HARMONIC"),
        WaveformInfo(36, "Formant A", "HARMONIC"),
        WaveformInfo(37, "Formant E", "HARMONIC"),
        WaveformInfo(38, "Formant O", "HARMONIC"),
        WaveformInfo(39, "Metallic", "HARMONIC"),

        // DIGITAL (40..49)
        WaveformInfo(40, "Bit 2", "DIGITAL"),
        WaveformInfo(41, "Bit 3", "DIGITAL"),
        WaveformInfo(42, "Bit 4", "DIGITAL"),
        WaveformInfo(43, "Bit 5", "DIGITAL"),
        WaveformInfo(44, "Steps 4", "DIGITAL"),
        WaveformInfo(45, "Steps 8", "DIGITAL"),
        WaveformInfo(46, "Steps 16", "DIGITAL"),
        WaveformInfo(47, "Chip Tri", "DIGITAL"),
        WaveformInfo(48, "Sample & Hold", "DIGITAL"),
        WaveformInfo(49, "Phase Dist", "DIGITAL"),

        // HYBRID (50..59)
        WaveformInfo(50, "Saw + Square", "HYBRID"),
        WaveformInfo(51, "Saw + Tri", "HYBRID"),
        WaveformInfo(52, "Sine + Saw", "HYBRID"),
        WaveformInfo(53, "Tri + Square", "HYBRID"),
        WaveformInfo(54, "Asym Tri", "HYBRID"),
        WaveformInfo(55, "Super Saw", "HYBRID"),
        WaveformInfo(56, "Ring Mod", "HYBRID"),
        WaveformInfo(57, "Exp Saw", "HYBRID"),
        WaveformInfo(58, "Reverse Saw", "HYBRID"),
        WaveformInfo(59, "Clipped Sine", "HYBRID")
    )

    fun info(index: Int): WaveformInfo = all[index.coerceIn(0, COUNT - 1)]

    fun name(index: Int): String = info(index).name

    fun family(index: Int): String = info(index).family

    private const val TWO_PI = 2.0 * PI

    private fun wrap(t: Double): Double = t - floor(t)
    private fun saw(t: Double): Double = 2.0 * wrap(t) - 1.0
    private fun tri(t: Double): Double = 1.0 - 4.0 * abs(wrap(t) - 0.5)
    private fun square303(t: Double): Double = (if (wrap(t) < 0.485) 1.0 else -1.0) - 0.10 * tri(t)
    private fun pulse(t: Double, w: Double): Double = if (wrap(t) < w) 1.0 else -1.0
    private fun fold(x: Double): Double = 4.0 * abs(0.25 * x - floor(0.25 * x + 0.75) + 0.25) - 1.0
    private fun quantise(x: Double, steps: Int): Double {
        val scaled = ((x + 1.0) * 0.5).coerceIn(0.0, 0.9999999)
        return floor(scaled * steps) / steps * 2.0 - 1.0
    }

    private fun hashToUnit(step: Int): Double {
        var h = step.toUInt() * 2654435761u + 0x9E3779B9u
        h = h xor (h shr 15)
        h *= 2246822519u
        h = h xor (h shr 13)
        h *= 3266489917u
        h = h xor (h shr 16)
        return (h and 0xFFFFFFu).toDouble() / 8388607.5 - 1.0
    }

    /** Generates a normalized single-cycle preview curve for UI rendering. */
    fun previewSamples(index: Int, points: Int = 48): FloatArray {
        val raw = DoubleArray(points) { i ->
            evaluateShape(index.coerceIn(0, COUNT - 1), i.toDouble() / points.toDouble())
        }
        val mean = raw.average()
        var peak = 1e-6
        for (i in raw.indices) {
            raw[i] -= mean
            val a = abs(raw[i])
            if (a > peak) peak = a
        }
        return FloatArray(points) { i -> (raw[i] / peak).toFloat().coerceIn(-1f, 1f) }
    }

    private fun evaluateShape(index: Int, phase: Double): Double {
        val t = wrap(phase)
        return when (index) {
            0 -> {
                val y = 2.0 * t - 1.0
                y - 0.15 * (y * y - 1.0)
            }
            1 -> square303(t)
            2 -> tri(t)
            3 -> sin(TWO_PI * t)
            4 -> tanh(1.7 * (2.0 * t - 1.0)) / tanh(1.7)
            5 -> if (t < 0.72) (-1.0 + 2.0 * t / 0.72) else (1.0 - 2.0 * (t - 0.72) / 0.28)

            6 -> pulse(t, 0.05)
            7 -> pulse(t, 0.10)
            8 -> pulse(t, 0.20)
            9 -> pulse(t, 0.25)
            10 -> pulse(t, 0.33)
            11 -> pulse(t, 0.40)
            12 -> pulse(t, 0.60)
            13 -> pulse(t, 0.66)
            14 -> pulse(t, 0.75)
            15 -> pulse(t, 0.80)
            16 -> pulse(t, 0.90)
            17 -> pulse(t, 0.95)

            18 -> saw(2.0 * t)
            19 -> saw(3.0 * t)
            20 -> saw(4.0 * t)
            21 -> saw(5.0 * t)
            22 -> saw(7.0 * t)
            23 -> saw(8.0 * t)

            24 -> fold(2.0 * tri(t))
            25 -> fold(3.0 * tri(t))
            26 -> fold(4.0 * tri(t))
            27 -> fold(5.0 * tri(t))
            28 -> fold(3.0 * sin(TWO_PI * t))
            29 -> 2.0 * abs(sin(TWO_PI * t)) - 1.0

            30 -> (0 until 8).sumOf { i -> val n = 1 + i * 2; sin(TWO_PI * n * t) / n }
            31 -> (0 until 8).sumOf { i -> val n = 2 + i * 2; sin(TWO_PI * n * t) / n }
            32 -> listOf(1.0, 0.55, 0.35, 0.22, 0.12, 0.08).mapIndexed { i, a -> a * sin(TWO_PI * (i + 1) * t) }.sum()
            33 -> listOf(1 to 1.0, 2 to 0.50, 4 to 0.28, 8 to 0.15).sumOf { (p, a) -> a * sin(TWO_PI * p * t) }
            34 -> listOf(1 to 1.0, 3 to 0.50, 9 to 0.30).sumOf { (p, a) -> a * sin(TWO_PI * p * t) }
            35 -> listOf(1 to 1.0, 2 to -0.65, 3 to 0.45, 5 to -0.28, 7 to 0.18, 11 to -0.10).sumOf { (p, a) -> a * sin(TWO_PI * p * t) }
            36 -> formantPreview(t, 0)
            37 -> formantPreview(t, 1)
            38 -> formantPreview(t, 2)
            39 -> (1..10).sumOf { n -> (1.0 / n.toDouble().pow(0.65)) * sin(TWO_PI * n * t + 0.6 * n * n) }

            40 -> quantise(2.0 * t - 1.0, 4)
            41 -> quantise(2.0 * t - 1.0, 8)
            42 -> quantise(2.0 * t - 1.0, 16)
            43 -> quantise(2.0 * t - 1.0, 32)
            44 -> 2.0 * (floor(t * 4.0) + 0.5) / 4.0 - 1.0
            45 -> 2.0 * (floor(t * 8.0) + 0.5) / 8.0 - 1.0
            46 -> 2.0 * (floor(t * 16.0) + 0.5) / 16.0 - 1.0
            47 -> quantise(tri(t), 8)
            48 -> hashToUnit(floor(t * 16.0).toInt())
            49 -> sin(TWO_PI * (t - 0.16 * sin(TWO_PI * t)))

            50 -> 0.60 * saw(t) + 0.40 * square303(t)
            51 -> 0.60 * saw(t) + 0.40 * tri(t)
            52 -> 0.60 * sin(TWO_PI * t) + 0.40 * saw(t)
            53 -> 0.60 * tri(t) + 0.40 * square303(t)
            54 -> if (t < 0.30) (-1.0 + 2.0 * t / 0.30) else (1.0 - 2.0 * (t - 0.30) / 0.70)
            55 -> 0.25 * (saw(t) + saw(t + 0.011) + saw(t + 0.019) + saw(t + 0.027))
            56 -> sin(TWO_PI * t) * sin(TWO_PI * 3.0 * t)
            57 -> (exp(4.0 * t) - 1.0) / (exp(4.0) - 1.0) * 2.0 - 1.0
            58 -> 1.0 - 2.0 * t
            59 -> (2.2 * sin(TWO_PI * t)).coerceIn(-0.9, 0.9)
            else -> 0.0
        }
    }

    private fun formantPreview(t: Double, vowel: Int): Double {
        val bands = when (vowel) {
            0 -> arrayOf(Triple(730.0, 90.0, 1.00), Triple(1090.0, 110.0, 0.75), Triple(2440.0, 160.0, 0.50))
            1 -> arrayOf(Triple(530.0, 70.0, 1.00), Triple(1840.0, 100.0, 0.60), Triple(2480.0, 130.0, 0.45))
            else -> arrayOf(Triple(570.0, 80.0, 1.00), Triple(840.0, 90.0, 0.55), Triple(2410.0, 150.0, 0.35))
        }
        var y = 0.0
        for (n in 1..28) {
            val f = 110.0 * n
            var env = 0.0
            for ((centre, bw, gain) in bands) {
                val d = (f - centre) / bw
                env += gain * exp(-0.5 * d * d)
            }
            y += (env / n) * sin(TWO_PI * n * t)
        }
        return y
    }
}
