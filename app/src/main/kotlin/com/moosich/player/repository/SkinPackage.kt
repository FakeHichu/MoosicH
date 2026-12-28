package com.moosich.player.repository

import com.moosich.player.model.*
import kotlinx.serialization.json.*
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.pow

/**
 * Each version is a data-only ZIP. Both compressed input and inflated entries are bounded.
 * No paths are resolved on disk, and file grants never cross the package boundary.
 */
object SkinPackage {
    private const val MAX_ARCHIVE = 65536
    private const val MAX_JSON = 8192
    private val names = setOf("manifest.json", "skin.json")
    private val identifier = Regex("[a-zA-Z0-9_-]{1,64}")
    private val rgb = Regex("#[0-9a-fA-F]{6}")

    fun encode(s: SkinConfig): String = encodeVersion(s, 2)

    private fun classic(layout: PlayerLayout) = when (layout) {
        PlayerLayout.SPINDLE -> PlayerLayout.HARDWARE
        PlayerLayout.VERSE -> PlayerLayout.IMMERSIVE
        PlayerLayout.SETLIST -> PlayerLayout.COMPACT
        else -> layout
    }

    private fun encodeVersion(s: SkinConfig, version: Int) = buildJsonObject {
        put("version", version)
        put("id", s.id)
        put("name", s.name)
        fun color(key: String, argb: Long) {
            require(argb in 0xFF000000L..0xFFFFFFFFL)
            put(key, "#" + argb.toString(16).takeLast(6))
        }
        color("background", s.backgroundColor)
        color("surface", s.surfaceColor)
        color("accent", s.accentColor)
        color("text", s.primaryTextColor)
        color("muted", s.secondaryTextColor)
        color("primary", s.primaryColor)
        color("secondary", s.secondaryColor)
        put("radius", s.cornerRadiusDp)
        put("art", s.artworkShape.name)
        put("visualizer", s.visualizerStyle.name)
        put("layout", if (version == 1) classic(s.layout).name else s.layout.name)
        put("type", s.type.name)
        put("buttons", s.buttons.name)
        put("progress", s.progress.name)
        put("motion", s.motion)
        put("gradient", s.gradient)
        put("spacing", s.spacingDp)
        put("border", s.border)
        put("shadow", s.shadow)
        if (version == 2) {
            put("colorMode", s.colorMode.name)
            put("blendPercent", s.blendPercent)
            put("lockedColors", s.lockedColors.joinToString(",") { it.name })
            put("titleType", s.titleType?.name.orEmpty())
            put("artistType", s.artistType?.name.orEmpty())
            put("timeType", s.timeType?.name.orEmpty())
            put("lyricType", s.lyricType?.name.orEmpty())
            put("arrangement", s.arrangement.name)
            put("largeControls", s.largeControls)
            put("shortcuts", s.shortcuts.joinToString(",") { it.name })
            put("miniStyle", s.miniStyle.name)
            put("density", s.density)
            put("sensitivity", s.sensitivity)
            put("stroke", s.stroke)
            put("artScale", s.artScale)
            put("backdrop", s.backdrop.name)
        }
    }.toString()

    private val legacy by lazy { flat(encodeVersion(SkinPresets.obsidian, 1)).keys }
    private val allowed by lazy { flat(encode(SkinPresets.obsidian)).keys }

    // Reject duplicate fields and nesting before handing data to the general JSON parser.
    private fun flat(input: String): JsonObject {
        require(input.length <= MAX_JSON)
        var quoted = false
        var escape = false
        var fields = 0
        var objects = 0
        for (c in input) {
            when {
                escape -> escape = false
                quoted && c == '\\' -> escape = true
                c == '"' -> quoted = !quoted
                !quoted && c == '{' -> require(++objects == 1)
                !quoted && c in "[]" -> error("Unexpected array")
                !quoted && c == ':' -> fields++
            }
        }
        return Json.parseToJsonElement(input).jsonObject.also { obj ->
            require(fields == obj.size && obj.values.all { it is JsonPrimitive && it != JsonNull })
        }
    }

