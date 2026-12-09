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
import cn.enaium.mineconf.mixin.TextureAtlasAccessor
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.renderpearl.api.textures.AddressMode
import com.mojang.renderpearl.api.textures.FilterMode
import com.mojang.renderpearl.api.textures.GpuSampler
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.backend.opengl.FrameBufferAttachment
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.item.ItemStackRenderState
import net.minecraft.client.renderer.texture.TextureAtlas
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.data.AtlasIds
import net.minecraft.resources.Identifier
import net.minecraft.util.RandomSource
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import org.lwjgl.opengl.GL11
import java.util.OptionalDouble

/**
 * The sprites of the vanilla atlases, the ones the inventory and the hotbar draw, so a preset shows
 * exactly what the game shows. A sprite is looked up by its name, which is
 * `<namespace>:<form>/<path>`, and the [MODEL_FORM] is the sprite of the model the game draws, which is
 * the only sprite a block of several textures has.
 *
 * A form picks the atlas as well as the prefix, because the blocks and the items are stitched into two
 * separate atlases.
 *
 * @author Enaium
 */
@Suppress("DEPRECATION") // The atlas locations are deprecated but still the only way to name an atlas.
object AtlasSprites : SpriteProvider {
    private val atlases = mapOf(
        "block" to TextureAtlas.LOCATION_BLOCKS,
        "item" to TextureAtlas.LOCATION_ITEMS
    )

    /**
     * The id of the definition of the atlas of a texture location. The atlas manager of this version
     * names an atlas by the definition it stitches, not by the texture it fills, so the two names of the
     * atlases are paired here.
     */
    private val atlasIds = mapOf(
        TextureAtlas.LOCATION_BLOCKS to AtlasIds.BLOCKS,
        TextureAtlas.LOCATION_ITEMS to AtlasIds.ITEMS
    )

    /**
     * The atlas of [location]. The manager is the only way to an atlas of this version: the texture
     * manager hands out the texture of an atlas, not the atlas, and only the atlas knows its sprites,
     * the missing sprite and the texture views an icon is drawn with.
     */
    private fun atlasOf(location: Identifier): TextureAtlas? {
        val id = atlasIds[location] ?: return null
        var found: TextureAtlas? = null
        Minecraft.getInstance().atlasManager.forEach { atlasId, atlas ->
            if (found == null && atlasId == id) {
                found = atlas
            }
        }
        return found
    }

    /** No atlas has a sprite under this name, so it is how a missing sprite is recognized. */
    private val unknown = Identifier.withDefaultNamespace("block/mineconf_unknown")

    override fun sprite(id: String, form: String): Sprite? {
        val identifier = Identifier.tryParse(id) ?: return null
        if (identifier.path.isEmpty()) {
            return null
        }
        if (form == MODEL_FORM) {
            return modelSprite(identifier)
        }
        val location = atlases[form] ?: return null
        // The atlas of this moment is asked for everything: a resource reload stitches the atlas again
        // and replaces its sprites and its texture, so something held from an earlier load is stale.
        val atlas = atlasOf(location) ?: return null
        val sprite = atlas.getSprite(
            Identifier.fromNamespaceAndPath(identifier.namespace, "$form/${identifier.path}")
        )
        if (sprite === atlas.getSprite(unknown)) {
            return null
        }
        return Sprite(texture(location, atlas), sprite.u0, sprite.v0, sprite.u1, sprite.v1)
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
        val block = BuiltInRegistries.BLOCK.getValue(identifier) ?: return null
        val material = Minecraft.getInstance().modelManager.blockStateModelSet
            .getParticleMaterial(block.defaultBlockState())
        return material?.let { sprite(it.sprite) }
    }

    /** The rect of [sprite] cut out of the texture of the atlas it belongs to. */
    private fun sprite(sprite: TextureAtlasSprite): Sprite? {
        val location = sprite.atlasLocation()
        val atlas = atlasOf(location) ?: return null
        if (sprite === atlas.getSprite(unknown)) {
            return null
        }
        return Sprite(texture(location, atlas), sprite.u0, sprite.v0, sprite.u1, sprite.v1)
    }

    /**
     * The ImGui texture of the atlas. The game of this version samples its textures with samplers and
     * leaves the parameters of a texture alone, so ImGui, which samples with the parameters, would
     * magnify an icon with the linear default of OpenGL and show it blurred. The magnification is set to
     * the nearest texel, which is how the game sampled before it used samplers, and the view is handed
     * over with a sampler of the nearest texel for the textures that are not OpenGL.
     */
    private fun texture(location: Identifier, atlas: TextureAtlas): Long {
        val views = (atlas as TextureAtlasAccessor).`mineconf$mipViews`()
        val view = views?.firstOrNull() ?: return 0L
        return TextureBindings.INSTANCE.textureId(view, nearestSampler())
    }

    /**
     * Sets the magnification of the atlases to the nearest texel, which the draw of a row needs: ImGui
     * samples a texture with the parameters of the texture itself, and the game of this version leaves
     * them at the linear default of OpenGL because it samples with samplers, so a magnified icon would be
     * drawn between the texels and look blurred. It is applied before every draw, because the parameters
     * belong to the texture of the game.
     */
    fun prepare() {
        atlases.forEach { (_, location) ->
            val atlas = atlasOf(location) ?: return@forEach
            val views = (atlas as TextureAtlasAccessor).`mineconf$mipViews`()
            nearest(views?.firstOrNull()?.texture())
        }
    }

    /** Only the textures of the OpenGL backend have a GL name to set the parameters of. */
    private fun nearest(texture: GpuTexture?) {
        val attachment = texture as? FrameBufferAttachment ?: return
        val previous = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D)
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, attachment.glId())
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST)
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST)
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, previous)
    }

    private var sampler: GpuSampler? = null

    /** The sampler of the icons: the nearest texel, so a magnified icon shows the pixels of the game. */
    private fun nearestSampler(): GpuSampler {
        sampler?.also { return it }
        val created = RenderSystem.getDevice().createSampler(
            AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE,
            FilterMode.NEAREST, FilterMode.NEAREST,
            1, OptionalDouble.empty()
        )
        sampler = created
        return created
    }
}
