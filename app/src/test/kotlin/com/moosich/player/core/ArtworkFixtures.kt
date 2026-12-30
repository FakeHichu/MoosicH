package com.moosich.player.core

/** Straight ARGB samples shared by JVM assertions and the native gallery. */
internal class ArtworkFixture(
    val name: String,
    val size: Int = 64,
    val pixel: (Int, Int) -> Int
) {
    fun analyze() = analyzeArtwork(size, size, pixel)
    fun pixels() = IntArray(size * size) { pixel(it % size, it / size) }
}

internal object ArtworkFixtures {
    private fun rgb(value: Int) = value or 0xff000000.toInt()
    private fun disk(x: Int, y: Int, r: Int) = x * x + y * y <= r * r

    val sunset = ArtworkFixture("Sunset") { x, y ->
        rgb(when {
            y > 54 - x / 4 -> 0x321845
            y > 33 + x / 4 -> 0xAB548C
            disk(x - 38, y - 28, 14) -> 0xFFB38C
            else -> 0x7242AB
        })
    }
    val amber = ArtworkFixture("Amber") { x, y ->
        rgb(when {
            disk(x - 24, y - 48, 16) -> 0xFFDF81
            disk(x - 24, y - 48, 32) -> 0xFF9B22
            else -> 0xCF4315
        })
    }
    val ocean = ArtworkFixture("Ocean") { x, y ->
        rgb(when {
            y < 18 -> 0x82DDE7
            y < 42 + x / 6 -> 0x126BC7
            else -> 0x102D65
        })
    }
    val botanical = ArtworkFixture("Botanical") { x, y ->
        val leaf = disk(x - 18, y - 21, 18) || disk(x - 45, y - 42, 18)
        rgb(if (!leaf) 0x10452F else if (x + y < 64) 0x85C65D else 0x2D9962)
    }
    val mono = ArtworkFixture("Monochrome") { x, y ->
        rgb(if (disk(x - 20, y - 32, 25)) 0xFFFFFF else 0)
    }
    val black = ArtworkFixture("Near black") { _, _ -> rgb(0x020202) }
    val white = ArtworkFixture("Near white") { _, _ -> rgb(0xFEFEFE) }
    val pastel = ArtworkFixture("Pastel") { x, y ->
        rgb(if (x + y < 55) 0xB6D7DA else 0xF3C5CA)
    }
    val neon = ArtworkFixture("Neon") { x, y ->
        rgb(when ((x + y) % 28) {
            in 0..7 -> 0x00FF92
            in 8..12 -> 0x35135D
            else -> 0xFF00BD
        })
    }
    val complementary = ArtworkFixture("Opposites") { x, _ ->
        rgb(if (x < 40) 0x005DFF else 0xFFA200)
    }
    val logo = ArtworkFixture("Small logo") { x, y ->
        rgb(if (x in 30..33 && y in 28..31) 0xFF0000 else 0x78818A)
    }
    val transparent = ArtworkFixture("Transparent") { _, _ -> 0x00FF00FF }
    val partial = ArtworkFixture("Partial") { x, _ -> if (x < 40) 0x30FF0000 else rgb(0x004DEA) }
    val tiny = ArtworkFixture("Tiny", 1) { _, _ -> rgb(0x478BC7) }
    val missing: ArtworkFixture? = null
    val invalid = ArtworkFixture("Invalid", 0) { _, _ -> error("No readable pixels") }
    val gallery = listOf(sunset, amber, ocean, botanical, mono, pastel, neon, complementary)
}
