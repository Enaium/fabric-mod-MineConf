/*
 * Copyright 2026 Enaium
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package cn.enaium.mineconf.core.gui

import cn.enaium.mineconf.core.MineConf
import cn.enaium.mineconf.core.config.MineConfConfig
import cn.enaium.mineconf.core.utility.SystemFontFinder
import imgui.ImFont
import imgui.ImFontAtlas
import imgui.ImFontConfig
import imgui.ImGui
import java.nio.file.Files
import java.util.*

/**
 * @author Enaium
 */
object MineConfGui {

    /**
     * The bundled font is written to a temporary file: the memory font of the binding keeps a pointer to a
     * buffer of the byte array that is released after the call, so a merged font would read garbage.
     */
    private val minecraftFont by lazy {
        val path = Files.createTempFile("mineconf-", ".ttf")
        path.toFile().deleteOnExit()
        MineConf::class.java.getResourceAsStream("/Minecraft.ttf")!!.use { input ->
            Files.newOutputStream(path).use { output -> input.copyTo(output) }
        }
        path.toFile()
    }

    /**
     * Font of the MineConf windows, the default font of the ImGui context is left alone, so only the
     * windows of MineConf use it.
     */
    private var font: ImFont? = null

    /**
     * The context the font was built for, a font is freed with the context and the fonts have to be built
     * again for the atlas of another one.
     */
    private var context = 0L

    private var fontSize = 0f

    /**
     * The configurations are kept alive, a temporary one can be collected while ImGui is still reading it.
     */
    private val bundledFontConfig = ImFontConfig()

    private val mergeFontConfig = ImFontConfig()

    fun initFonts() {
        val io = ImGui.getIO()
        val atlas = io.fonts
        if (font != null && context == ImGui.getCurrentContext().ptr && atlas.isBuilt()) {
            return
        }
        context = ImGui.getCurrentContext().ptr

        fontSize = 16f * MineConfConfig.fontScale.value

        // Do not replace the default font of the context, otherwise every other window would use it too. The
        // wrapper is never null, so the pointer has to be checked.
        if (io.fontDefault.ptr == 0L) {
            io.fontDefault = atlas.addFontDefault()
        }

        // The glyph ranges are not given to the atlas: the binding releases the array right after the call
        // while the atlas reads the ranges of a font not before it is built, so what it would read is the
        // memory the array had, not the ranges. The characters are loaded by preload instead.
        val bundled = try {
            atlas.addFontFromFileTTF(
                minecraftFont.absolutePath,
                fontSize,
                bundledFontConfig
            )
        } catch (e: Throwable) {
            System.err.println("MineConf: unable to load the bundled font: $e")
            null
        }

        val system = addSystemFont(atlas, bundled != null)

        font = bundled ?: system

        font?.also {
            val required = requiredText(atlas)
            val missing = preload(it, required)
            println(
                "MineConf: the font atlas holds ${required.length - missing} of ${required.length} " +
                    "characters, $missing of them are not in the fonts"
            )
        }

        atlas.build()
    }

    /**
     * Every character of the ranges of the atlas, which are the scripts ImGui knows. The ranges are asked
     * of the atlas, they cannot be passed to a font (see [initFonts]).
     */
    private fun requiredText(atlas: ImFontAtlas): String {
        val required = BitSet()
        listOf(
            atlas.glyphRangesDefault,
            atlas.glyphRangesGreek,
            atlas.glyphRangesKorean,
            atlas.glyphRangesJapanese,
            atlas.glyphRangesChineseFull,
            atlas.glyphRangesChineseSimplifiedCommon,
            atlas.glyphRangesCyrillic,
            atlas.glyphRangesThai,
            atlas.glyphRangesVietnamese
        ).forEach { ranges ->
            // The arrays of the binding are the pairs of a range, they have no terminating zero.
            for (index in 0 until ranges.size - 1 step 2) {
                val from = ranges[index].toInt() and 0xFFFF
                val to = ranges[index + 1].toInt() and 0xFFFF
                required.set(from, to + 1)
            }
        }

        val text = StringBuilder(required.cardinality())
        for (code in 0 until 0x10000) {
            if (required.get(code)) {
                text.append(code.toChar())
            }
        }
        return text.toString()
    }

