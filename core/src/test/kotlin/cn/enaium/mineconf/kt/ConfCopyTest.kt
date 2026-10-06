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
import cn.enaium.mineconf.core.conf.Conf
import cn.enaium.mineconf.core.conf.MultimapConf
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * A mod changes the default value of a conf, or its options, by replacing the instance in its config
 * object with a copy. The value the registry keeps has to stay reachable through the copy.
 *
 * @author Enaium
 */
class ConfCopyTest {
    class Config {
        var compatibility: MultimapConf<String, String> = ConfBuilder.create()
            .id("compatibility").name("Compatibility").description("Compatibility")
            .multimap<String, String>().separator(':').build(mutableMapOf())
    }

    private val saved = mapOf("minecraft:mending" to listOf("minecraft:infinity"))

    private val builtIn = mapOf("minecraft:sharpness" to listOf("minecraft:smite"))

    private fun withConfig(block: (Config, MineConf) -> Unit) {
        // The value of a conf is saved next to the game, which the test does not run in, so the game
        // directory of the test is a temporary one.
        val gameDirectory = java.nio.file.Files.createTempDirectory("mineconf-conf-copy")
        System.setProperty("user.dir", gameDirectory.toString())

        val config = Config()
        val mineConf = MineConf("confcopy", "ConfCopy", config)
        MineConfLoader.MINE_CONF["confcopy"] = mineConf
        try {
            mineConf.read("""{"compatibility":{"value":{"minecraft:mending":["minecraft:infinity"]}}}""")
            block(config, mineConf)
        } finally {
            MineConfLoader.MINE_CONF.remove("confcopy")
        }
    }

    @Test
    fun theValueIsKeptWhenTheConfIsReplacedByACopy() {
        withConfig { config, _ ->
            config.compatibility = config.compatibility.copy(defaultValue = builtIn, keyOptions = listOf("x"))
            assertEquals(saved, config.compatibility.value)
        }
    }

    @Test
    fun theResetOfAConfUsesTheDefaultOfTheCopy() {
        withConfig { config, mineConf ->
            config.compatibility = config.compatibility.copy(defaultValue = builtIn)
            @Suppress("UNCHECKED_CAST")
            val conf = mineConf.getConf("compatibility") as Conf<Any>
            conf.value = conf.defaultValue
            assertEquals(builtIn, conf.value)
        }
    }
}
