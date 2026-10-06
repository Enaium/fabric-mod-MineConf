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
import cn.enaium.mineconf.core.MineConfLoader
import cn.enaium.mineconf.core.command.execute.append
import cn.enaium.mineconf.core.command.execute.remove
import cn.enaium.mineconf.core.command.execute.set
import cn.enaium.mineconf.core.common.CommonSource
import cn.enaium.mineconf.core.common.text.Text
import cn.enaium.mineconf.core.conf.CollectionConf
import cn.enaium.mineconf.core.conf.MultimapConf
import cn.enaium.mineconf.core.conf.OptionConf
import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.exceptions.CommandSyntaxException
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.nio.file.Files
import kotlin.io.path.Path
import kotlin.io.path.toPath

/**
 * The options of a conf split at a separator are completed segment per segment, like vanilla does for
 * `minecraft:stone`.
 *
 * @author Enaium
 */
class SegmentTest {
    private val options =
        listOf("minecraft:stone", "minecraft:stone_bricks", "minecraft:dirt", "my_mod:stone")

    private class Source : CommonSource {
        override fun sendFeedback(text: Text) {
        }
    }

    class Config {
        var option: OptionConf<String> = ConfBuilder.create()
            .id("segment.option")
            .name("Segment Option")
            .description("An option split at a separator")
            .option<String>()
            .options(listOf("minecraft:stone", "minecraft:stone_bricks", "minecraft:dirt", "my_mod:stone"))
            .separator(':')
            .build("minecraft:dirt")

        var blocks: CollectionConf<String> = ConfBuilder.create()
            .id("segment.blocks")
            .name("Segment Blocks")
            .description("A collection of every block, split at a separator")
            .collection<String>()
            .options(
                listOf(
                    "minecraft:stone", "minecraft:stone_slab", "minecraft:stone_stairs", "minecraft:stonecutter",
                    "minecraft:cobblestone", "minecraft:dirt"
                )
            )
            .separator(':')
            .build(mutableListOf())

        var plain: OptionConf<String> = ConfBuilder.create()
            .id("segment.plain")
            .name("Plain Option")
            .description("An option without a separator")
            .option<String>()
            .options(listOf("minecraft:stone", "minecraft:stone_bricks", "minecraft:dirt", "my_mod:stone"))
            .build("minecraft:dirt")

        var collection: CollectionConf<String> = ConfBuilder.create()
            .id("segment.collection")
            .name("Segment Collection")
            .description("A collection split at a separator")
            .collection<String>()
            .options(listOf("minecraft:stone", "minecraft:stone_bricks"))
            .separator(':')
            .build(mutableListOf())

        var multimap: MultimapConf<String, String> = ConfBuilder.create()
            .id("segment.multimap")
            .name("Segment Multimap")
            .description("A multimap split at a separator")
            .multimap<String, String>()
            .keyOptions(listOf("minecraft:stone", "minecraft:dirt"))
            .valueOptions(listOf("my_mod:stone", "my_mod:stone_bricks"))
            .separator(':')
            .build(mutableMapOf())

        var plainMultimap: MultimapConf<String, String> = ConfBuilder.create()
            .id("segment.plain.multimap")
            .name("Plain Multimap")
            .description("A multimap without a separator")
            .multimap<String, String>()
            .keyOptions(listOf("minecraft:stone", "minecraft:dirt"))
            .valueOptions(listOf("my_mod:stone"))
            .build(mutableMapOf())
    }

    private val source = Source()
    private val userDir = System.getProperty("user.dir")
    private val path = Path("build/tmp/segment-test").toAbsolutePath()
    private lateinit var config: Config
    private lateinit var dispatcher: CommandDispatcher<CommonSource>

    @BeforeEach
    fun setUp() {
        // A conf keeps its value through the registry, which writes the config files on every change.
        System.setProperty("user.dir", path.toString())
        Files.createDirectories(path)
        config = Config()
        MineConfLoader.MINE_CONF["segment"] = MineConf("segment", "Segment", config)
        dispatcher = CommandDispatcher<CommonSource>()
        dispatcher.register(set())
        dispatcher.register(append())
        dispatcher.register(remove())
    }

