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

package cn.enaium.mineconf.core.utility

import cn.enaium.mineconf.core.config.MineConfConfig
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode
import com.fasterxml.jackson.module.kotlin.readValue
import java.util.*

/**
 * The language the game itself is shown in. Only a game module can answer it, so MineConf can follow the
 * language of the game without knowing the game.
 */
fun interface GameLanguageProvider {
    /** The code of the language of the game, e.g. `zh_cn`, or null when the game has not loaded one. */
    fun language(): String?
}

object GameLanguage {
    @Volatile
    private var provider: GameLanguageProvider? = null

    /** The game module registers its provider once, the language of the game is asked through it. */
    fun register(provider: GameLanguageProvider) {
        this.provider = provider
    }

    /** The code of the language of the game, or null when no game module registered one. */
    fun language(): String? {
        return provider?.language()
    }
}

/**
 * The language MineConf writes its own text in: the one that is set, and when it is set to follow the
 * game, the language of the game. Every other language of the game, and a game that has none, is shown
 * in English, the language every translation of MineConf has.
 */
private fun mineConfLanguage(): String {
    val lang = MineConfConfig.lang.value
    if (lang != MineConfConfig.Lang.FOLLOW_GAME) {
        return lang.name.lowercase(Locale.getDefault())
    }

    val game = GameLanguage.language()?.lowercase(Locale.getDefault()) ?: return "en_us"
    return if (game.startsWith("zh")) "zh_cn" else "en_us"
}

fun i18n(key: String): String {
    val text = translation(key)
    return text ?: key
}

/**
 * The text of [key] in the language MineConf is shown in, with the text of the English files as the
 * fallback, or null when neither of them translates it.
 */
fun translation(key: String): String? {
    return translate(mineConfLanguage(), key) ?: translate("en_us", key)
}

private fun translate(lang: String, key: String): String? {
    try {
        val url = object {}::class.java.getResource("/lang/$lang.json") ?: return null
        return ObjectMapper().readValue<ObjectNode>(url.readText()).get(key)?.asText()
    } catch (_: Throwable) {
        return null
    }
}
