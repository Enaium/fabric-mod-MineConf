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

import cn.enaium.fabric.imgui.font.ImGuiFonts
import cn.enaium.mineconf.core.MineConf
import cn.enaium.mineconf.core.config.MineConfConfig
import imgui.ImFont
import imgui.ImGui
import java.util.*

/**
 * @author Enaium
 */
object MineConfGui {

    /**
     * The bundled font is written to a temporary file: a font of the binding is added by file, see
     * [ImGuiFonts.temporaryFont].
     */
    private val minecraftFont by lazy {
        ImGuiFonts.temporaryFont(MineConf::class.java.getResourceAsStream("/Minecraft.ttf")!!, ".ttf")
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

    fun initFonts() {
        val atlas = ImGui.getIO().fonts
        if (font != null && context == ImGui.getCurrentContext().ptr && atlas.isBuilt()) {
            return
        }
        context = ImGui.getCurrentContext().ptr

        fontSize = 16f * MineConfConfig.fontScale.value

        font = ImGuiFonts.load(
            atlas, ImGuiFonts.Request(fontSize, minecraftFont, Locale.getDefault(), "MineConf")
        )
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

    fun initStyle() {
        when (MineConfConfig.style.value) {
            MineConfConfig.Style.DEFAULT -> {}
            MineConfConfig.Style.CLASSIC -> ImGui.styleColorsClassic()
            MineConfConfig.Style.LIGHT -> ImGui.styleColorsLight()
            MineConfConfig.Style.DARK -> ImGui.styleColorsDark()
        }
    }
}
