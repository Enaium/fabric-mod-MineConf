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

import cn.enaium.mineconf.core.config.MineConfConfig
import cn.enaium.mineconf.core.utility.GameLanguage
import cn.enaium.mineconf.core.utility.i18n
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * The language of MineConf is the one that is set, and when it follows the game, the language of the
 * game, or English when the game has another language than the ones MineConf is translated in.
 *
 * @author Enaium
 */
class I18nTest {
    private val reset = "ui.mineconf.button.reset"

    private fun withLanguage(language: MineConfConfig.Lang, game: String?, test: () -> Unit) {
        val previous = MineConfConfig.lang.value
        MineConfConfig.lang.value = language
        GameLanguage.register { game }
        try {
            test()
        } finally {
            MineConfConfig.lang.value = previous
            GameLanguage.register { null }
        }
    }

    @Test
    fun aSetLanguageIsUsed() {
        withLanguage(MineConfConfig.Lang.ZH_CN, null) {
            assertEquals("重置", i18n(reset))
        }
        withLanguage(MineConfConfig.Lang.EN_US, null) {
            assertEquals("Reset", i18n(reset))
        }
    }

    @Test
    fun theLanguageOfTheGameIsFollowed() {
        withLanguage(MineConfConfig.Lang.FOLLOW_GAME, "zh_cn") {
            assertEquals("重置", i18n(reset))
        }
        withLanguage(MineConfConfig.Lang.FOLLOW_GAME, "zh_CN") {
            assertEquals("重置", i18n(reset))
        }
        withLanguage(MineConfConfig.Lang.FOLLOW_GAME, "en_us") {
            assertEquals("Reset", i18n(reset))
        }
    }

    @Test
    fun anotherLanguageOfTheGameIsShownInEnglish() {
        withLanguage(MineConfConfig.Lang.FOLLOW_GAME, "ja_jp") {
            assertEquals("Reset", i18n(reset))
        }
        withLanguage(MineConfConfig.Lang.FOLLOW_GAME, "de_de") {
            assertEquals("Reset", i18n(reset))
        }
    }

    @Test
    fun aGameWithoutALanguageIsShownInEnglish() {
        withLanguage(MineConfConfig.Lang.FOLLOW_GAME, null) {
            assertEquals("Reset", i18n(reset))
        }
    }

    @Test
    fun theOptionThatFollowsTheGameIsNamedInTheLanguageOfMineConf() {
        withLanguage(MineConfConfig.Lang.FOLLOW_GAME, "zh_cn") {
            assertEquals("跟随游戏", MineConfConfig.Lang.FOLLOW_GAME.toString())
        }
        withLanguage(MineConfConfig.Lang.FOLLOW_GAME, "en_us") {
            assertEquals("Follow the game", MineConfConfig.Lang.FOLLOW_GAME.toString())
        }
        withLanguage(MineConfConfig.Lang.ZH_CN, null) {
            assertEquals("跟随游戏", MineConfConfig.Lang.FOLLOW_GAME.toString())
        }
    }

    @Test
    fun anUnknownKeyIsItsOwnText() {
        withLanguage(MineConfConfig.Lang.EN_US, null) {
            assertEquals("mineconf.no.such.key", i18n("mineconf.no.such.key"))
        }
    }
}