    @AfterEach
    fun tearDown() {
        MineConfLoader.MINE_CONF.remove("segment")
        System.setProperty("user.dir", userDir)
        path.toFile().deleteRecursively()
    }

    private fun suggestions(command: String): List<String> {
        return dispatcher.getCompletionSuggestions(dispatcher.parse(command, source)).join().list.map { it.text }
    }

    private fun execute(command: String): Int {
        return dispatcher.execute(command, source)
    }

    @Test
    fun completeLeadingSegment() {
        assertEquals(options.sorted(), suggestions("set segment segment.option "))
        assertEquals(
            listOf("minecraft:dirt", "minecraft:stone", "minecraft:stone_bricks"),
            suggestions("set segment segment.option minec")
        )
        // Once the separator is typed the leading segment is known, so no other namespace matches.
        assertEquals(
            listOf("minecraft:dirt", "minecraft:stone", "minecraft:stone_bricks"),
            suggestions("set segment segment.option minecraft:")
        )
        assertEquals(
            listOf("minecraft:stone_bricks"),
            suggestions("set segment segment.option minecraft:stone_b")
        )
    }

    @Test
    fun completeTrailingSegment() {
        assertEquals(
            listOf("minecraft:stone", "minecraft:stone_bricks", "my_mod:stone"),
            suggestions("set segment segment.option stone")
        )
        // A segment only matches from a separator on, so the whole path is needed.
        assertEquals(listOf("minecraft:stone_bricks"), suggestions("set segment segment.option stone_bric"))
        assertEquals(listOf("my_mod:stone"), suggestions("set segment segment.option my_mod:sto"))
        assertEquals(listOf("my_mod:stone"), suggestions("set segment segment.option mod"))
    }

    @Test
    fun completeNothingWithoutSeparator() {
        assertEquals(emptyList<String>(), suggestions("set segment segment.plain stone"))
        assertEquals(emptyList<String>(), suggestions("set segment segment.plain stone "))
        assertEquals(
            listOf("minecraft:dirt", "minecraft:stone", "minecraft:stone_bricks"),
            suggestions("set segment segment.plain minec")
        )
    }

    @Test
    fun setCompleteValue() {
        assertEquals(1, execute("set segment segment.option my_mod:stone"))
        assertEquals("my_mod:stone", config.option.value)
    }

    @Test
    fun setPartialValue() {
        // A partially typed value runs as long as it names a single option.
        assertEquals(1, execute("set segment segment.option dirt"))
        assertEquals("minecraft:dirt", config.option.value)
        assertEquals(1, execute("set segment segment.option mod"))
        assertEquals("my_mod:stone", config.option.value)
    }

    @Test
    fun setValueOfTheDefaultNamespace() {
        // `stone` is the path of `minecraft:stone` and of `my_mod:stone`, and a value written without a
        // namespace is the one of the default namespace, like the game reads an identifier.
        assertEquals(1, execute("set segment segment.option stone"))
        assertEquals("minecraft:stone", config.option.value)
    }

    @Test
    fun setRejectAmbiguousValue() {
        // `s` names three options and is none of them, so it must not silently pick one of them.
        assertEquals(3, suggestions("set segment segment.option s").size)
        assertThrows(CommandSyntaxException::class.java) { execute("set segment segment.option s") }
        assertEquals("minecraft:dirt", config.option.value)
        assertThrows(CommandSyntaxException::class.java) { execute("set segment segment.option granite") }
        assertEquals("minecraft:dirt", config.option.value)
    }

    @Test
    fun appendBlockIdWithoutNamespace() {
        // The list holds every block, so `stone` is the path of several options, and it is the option of
        // the default namespace that is meant.
        assertEquals(1, execute("append segment segment.blocks stone"))
        assertEquals(listOf("minecraft:stone"), config.blocks.value.toList())
        assertEquals(1, execute("remove segment segment.blocks stone"))
        assertEquals(emptyList<String>(), config.blocks.value.toList())
    }