    /**
     * Loads the glyphs of every character of [text] into the atlas by measuring it. The backends of the
     * binding do not support the texture updates of ImGui 1.92, so the atlas is locked while a frame is
     * built: a character that is not in the atlas by then is drawn as `?`. Every character has to be
     * loaded before the first frame, and a font that was given no glyph ranges loads the characters of the
     * default ranges only.
     *
     * Returns how many characters of [text] the fonts cannot render, a character of a font that did not
     * make it into the atlas keeps the advance of the fallback character.
     */
    private fun preload(font: ImFont, text: String): Int {
        font.calcTextSizeAX(fontSize, Float.MAX_VALUE, 0f, text)

        val fallback = font.fallbackChar.toInt().takeIf { it != 0 } ?: return 0
        val fallbackAdvance =
            font.calcTextSizeAX(fontSize, Float.MAX_VALUE, 0f, fallback.toChar().toString())

        var missing = 0
        for (character in text) {
            if (font.calcTextSizeAX(fontSize, Float.MAX_VALUE, 0f, character.toString()) == fallbackAdvance) {
                missing++
            }
        }
        return missing
    }

    /**
     * Applies the font of MineConf to the windows drawn until [popFont], other windows are not affected.
     */
    fun pushFont() {
        font?.also {
            ImGui.pushFont(it, fontSize)
        }
    }

    fun popFont() {
        if (font != null) {
            ImGui.popFont()
        }
    }

    /**
     * Merges a font of the system that can render the language of the system, so the bundled font does not
     * have to contain every script. Returns the font of the system when the bundled font is not available.
     */
    private fun addSystemFont(atlas: ImFontAtlas, merge: Boolean): ImFont? {
        val locale = Locale.getDefault()
        val probe = probeText(locale)

        getSystemFonts(locale).forEach { name ->
            SystemFontFinder.findFontFiles(name).forEach { fontFile ->
                if (!SystemFontFinder.supports(fontFile, probe)) {
                    return@forEach
                }
                try {
                    mergeFontConfig.mergeMode = merge
                    mergeFontConfig.fontNo = fontFile.faceIndex
                    // The system font is the one that carries every character of the ranges and most of
                    // them are wide, they have no use for subpixel positioning, so the atlas halves.
                    mergeFontConfig.oversampleH = 1
                    atlas.addFontFromFileTTF(
                        fontFile.file.absolutePath,
                        fontSize,
                        mergeFontConfig
                    )?.also {
                        println(
                            "MineConf: ${if (merge) "merged" else "added"} the system font " +
                                "${fontFile.file} (face ${fontFile.faceIndex}, ${fontFile.family})"
                        )
                        return it
                    }
                } catch (e: Throwable) {
                    System.err.println("MineConf: unable to load the system font ${fontFile.file}: $e")
                }
            }
        }

        System.err.println("MineConf: no system font for ${locale.language} was found")
        return null
    }

    /**
     * A text of the language of the system, a font has to contain every character of it, otherwise it cannot
     * render the language. Simplified characters are used for Chinese, so a traditional only font is skipped.
     */
    internal fun probeText(locale: Locale): String {
        return when (locale.language) {
            "zh" -> "中发门见"
            "ja" -> "あ漢"
            "ko" -> "한글"
            else -> "A"
        }
    }

    internal fun getSystemFonts(locale: Locale): List<String> {
        return when (locale.language) {
            "zh" -> listOf(
                "PingFang SC",
                "PingFang",
                "Hiragino Sans GB",
                "STHeiti",
                "Heiti SC",
                "Songti SC",
                "Songti",
                "Arial Unicode",
                "Microsoft YaHei",
                "msyh",
                "SimSun",
                "simsun",
                "SimHei",
                "Noto Sans CJK SC",
                "Noto Sans SC",
                "Source Han Sans",
                "sourcehan"
            )

            "ja" -> listOf(
                "Hiragino Sans",
                "Yu Gothic",
                "Meiryo",
                "Noto Sans CJK JP",
                "Source Han Sans",
                "sourcehan"
            )

            "ko" -> listOf(
                "Apple SD Gothic Neo",
                "Malgun Gothic",
                "Noto Sans CJK KR",
                "Source Han Sans",
                "sourcehan"
            )

            else -> listOf(
                "Segoe UI",
                "Helvetica Neue",
                "Arial"
            )
        }
    }

    fun initStyle() {
        when (MineConfConfig.style.value) {
            MineConfConfig.Style.DEFAULT -> {}
            MineConfConfig.Style.CLASSIC -> ImGui.styleColorsClassic()
            MineConfConfig.Style.LIGHT -> ImGui.styleColorsLight()
            MineConfConfig.Style.DARK -> ImGui.styleColorsDark()
        }
    }
}
