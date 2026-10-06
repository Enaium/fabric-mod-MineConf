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

package cn.enaium.mineconf.core.gui.render

import cn.enaium.mineconf.core.conf.Conf
import cn.enaium.mineconf.core.utility.translation

/**
 * The text a key is written as in the language of the game. A mod names the confs it ships in the language
 * files of the game, so MineConf can show the name and the description of a conf of that mod without
 * knowing the game.
 */
fun interface Translator {
    /** The text of [key], or null when the language of the game does not translate it. */
    fun translate(key: String): String?
}

object Translations {
    @Volatile
    private var provider: Translator? = null

    /** The game module registers its [provider] once, a text is asked through it. */
    fun register(provider: Translator) {
        this.provider = provider
    }

    fun of(key: String): String? {
        return provider?.translate(key)
    }
}

/**
 * The name of [conf] written in the language of MineConf, which a mod ships under `<mod id>.<conf id>.name`
 * in the language files of the game, e.g. `onekeyminer.limit.name`. The name of the conf itself is used
 * when there is none, so a conf is never shown without a name.
 */
fun confName(conf: Conf<*>): String {
    return text(conf, "name") ?: conf.name
}

/** The description of [conf], see [confName], under `<mod id>.<conf id>.description`. */
fun confDescription(conf: Conf<*>): String {
    return text(conf, "description") ?: conf.description
}

/**
 * The text of the `<mod id>.<conf id>.<part>` key of [conf]. The language files of MineConf are read
 * first, so MineConf can translate the confs it ships itself, and then the language of the game, which is
 * where a mod ships the text of its own confs.
 */
private fun text(conf: Conf<*>, part: String): String? {
    val owner = conf.owner ?: return null
    val key = "${owner.id}.${conf.id}.$part"
    return translation(key) ?: Translations.of(key)
}
