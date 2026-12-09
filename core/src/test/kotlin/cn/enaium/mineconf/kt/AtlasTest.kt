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

package cn.enaium.mineconf.kt

import cn.enaium.mineconf.core.gui.MineConfGui
import cn.enaium.fabric.imgui.font.SystemFonts
import cn.enaium.fabric.imgui.font.ImGuiFonts
import imgui.ImGui
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import java.util.Locale

/**
 * The atlas of the backends of the binding has to hold every character before the first frame: the atlas
 * is locked while a frame is built (the backends do not support the texture updates of ImGui 1.92, so
 * nothing can be loaded into it then), and a character that is not in the atlas is drawn as the fallback
 * character, which is the `?` a missing glyph shows as.
 *
 * @author Enaium
 */
class AtlasTest {

    /**
     * Whether the system has a font that can render [text], only then does MineConf merge one and only
     * then can the atlas hold the text.
     */
    private fun hasSystemFont(locale: Locale, text: String): Boolean {
        return ImGuiFonts.systemFontNames(locale).any { name ->
            SystemFonts.findFontFiles(name).any { SystemFonts.supports(it, text) }
        }
    }

    @Test
    fun everyCharacterIsLoadedBeforeTheFirstFrame() {
        val locale = Locale.getDefault()
        val probe = ImGuiFonts.probeText(locale)
        assumeTrue(probe.length > 1, "the language of ${locale.language} has no text of its own")

        // the probe text of the language and the characters of the names that were drawn as `?` before
        // every character of the ranges was loaded
        val text = if (locale.language == "zh") probe + "鹃诡疣" else probe
        assumeTrue(hasSystemFont(locale, text), "no system font for ${locale.language} was found")

        ImGui.createContext()
        try {
            val io = ImGui.getIO()
            io.iniFilename = null
            io.displaySize = imgui.ImVec2(1280f, 720f)

            // the wrapper adds a default font and builds the atlas before MineConf adds its own fonts
            io.fonts.addFontDefault()
            io.fonts.build()

            MineConfGui.initFonts()

            // a frame locks the atlas, so this is what a window of MineConf is drawn with
            ImGui.newFrame()
            MineConfGui.pushFont()

            val fallback = ImGui.calcTextSizeX(ImGui.getFont().fallbackChar.toInt().toChar().toString())
            for (character in text) {
                assertNotEquals(
                    fallback,
                    ImGui.calcTextSizeX(character.toString()),
                    "U+%04X is not in the atlas and is drawn as the fallback character".format(character.code)
                )
            }

            MineConfGui.popFont()
            ImGui.endFrame()
            ImGui.render()
        } finally {
            ImGui.destroyContext()
        }
    }
}