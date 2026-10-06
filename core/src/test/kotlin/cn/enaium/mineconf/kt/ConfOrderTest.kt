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
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * The confs are listed in the order they are declared in the config object, the order a screen shows.
 *
 * @author Enaium
 */
class ConfOrderTest {
    class Config {
        // These ids hash into a different order than they are declared, so a hash order cannot pass.
        var apple: Conf<String> = conf("apple")
        var minecraft: Conf<String> = conf("minecraft")
        var zebra: Conf<String> = conf("zebra")
        var monkey: Conf<String> = conf("monkey")
        var banana: Conf<String> = conf("banana")
        var cherry: Conf<String> = conf("cherry")
        var diamond: Conf<String> = conf("diamond")
        var emerald: Conf<String> = conf("emerald")

        var notAConf: String = "not a conf"

        companion object {
            fun conf(id: String): Conf<String> {
                return ConfBuilder.create()
                    .id(id).name(id).description(id)
                    .literal<String>().build(id)
            }
        }
    }

    private val declarationOrder =
        listOf("apple", "minecraft", "zebra", "monkey", "banana", "cherry", "diamond", "emerald")

    @Test
    fun orderFollowsDeclaration() {
        assertEquals(declarationOrder, MineConf("order", "Order", Config()).getConf().keys.toList())
    }

    @Test
    fun orderSurvivesWriteAndRead() {
        val mineConf = MineConf("order", "Order", Config())
        mineConf.read(mineConf.write())
        assertEquals(declarationOrder, mineConf.getConf().keys.toList())
    }

    @Test
    fun orderSurvivesGetConf() {
        val config = Config()
        val mineConf = MineConf("order", "Order", config)
        mineConf.getConf(config)
        assertEquals(declarationOrder, mineConf.getConf().keys.toList())
    }
}