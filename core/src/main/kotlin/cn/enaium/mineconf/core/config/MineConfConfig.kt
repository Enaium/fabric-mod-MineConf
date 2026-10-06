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

package cn.enaium.mineconf.core.config

import cn.enaium.mineconf.core.ConfBuilder
import cn.enaium.mineconf.core.utility.i18n

/**
 * @author Enaium
 */
internal object MineConfConfig {
    val fontScale =
        ConfBuilder.create()
            .id("font_scale")
            .name("Font Scale")
            .description("Font scale of the ImGui")
            .number<Float>().range { it.min(1f).max(5f) }
            .step(0.1f).build(2f)

    val lang =
        ConfBuilder.create()
            .id("lang")
            .name("Lang")
            .description("Language for MineConf")
            .enumeration<Lang>()
            .type(Lang::class.java)
            .build(Lang.FOLLOW_GAME)

    enum class Lang {
        /**
         * The language of the game is followed, and English is used when the game has another language
         * than the ones MineConf is translated in.
         */
        FOLLOW_GAME,
        EN_US,
        ZH_CN;

        /**
         * The names of the languages are written in their own language, the one that follows the game is
         * written in the language MineConf is shown in.
         */
        override fun toString(): String {
            return when (this) {
                FOLLOW_GAME -> i18n("ui.lang.follow_game")
                EN_US -> "English"
                ZH_CN -> "中文"
            }
        }
    }

    val style = ConfBuilder.create()
        .id("style")
        .name("Style")
        .description("Style of the ImGui")
        .enumeration<Style>()
        .type(Style::class.java)
        .build(Style.DEFAULT)

    enum class Style(val title: String) {
        DEFAULT("Default"),
        CLASSIC("Classic"),
        LIGHT("Light"),
        DARK("Dark");

        override fun toString(): String {
            return title
        }
    }
}