    fun decode(input: String): SkinConfig {
        val obj = flat(input)
        fun string(key: String): String? = obj[key]?.jsonPrimitive?.also { require(it.isString) }?.content
        fun number(key: String) = obj[key]?.jsonPrimitive?.also { require(!it.isString) }
        fun color(key: String, default: Long) = string(key)?.let {
            require(rgb.matches(it))
            it.drop(1).toLong(16) or 0xFF000000L
        } ?: default
        val version = requireNotNull(number("version")).int
        require(version == 1 || version == 2)
        require((if (version == 1) legacy else allowed).containsAll(obj.keys))
        val base = SkinPresets.obsidian
        val skin = base.copy(
            id = requireNotNull(string("id")),
            name = requireNotNull(string("name")),
            isBuiltIn = false,
            backgroundColor = color("background", base.backgroundColor),
            surfaceColor = color("surface", base.surfaceColor),
            accentColor = color("accent", base.accentColor),
            primaryTextColor = color("text", base.primaryTextColor),
            secondaryTextColor = color("muted", base.secondaryTextColor),
            primaryColor = color("primary", base.primaryColor),
            secondaryColor = color("secondary", base.secondaryColor),
            cornerRadiusDp = number("radius")?.float ?: base.cornerRadiusDp,
            artworkShape = string("art")?.let(ArtworkShape::valueOf) ?: base.artworkShape,
            visualizerStyle = string("visualizer")?.let(VisualizerStyle::valueOf) ?: base.visualizerStyle,
            layout = string("layout")?.let(PlayerLayout::valueOf) ?: base.layout,
            type = string("type")?.let(SkinType::valueOf) ?: base.type,
            buttons = string("buttons")?.let(ButtonStyle::valueOf) ?: base.buttons,
            progress = string("progress")?.let(ProgressStyle::valueOf) ?: base.progress,
            motion = number("motion")?.boolean ?: base.motion,
            gradient = number("gradient")?.boolean ?: base.gradient,
            spacingDp = number("spacing")?.int ?: base.spacingDp,
            border = number("border")?.boolean ?: base.border,
            shadow = number("shadow")?.boolean ?: base.shadow,
            colorMode = string("colorMode")?.let(ColorMode::valueOf) ?: base.colorMode,
            blendPercent = number("blendPercent")?.int ?: base.blendPercent,
            lockedColors = string("lockedColors")?.takeIf { it.isNotEmpty() }?.split(",")?.map(PaletteRole::valueOf)?.also { require(it.distinct().size == it.size) }.orEmpty().toSet(),
            titleType = string("titleType")?.takeIf { it.isNotEmpty() }?.let(SkinType::valueOf),
            artistType = string("artistType")?.takeIf { it.isNotEmpty() }?.let(SkinType::valueOf),
            timeType = string("timeType")?.takeIf { it.isNotEmpty() }?.let(SkinType::valueOf),
            lyricType = string("lyricType")?.takeIf { it.isNotEmpty() }?.let(SkinType::valueOf),
            arrangement = string("arrangement")?.let(ArrangementStyle::valueOf) ?: base.arrangement,
            largeControls = number("largeControls")?.boolean ?: base.largeControls,
            shortcuts = string("shortcuts")?.takeIf { it.isNotEmpty() }?.split(",")?.map(Shortcut::valueOf)?.also { require(it.distinct().size == it.size) }.orEmpty(),
            miniStyle = string("miniStyle")?.let(MiniStyle::valueOf) ?: base.miniStyle,
            density = number("density")?.int ?: base.density,
            sensitivity = number("sensitivity")?.int ?: base.sensitivity,
            stroke = number("stroke")?.int ?: base.stroke,
            artScale = number("artScale")?.int ?: base.artScale,
            backdrop = string("backdrop")?.let(Backdrop::valueOf) ?: base.backdrop
        )
        require(version == 2 || classic(skin.layout) == skin.layout)
        require(skin.blendPercent in 0..100 && skin.shortcuts.size <= 3)
        require(skin.density in 8..24 && skin.sensitivity in 25..200)
        require(skin.stroke in 50..200 && skin.artScale in 65..100)
        require(identifier.matches(skin.id))
        require(skin.name.isNotBlank() && skin.name.length <= 48 && skin.name.none {
            it.isISOControl() || it.category == CharCategory.FORMAT || it == '\uFFFD'
        })
        require(skin.spacingDp in 8..32 && skin.cornerRadiusDp in 0f..32f)
        require(legible(skin))
        return skin
    }

