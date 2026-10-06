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

package cn.enaium.mineconf.core.command

import cn.enaium.mineconf.core.common.CommonSource
import com.mojang.brigadier.Command
import com.mojang.brigadier.StringReader
import com.mojang.brigadier.arguments.ArgumentType
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.builder.RequiredArgumentBuilder
import com.mojang.brigadier.context.CommandContext
import com.mojang.brigadier.exceptions.CommandSyntaxException
import com.mojang.brigadier.suggestion.Suggestions
import com.mojang.brigadier.suggestion.SuggestionsBuilder
import java.util.Locale
import java.util.concurrent.CompletableFuture

/**
 * Characters an option value is split at while matching, same as vanilla.
 */
private const val MATCH_SPLITTER = "._/"

/**
 * An argument reading a whole word. [StringArgumentType.string] stops at the separator, so an option
 * split at a separator needs its own reader, the way vanilla reads its identifiers.
 */
internal class SegmentArgumentType(private val separator: Char) : ArgumentType<String> {
    override fun parse(reader: StringReader): String {
        val start = reader.cursor
        while (reader.canRead() && reader.peek() != ' ' && reader.peek() != '\n') {
            reader.skip()
        }
        if (reader.cursor == start) {
            throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownArgument().create()
        }
        return reader.string.substring(start, reader.cursor)
    }

    override fun getExamples(): Collection<String> {
        return listOf("namespace${separator}value")
    }
}

/**
 * Whether [input] starts with [pattern] at any segment boundary, so `stone` matches `minecraft:stone`,
 * `foo_stone` and `stone.bricks`. Mirrors vanilla `SharedSuggestionProvider#matchesSubStr`.
 */
internal fun matchesSubStr(pattern: String, input: String): Boolean {
    var index = 0
    while (!input.startsWith(pattern, index)) {
        val splitter = (index until input.length).firstOrNull { MATCH_SPLITTER.indexOf(input[it]) > -1 } ?: -1
        if (splitter < 0) {
            return false
        }
        index = splitter + 1
    }
    return true
}

/**
 * Whether [value] matches the partially typed [pattern]. Once the pattern contains the separator the
 * leading segment is known and only the whole value is matched, otherwise the namespace or the path
 * alone is enough. Mirrors vanilla `SharedSuggestionProvider#filterResources`.
 */
internal fun matchesSegment(separator: Char, pattern: String, value: String): Boolean {
    if (pattern.indexOf(separator) > -1) {
        return matchesSubStr(pattern, value)
    }
    val index = value.indexOf(separator)
    if (index < 0) {
        return matchesSubStr(pattern, value)
    }
    return matchesSubStr(pattern, value.substring(0, index)) || matchesSubStr(pattern, value.substring(index + 1))
}

/**
 * The namespace a value written without one belongs to, the one the game reads an identifier in.
 */
private const val DEFAULT_NAMESPACE = "minecraft"

/**
 * The option [input] names, either exactly or as the single option its segments match, so `breach`
 * finds `minecraft:breaching`. A value written without the separator is read like the game reads an
 * identifier: it belongs to the default namespace first, so `stone` names `minecraft:stone` even though
 * the path alone starts the paths of others, and only then the single option whose path it is. Null when
 * nothing matches or when more than one option does, so an ambiguous input is never silently resolved to
 * the wrong option.
 */
internal fun <T> resolveSegment(separator: Char, options: Collection<T>, input: String): T? {
    val exact = options.firstOrNull { it.toString() == input }
    if (exact != null) {
        return exact
    }
    val pattern = input.lowercase(Locale.ROOT)
    if (pattern.indexOf(separator) < 0) {
        val values = options.map { it.toString().lowercase(Locale.ROOT) }
        val paths = options.filterIndexed { index, _ ->
            values[index].substringAfter(separator) == pattern
        }
        paths.singleOrNull()?.also { return it }
        paths.firstOrNull { it.toString().lowercase(Locale.ROOT).startsWith(DEFAULT_NAMESPACE + separator) }
            ?.also { return it }
    }
    return options.singleOrNull { matchesSegment(separator, pattern, it.toString()) }
}

/**
 * An argument holding one of [options] whose suggestions are matched per segment, so a partially typed
 * `stone` completes to `minecraft:stone`. A partially typed value runs as long as it names a single
 * option, an ambiguous one is rejected.
 */
internal fun <T> segmentOption(
    name: String,
    separator: Char,
    options: Collection<T>,
    execute: ((CommandContext<CommonSource>, T) -> Unit)?
): RequiredArgumentBuilder<CommonSource, String> {
    val values = options.map { it.toString() }
    val argument = argument<String>(name, SegmentArgumentType(separator))
        .suggests { _, builder ->
            val contents = builder.remaining.lowercase(Locale.ROOT)
            val suggestions = builder.createOffset(builder.start)
            values.forEach {
                if (matchesSegment(separator, contents, it)) {
                    suggestions.suggest(it)
                }
            }
            suggestions.buildFuture()
        }
    if (execute == null) {
        return argument
    }
    return argument.executes { context ->
        val input = StringArgumentType.getString(context, name)
        val option = resolveSegment(separator, options, input)
            ?: throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownArgument().create()
        execute(context, option)
        Command.SINGLE_SUCCESS
    }
}