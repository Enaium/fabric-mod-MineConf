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

package cn.enaium.mineconf.render

import cn.enaium.fabric.imgui.TextureBindings
import cn.enaium.mineconf.core.gui.render.MODEL_FORM
import cn.enaium.mineconf.core.gui.render.Sprite
import cn.enaium.mineconf.core.gui.render.SpriteProvider
import net.minecraft.block.Blocks
import net.minecraft.client.MinecraftClient
import net.minecraft.client.texture.SpriteAtlasTexture
import net.minecraft.item.ItemStack
import net.minecraft.registry.Registries
import net.minecraft.util.Identifier

/**
 * The sprites of the vanilla atlas, the one the inventory and the hotbar draw, so a preset shows
 * exactly what the game shows. A sprite is looked up by its name, which is
 * `<namespace>:<form>/<path>`, and the [MODEL_FORM] is the sprite of the model the game draws, which is
 * the only sprite a block of several textures has.
 *
 * Up to 1.20.6 the blocks and the items are stitched into one atlas, so both forms read from it.
 *
 * @author Enaium
 */
@Suppress("DEPRECATION") // The atlas constants are deprecated but still the only way to name an atlas.
object AtlasSprites : SpriteProvider {
    private val atlases = mapOf(
        "item" to SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE,
        "block" to SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE
    )

    /** No atlas has a sprite under this name, so its rect is how a missing sprite is recognized. */
    private val unknown = Identifier("minecraft", "block/mineconf_unknown")

    override fun sprite(id: String, form: String): Sprite? {
        val identifier = identifier(id) ?: return null
        if (identifier.path.isEmpty()) {
            return null
        }
        if (form == MODEL_FORM) {
            return modelSprite(identifier)
        }
        val location = atlases[form] ?: return null
        // The atlas of this moment is asked for everything: a resource reload stitches the atlas again
        // and replaces its sprites and its texture, so something held from an earlier load is stale.
        val atlas = MinecraftClient.getInstance().textureManager.getTexture(location) as? SpriteAtlasTexture
            ?: return null
        val sprite = atlas.getSprite(Identifier(identifier.namespace, "$form/${identifier.path}"))
        if (sprite === atlas.getSprite(unknown)) {
            return null
        }
        return Sprite(TextureBindings.INSTANCE.textureId(atlas), sprite.minU, sprite.minV, sprite.maxU, sprite.maxV)
    }

    /**
     * The sprite of the model the game draws for [identifier], which is the particle the model names.
     * A block of one texture has a sprite of its own, but a block whose model is built from several of
     * them, like a furnace or a grass block, has only that one, which is why the model is asked and not
     * the name.
     *
     * The block is asked and not the item, because a block can be named and drawn without the game
     * having an item for it.
     */
    private fun modelSprite(identifier: Identifier): Sprite? {
        val block = Registries.BLOCK.get(identifier)
        if (block === Blocks.AIR) {
            return null
        }
        return MinecraftClient.getInstance().blockRenderManager.getModel(block.defaultState)
            .particleSprite
            .let { sprite(it) }
    }

    /** The rect of [sprite] cut out of the texture of the atlas it belongs to. */
    private fun sprite(sprite: net.minecraft.client.texture.Sprite): Sprite? {
        val location = sprite.atlasId
        val atlas = MinecraftClient.getInstance().textureManager.getTexture(location) as? SpriteAtlasTexture
            ?: return null
        if (sprite === atlas.getSprite(unknown)) {
            return null
        }
        return Sprite(TextureBindings.INSTANCE.textureId(atlas), sprite.minU, sprite.minV, sprite.maxU, sprite.maxV)
    }

    private fun identifier(id: String): Identifier? {
        return try {
            Identifier(id)
        } catch (_: Exception) {
            null
        }
    }
}