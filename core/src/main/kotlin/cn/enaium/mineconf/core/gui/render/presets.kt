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

package cn.enaium.mineconf.core.gui.render


import imgui.ImGui
import imgui.ImVec2
import imgui.ImVec4
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The resolution of a vanilla item or block sprite in texels. Every sprite of the item and the block
 * atlas is cut out of a 16x16 texture and no version exposes the size of a sprite, so the presets size
 * the icon after it.
 */
private const val SPRITE_TEXELS = 16

/**
 * The sprite of [id], taking the first [form] the game knows. Null when it knows none of them, which
 * is what makes a preset decline the value instead of showing a broken icon.
 */
fun spriteOf(id: String, vararg forms: String): Sprite? {
    for (form in forms) {
        val sprite = Sprites.of(id, form)
        if (sprite != null) {
            return sprite
        }
    }
    return null
}

/**
 * Draws the icon of a registry id next to the name the game shows for it, trying the sprite [forms]
 * in order.
 */
fun iconRender(vararg forms: String): ValueRender {
    return ValueRender { _, value, height ->
        val sprite = spriteOf(value.toString(), *forms) ?: return@ValueRender false
        // The icon fills the row, so it is drawn at the size of the text next to it. The half texel
        // inset keeps the filter from bleeding the neighbours of the sprite into it.
        val size = max(SPRITE_TEXELS, height.roundToInt()).toFloat()
        val insetU = 0.5f * (sprite.u1 - sprite.u0) / SPRITE_TEXELS
        val insetV = 0.5f * (sprite.v1 - sprite.v0) / SPRITE_TEXELS
        ImGui.image(
            sprite.texture, ImVec2(size, size),
            ImVec2(sprite.u0 + insetU, sprite.v0 + insetV), ImVec2(sprite.u1 - insetU, sprite.v1 - insetV)
        )
        ImGui.sameLine()
        ImGui.textUnformatted(displayName(value))
        true
    }
}

/**
 * The icon of an item id next to its name, falling back to the block icon when there is no item, which
 * is how a block shows up as an item anyway, and to the icon of the model when neither has a sprite of
 * its own, which is the case for a block built from several textures.
 */
fun itemRender(): ValueRender = iconRender("item", "block", MODEL_FORM)

/** The icon of a block id next to its name, with the same fallbacks as [itemRender]. */
fun blockRender(): ValueRender = iconRender("block", "item", MODEL_FORM)

/** The name the game shows for the value, without an icon. */
fun nameRender(): ValueRender = ValueRender { _, value, _ ->
    ImGui.textUnformatted(displayName(value))
    true
}

/**
 * The name the game shows for the value, drawn in the colour of the row, so the values of a list that
 * only differ in their meaning are told apart without an icon.
 */
fun colorNameRender(color: ImVec4): ValueRender = ValueRender { _, value, _ ->
    ImGui.textColored(color, displayName(value))
    true
}