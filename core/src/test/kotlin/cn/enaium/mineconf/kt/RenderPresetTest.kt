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

import cn.enaium.mineconf.core.gui.render.Sprite
import cn.enaium.mineconf.core.gui.render.SpriteProvider
import cn.enaium.mineconf.core.gui.render.Sprites
import cn.enaium.mineconf.core.gui.render.spriteOf
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.util.concurrent.CopyOnWriteArrayList

/**
 * A sprite is looked up in the forms in order and the first one the game knows wins.
 *
 * @author Enaium
 */
class RenderPresetTest {
    private val sprite = Sprite(7L, 0f, 0f, 1f, 1f)
    private val asked = CopyOnWriteArrayList<String>()

    /** A provider that only knows the given `<form>/<id>` pairs and records every lookup. */
    private fun knows(vararg sprites: String) {
        asked.clear()
        val known = sprites.toSet()
        Sprites.register(SpriteProvider { id, form ->
            asked.add("$form/$id")
            if ("$form/$id" in known) sprite else null
        })
    }

    @AfterEach
    fun tearDown() {
        Sprites.register { _, _ -> null }
    }

    @Test
    fun fallsBackToTheNextForm() {
        knows("block/minecraft:stone")
        assertEquals(sprite, spriteOf("minecraft:stone", "item", "block"))
        assertEquals(listOf("item/minecraft:stone", "block/minecraft:stone"), asked)
    }

    @Test
    fun stopsAtTheFirstKnownForm() {
        knows("item/minecraft:stone", "block/minecraft:stone")
        assertEquals(sprite, spriteOf("minecraft:stone", "item", "block"))
        assertEquals(listOf("item/minecraft:stone"), asked)
    }

    @Test
    fun blockFormIsAskedFirstForABlock() {
        knows("item/minecraft:stone", "block/minecraft:stone")
        assertEquals(sprite, spriteOf("minecraft:stone", "block", "item"))
        assertEquals(listOf("block/minecraft:stone"), asked)
    }

    @Test
    fun unknownIdHasNoSprite() {
        knows("block/minecraft:dirt")
        assertNull(spriteOf("minecraft:stone", "item", "block"))
        assertEquals(listOf("item/minecraft:stone", "block/minecraft:stone"), asked)
    }

    @Test
    fun withoutAnyProviderThereIsNoSprite() {
        Sprites.register { _, _ -> null }
        assertNull(spriteOf("minecraft:stone", "item", "block"))
    }
}