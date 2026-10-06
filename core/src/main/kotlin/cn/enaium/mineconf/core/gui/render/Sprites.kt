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

/**
 * A region of an atlas, the shape ImGui draws an image with.
 */
class Sprite(val texture: Long, val u0: Float, val v0: Float, val u1: Float, val v1: Float)

/**
 * The form of the sprite of the model the game draws for an id, next to the `item` and the `block` form
 * of the sprite of the same name: the particle the model names. A block of one texture has a sprite of
 * its own, but a block whose model is built from several of them, like a furnace or a grass block, has
 * only that one.
 */
const val MODEL_FORM = "model"

/**
 * The icon of a registry id. The game modules provide it, which lets the presets be built without
 * knowing anything about the game.
 */
fun interface SpriteProvider {
    /**
     * The sprite of [id] in the given [form], which is the sprite folder the caller wants, `item` or
     * `block`, or [MODEL_FORM] for the sprite of the model the game draws. Null when the game has no
     * sprite for it, in which case a render declines the value.
     */
    fun sprite(id: String, form: String): Sprite?
}

object Sprites {
    @Volatile
    private var provider: SpriteProvider? = null

    /** The game module registers its [provider] once, the presets resolve through it. */
    fun register(provider: SpriteProvider) {
        this.provider = provider
    }

    fun of(id: String, form: String): Sprite? {
        return provider?.sprite(id, form)
    }
}