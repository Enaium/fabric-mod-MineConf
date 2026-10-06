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
import cn.enaium.mineconf.core.gui.render.Translations
import cn.enaium.mineconf.core.gui.render.confDescription
import cn.enaium.mineconf.core.gui.render.confName
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * A mod ships the name and the description of its confs in the language files of the game, under
 * `<mod id>.<conf id>.name` and `<mod id>.<conf id>.description`, and MineConf shows them.
 *
 * @author Enaium
 */
class ConfTextTest {
    class Config {
        var option: Conf<String> = ConfBuilder.create()
            .id("option").name("Option").description("Option of the test")
            .option<String>().options(listOf("a")).build("a")
    }

    private fun withTranslation(translation: (String) -> String?, test: () -> Unit) {
        Translations.register { translation(it) }
        try {
            test()
        } finally {
            Translations.register { null }
        }
    }

    @Test
    fun theNameAndTheDescriptionOfAConfAreTranslated() {
        val config = Config()
        MineConf("test", "Test", config)
        withTranslation({ key ->
            when (key) {
                "test.option.name" -> "Named"
                "test.option.description" -> "Described"
                else -> null
            }
        }) {
            assertEquals("Named", confName(config.option))
            assertEquals("Described", confDescription(config.option))
        }
    }

    @Test
    fun theTextOfTheConfIsUsedWhenThereIsNoTranslation() {
        val config = Config()
        MineConf("test", "Test", config)
        withTranslation({ null }) {
            assertEquals("Option", confName(config.option))
            assertEquals("Option of the test", confDescription(config.option))
        }
    }

    @Test
    fun theKeyOfAConfThatIsNotRegisteredIsNotEmpty() {
        val conf = ConfBuilder.create()
            .id("option").name("Option").description("Option of the test")
            .option<String>().options(listOf("a")).build("a")
        withTranslation({ key -> if (key == "test.option.name") "Named" else null }) {
            // A conf without a MineConf has no id to build a key from, so its own text is used.
            assertEquals("Option", confName(conf))
        }
    }
}
