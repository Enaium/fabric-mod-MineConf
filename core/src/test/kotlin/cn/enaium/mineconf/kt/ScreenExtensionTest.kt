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

import cn.enaium.mineconf.core.ConfBuilder
import cn.enaium.mineconf.core.MineConf
import cn.enaium.mineconf.core.conf.Conf
import cn.enaium.mineconf.core.conf.EnumConf
import cn.enaium.mineconf.core.conf.OptionConf
import cn.enaium.mineconf.core.gui.render.IdExtension
import cn.enaium.mineconf.core.gui.render.NameKeyProvider
import cn.enaium.mineconf.core.gui.render.Names
import cn.enaium.mineconf.core.gui.render.ScreenExtension
import cn.enaium.mineconf.core.gui.render.TypeExtension
import cn.enaium.mineconf.core.gui.render.ValueRender
import cn.enaium.mineconf.core.gui.render.drawValue
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * An extension applies to the confs its base class matches and to nothing else.
 *
 * @author Enaium
 */
class ScreenExtensionTest {
    enum class Kind {
        FIRST,
        SECOND
    }

    class Config {
        var option: OptionConf<String> = ConfBuilder.create()
            .id("option").name("Option").description("Option")
            .option<String>().options(listOf("a", "b")).build("a")

        var enumeration: EnumConf<Kind> = ConfBuilder.create()
            .id("enumeration").name("Enumeration").description("Enumeration")
            .enumeration<Kind>().type(Kind::class.java).build(Kind.FIRST)
    }

    private val config = Config()
    private val mineConf = MineConf("test", "Test", config)

    private fun confs(): Pair<Conf<*>, Conf<*>> = config.option to config.enumeration

    private fun drawnBy(extension: ScreenExtension, conf: Conf<*>, value: Any): Boolean {
        return extension.render(conf, value, 16f)
    }

    @Test
    fun matchesById() {
        val (option, enumeration) = confs()
        val drawn = mutableListOf<Any>()
        val extension = IdExtension(listOf("option"), ValueRender { _, value, _ ->
            drawn.add(value)
            true
        })
        assertTrue(drawnBy(extension, option, "a"))
        assertFalse(drawnBy(extension, enumeration, Kind.FIRST))
        assertEquals(listOf<Any>("a"), drawn)
    }

    @Test
    fun matchesByType() {
        val (option, enumeration) = confs()
        val extension = TypeExtension(listOf(EnumConf::class.java), ValueRender { _, _, _ -> true })
        assertFalse(drawnBy(extension, option, "a"))
        assertTrue(drawnBy(extension, enumeration, Kind.FIRST))
    }

    @Test
    fun aRenderCanMatchByItsOwnRule() {
        val (option, enumeration) = confs()
        val extension = ValueRender { _, _, _ -> true }.where { it.id == "option" }
        assertTrue(drawnBy(extension, option, "a"))
        assertFalse(drawnBy(extension, enumeration, Kind.FIRST))
    }

    @Test
    fun anExtensionCanBeAFunction() {
        val (option, _) = confs()
        val drawn = mutableListOf<Any>()
        val extension = ScreenExtension { _, value, _ ->
            drawn.add(value)
            true
        }
        assertTrue(drawnBy(extension, option, "a"))
        assertEquals(listOf<Any>("a"), drawn)
    }

    @Test
    fun declinedValueIsNotDrawn() {
        val (option, _) = confs()
        val extension = IdExtension(listOf("option"), ValueRender { _, _, _ -> false })
        assertFalse(drawnBy(extension, option, "a"))
    }

    @Test
    fun firstExtensionThatDrawsWins() {
        val (option, _) = confs()
        val drawn = mutableListOf<String>()
        val first = IdExtension(listOf("option"), ValueRender { _, _, _ ->
            drawn.add("first")
            false
        })
        val second = IdExtension(listOf("option"), ValueRender { _, _, _ ->
            drawn.add("second")
            true
        })
        assertTrue(drawValue(listOf(first, second), option, "a", 16f))
        assertEquals(listOf("first", "second"), drawn)
    }

    @Test
    fun extensionOnlyAppliesToTheConfsOfItsMineConf() {
        val (option, _) = confs()
        val extensions = IdExtension(listOf("option"), ValueRender { _, _, _ -> true })
        mineConf.extensions = listOf<ScreenExtension>(extensions)
        assertEquals(listOf<ScreenExtension>(extensions), mineConf.extensions)
        assertTrue(drawValue(mineConf.extensions, option, "a", 16f))
    }

    @Test
    fun aModCanNameAValueItShipsItself() {
        val keys = NameKeyProvider { value -> (value as? Kind)?.name?.let { "test.$it" } }
        Names.registerKeys(keys)
        try {
            assertEquals("test.FIRST", Names.keyOf(Kind.FIRST))
            assertEquals(null, Names.keyOf("minecraft:stone"))
        } finally {
            Names.registerKeys(NameKeyProvider { null })
        }
    }
}