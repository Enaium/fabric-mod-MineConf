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

package cn.enaium.mineconf

import cn.enaium.fabric.imgui.DefaultImGui
import cn.enaium.fabric.imgui.ImGuiRenderable
import cn.enaium.mineconf.core.gui.MineConfGui
import cn.enaium.mineconf.core.gui.render.Names
import cn.enaium.mineconf.core.gui.render.Sprites
import cn.enaium.mineconf.core.gui.render.Translations
import cn.enaium.mineconf.core.utility.GameLanguage
import cn.enaium.mineconf.render.TranslatedNames
import cn.enaium.mineconf.render.AtlasSprites
import imgui.ImGuiIO

/**
 * @author Enaium
 */
class MineConfImGui : DefaultImGui(null) {
    override fun draw(renderable: ImGuiRenderable) {
        // The rows draw the textures of the game, which the draw of ImGui magnifies with the parameters of
        // the texture, so they are set before the interface is drawn.
        AtlasSprites.prepare()
        super.draw(renderable)
    }

    override fun configure(data: ImGuiIO) {
        super.configure(data)
        // The names have to be there before the fonts are built, because the atlas is asked for the
        // characters of every name the screen can show.
        Sprites.register(AtlasSprites)
        Names.register(TranslatedNames)
        Translations.register(TranslatedNames)
        // The language of the game, so MineConf can follow it.
        GameLanguage.register(TranslatedNames)
        MineConfGui.initFonts()
        MineConfGui.initStyle()
    }
}