    /** Ensure both primary and supporting labels stay readable on both main surfaces. */
    fun legible(s: SkinConfig) = listOf(s.backgroundColor, s.surfaceColor).all { bg ->
        val l = luminance(bg) + 0.05
        listOf(s.primaryTextColor, s.secondaryTextColor, s.primaryColor, s.secondaryColor, s.accentColor).all {
            val ratio = (luminance(it) + 0.05) / l
            maxOf(ratio, 1 / ratio) >= 4.5
        }
    }

    private fun luminance(color: Long): Double {
        fun channel(shift: Int): Double {
            val x = ((color shr shift) and 255) / 255.0
            return if (x <= 0.04045) x / 12.92 else ((x + 0.055) / 1.055).pow(2.4)
        }
        return channel(16) * .2126 + channel(8) * .7152 + channel(0) * .0722
    }

    fun write(skin: SkinConfig, output: OutputStream) = archive(skin, output, 2)
    fun writeLegacy(skin: SkinConfig, output: OutputStream) = archive(skin, output, 1)

    private fun archive(skin: SkinConfig, output: OutputStream, version: Int) {
        val payload = encodeVersion(skin, version)
        decode(payload)
        ZipOutputStream(output).use { zip ->
            fun entry(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray())
                zip.closeEntry()
            }
            entry("manifest.json", """{"format":"mooskin","version":$version}""")
            entry("skin.json", payload)
        }
    }

    fun read(input: InputStream): SkinConfig {
        val bytes = input.limited(MAX_ARCHIVE)
        validateDirectory(bytes)
        val data = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            repeat(2) {
                val file = requireNotNull(zip.nextEntry)
                require(file.name in names && file.name !in data && file.size <= MAX_JSON)
                data[file.name] = zip.limited(MAX_JSON).decodeToString(throwOnInvalidSequence = true)
                zip.closeEntry()
            }
            require(zip.nextEntry == null)
        }
        val manifest = flat(data.getValue("manifest.json"))
        require(manifest.keys == setOf("format", "version"))
        require(manifest["format"] == JsonPrimitive("mooskin") && manifest["version"] == flat(data.getValue("skin.json"))["version"])
        return decode(data.getValue("skin.json"))
    }

    // ZipInputStream accepts truncated archives. Check the expected two directory records too.
    private fun validateDirectory(bytes: ByteArray) {
        val b = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        fun u16(pos: Int) = b.getShort(pos).toInt() and 0xFFFF
        val end = bytes.size - 22
        require(end >= 0 && b.getInt(end) == 0x06054b50 && u16(end + 20) == 0)
        require(b.getInt(end + 4) == 0 && u16(end + 8) == 2 && u16(end + 10) == 2)
        var start = b.getInt(end + 16)
        require(start in 0 until end && b.getInt(end + 12) == end - start)
        val seen = mutableSetOf<String>()
        repeat(2) {
            require(start + 46 <= end && b.getInt(start) == 0x02014b50)
            val len = u16(start + 28)
            val name = String(bytes, start + 46, len, Charsets.UTF_8)
            require(name in names && seen.add(name))
            val local = b.getInt(start + 42)
            require(local in 0 until start && b.getInt(local) == 0x04034b50)
            require(u16(local + 26) == len && String(bytes, local + 30, len, Charsets.UTF_8) == name)
            require(b.getInt(start + 24) in 0..MAX_JSON)
            start += 46 + len + u16(start + 30) + u16(start + 32)
        }
        require(start == end)
    }

    private fun InputStream.limited(limit: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(2048)
        while (true) {
            val n = read(buf)
            if (n < 0) return out.toByteArray()
            require(n > 0 && out.size() + n <= limit)
            out.write(buf, 0, n)
        }
    }
}
