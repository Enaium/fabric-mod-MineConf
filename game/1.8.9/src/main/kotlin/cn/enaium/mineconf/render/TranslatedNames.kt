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

import cn.enaium.mineconf.core.gui.render.NameProvider
import cn.enaium.mineconf.core.gui.render.Names
import cn.enaium.mineconf.core.gui.render.Translator
import cn.enaium.mineconf.core.utility.GameLanguageProvider
import net.minecraft.client.MinecraftClient
import cn.enaium.mineconf.mixin.LanguageAccessor
import net.minecraft.util.Language

/**
 * The name a value is shown and searched by, out of the language files of the game. A registry id is
 * named by the id behind one of the [FORMS], written with a dot between the namespace and the path, and
 * a mod names the values only it knows through [Names].
 *
 * @author Enaium
 */
object TranslatedNames : NameProvider, GameLanguageProvider, Translator {
    /**
     * The language of the game, which MineConf follows when its own language is set to follow the game,
     * e.g. `zh_cn`. Only the game module can name the language of the game, the core knows the languages
     * MineConf itself is translated in.
     */
    override fun language(): String? {
        return MinecraftClient.getInstance().options.language
    }

    /**
     * The text of [key] in the language of the game, for the name and the description a mod ships for its
     * own confs under `<mod id>.<conf id>.name` and `<mod id>.<conf id>.description`.
     */
    override fun translate(key: String): String? {
        return LanguageAccessor.mineconfGetInstance().translate(key)?.takeIf { it != key }
    }

    /** The kinds of thing the game names with a key, tried in this order. */
    private val FORMS = listOf("item", "block", "enchantment", "entity", "biome", "fluid", "potion")

    override fun name(value: Any): String? {
        val language = LanguageAccessor.mineconfGetInstance()
        val modKey = Names.keyOf(value)
        if (modKey != null) {
            val translated = language.translate(modKey)
            if (translated != null && translated != modKey) {
                return translated
            }
        }
        val id = value.toString()
        if (':' !in id) {
            return null
        }
        // The language files join the namespace and the path with a dot, an id joins them with a colon.
        val path = id.replace(':', '.')
        for (form in FORMS) {
            val key = "$form.$path"
            // An unknown key is returned unchanged, so anything else is a translation.
            val translated = language.translate(key)
            if (translated != null && translated != key) {
                return translated
            }
        }
        return null
    }
}
