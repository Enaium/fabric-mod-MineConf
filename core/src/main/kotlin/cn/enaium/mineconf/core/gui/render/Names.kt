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

import java.util.concurrent.CopyOnWriteArrayList

/**
 * The name a value is shown and searched by. The game module provides the names of the registry, a mod
 * provides the names of the values only it knows, like the constants of its own enums.
 */
fun interface NameProvider {
    /** The name of [value], or null when there is none. */
    fun name(value: Any): String?
}

/**
 * The key a value is translated by in the language files of the game. A mod registers one for the
 * values it ships translations for, so it can find its own text without knowing the game.
 */
fun interface NameKeyProvider {
    /** The key of [value], or null when the game does not translate it. */
    fun key(value: Any): String?
}

object Names {
    private val keys = CopyOnWriteArrayList<NameKeyProvider>()
    private val providers = CopyOnWriteArrayList<NameProvider>()

    /**
     * Registers a [provider] of translation keys. A key registered later takes precedence, so a mod
     * replaces what an earlier one resolves.
     */
    fun registerKeys(provider: NameKeyProvider) {
        keys.add(provider)
    }

    /** Registers a [provider] of ready made names, the last resort after the language files. */
    fun register(provider: NameProvider) {
        providers.add(provider)
    }

    /** The translation key of [value], asked of the newest key provider first. */
    fun keyOf(value: Any): String? {
        for (index in keys.indices.reversed()) {
            keys[index].key(value)?.also { return it }
        }
        return null
    }

    /** The name of [value], asked of the newest name provider first. */
    fun of(value: Any): String? {
        for (index in providers.indices.reversed()) {
            providers[index].name(value)?.also { return it }
        }
        return null
    }
}

/** The name the game shows for [value], or the value itself when nothing names it. */
fun displayName(value: Any): String {
    return Names.of(value) ?: value.toString()
}

/**
 * Whether [query] is empty or is part of the value itself or of the name it is shown by, so searching
 * finds a value by either.
 */
fun matchesSearch(value: Any, query: String): Boolean {
    if (query.isEmpty()) {
        return true
    }
    return value.toString().contains(query) || Names.of(value)?.contains(query) == true
}