    @Test
    fun appendCompleteValue() {
        assertEquals(
            listOf("minecraft:stone", "minecraft:stone_bricks"),
            suggestions("append segment segment.collection stone")
        )
        assertEquals(1, execute("append segment segment.collection minecraft:stone"))
        assertEquals(listOf("minecraft:stone"), config.collection.value.toList())
        assertEquals(
            listOf("minecraft:stone", "minecraft:stone_bricks"),
            suggestions("remove segment segment.collection minecraft:s")
        )
        assertEquals(1, execute("remove segment segment.collection minecraft:stone"))
        assertEquals(emptyList<String>(), config.collection.value.toList())
    }

    @Test
    fun appendCompleteKeyAndValue() {
        assertEquals(listOf("minecraft:stone"), suggestions("append segment segment.multimap stone"))
        assertEquals(
            listOf("minecraft:dirt", "minecraft:stone"),
            suggestions("append segment segment.multimap mine")
        )
        assertEquals(
            listOf("my_mod:stone", "my_mod:stone_bricks"),
            suggestions("append segment segment.multimap minecraft:stone ")
        )
        assertEquals(1, execute("append segment segment.multimap minecraft:stone my_mod:stone"))
        assertEquals(mapOf("minecraft:stone" to listOf("my_mod:stone")), config.multimap.value)
    }

    @Test
    fun appendPartialKeyAndValue() {
        // A partially typed key and value both resolve, and the full option is what gets stored.
        assertEquals(1, execute("append segment segment.multimap stone my_mod:stone"))
        assertEquals(mapOf("minecraft:stone" to listOf("my_mod:stone")), config.multimap.value)
    }

    @Test
    fun appendValueOfTheDefaultNamespace() {
        // The key `stone` is the `minecraft:stone` option and the value `stone` is the only option whose
        // path it is, `my_mod:stone`.
        assertEquals(1, execute("append segment segment.multimap stone stone"))
        assertEquals(mapOf("minecraft:stone" to listOf("my_mod:stone")), config.multimap.value)
    }

    @Test
    fun appendRejectAmbiguousValue() {
        // The value `my_mod:s` names two options and is none of them.
        assertEquals(
            listOf("my_mod:stone", "my_mod:stone_bricks"),
            suggestions("append segment segment.multimap stone my_mod:s")
        )
        assertThrows(CommandSyntaxException::class.java) {
            execute("append segment segment.multimap stone my_mod:s")
        }
        assertEquals(emptyMap<String, Collection<String>>(), config.multimap.value)
    }

    @Test
    fun removeCompleteKeyOnly() {
        execute("append segment segment.multimap minecraft:stone my_mod:stone")
        assertEquals(listOf("minecraft:stone"), suggestions("remove segment segment.multimap stone"))
        assertEquals(1, execute("remove segment segment.multimap minecraft:stone"))
        assertEquals(emptyMap<String, Collection<String>>(), config.multimap.value)
    }

    @Test
    fun removeCompleteKeyAndValue() {
        execute("append segment segment.multimap minecraft:stone my_mod:stone")
        assertEquals(
            listOf("my_mod:stone", "my_mod:stone_bricks"),
            suggestions("remove segment segment.multimap minecraft:stone st")
        )
        assertEquals(1, execute("remove segment segment.multimap minecraft:stone my_mod:stone"))
        assertEquals(mapOf("minecraft:stone" to emptyList<String>()), config.multimap.value)
    }

    @Test
    fun plainMultimapStaysUnchanged() {
        assertEquals(emptyList<String>(), suggestions("append segment segment.plain.multimap stone"))
        assertEquals(
            listOf("minecraft:dirt", "minecraft:stone"),
            suggestions("append segment segment.plain.multimap minecraft:")
        )
        assertEquals(listOf("my_mod:stone"), suggestions("append segment segment.plain.multimap minecraft:stone "))
        assertEquals(1, execute("append segment segment.plain.multimap minecraft:stone my_mod:stone"))
        assertEquals(mapOf("minecraft:stone" to listOf("my_mod:stone")), config.plainMultimap.value)
        assertEquals(1, execute("remove segment segment.plain.multimap minecraft:stone"))
        assertEquals(emptyMap<String, Collection<String>>(), config.plainMultimap.value)
    }
}