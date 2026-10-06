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

package cn.enaium.mineconf.core.command.execute

import cn.enaium.mineconf.core.command.argument
import cn.enaium.mineconf.core.command.literal
import cn.enaium.mineconf.core.command.resolveSegment
import cn.enaium.mineconf.core.command.segmentOption
import cn.enaium.mineconf.core.common.CommonSource
import cn.enaium.mineconf.core.common.text.Color
import cn.enaium.mineconf.core.conf.MultimapConf
import cn.enaium.mineconf.core.utility.i18n
import cn.enaium.mineconf.core.utility.text
import com.mojang.brigadier.Command
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.builder.ArgumentBuilder
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import com.mojang.brigadier.context.CommandContext

/**
 * The key a value belongs to, either the known key of the enclosing literal or the typed key, resolved
 * the same way the key argument resolves it so a partially typed key stays the option it completes to.
 */
@Suppress("UNCHECKED_CAST")
private fun MultimapConf<Any, Any>.resolveKey(
    context: CommandContext<CommonSource>,
    keyOption: Any?
): Any {
    if (keyOption != null) {
        return keyOption
    }
    val input = StringArgumentType.getString(context, "key")
    val keyOptions = this.keyOptions ?: return this.keyConverter(input)
    val separator = this.separator
        ?: return keyOptions.firstOrNull { it.toString() == input } ?: this.keyConverter(input)
    return resolveSegment(separator, keyOptions, input) ?: this.keyConverter(input)
}

/**
 * @author Enaium
 */
@Suppress("UNCHECKED_CAST")
fun MultimapConf<*, *>.append(id: LiteralArgumentBuilder<CommonSource>) {
    this as MultimapConf<Any, Any>
    val separator = this.separator
    val keyOptions = this.keyOptions

    fun appendValue(keyOption: Any?): List<ArgumentBuilder<CommonSource, *>> {
        fun append(context: CommandContext<CommonSource>, valueOption: Any) {
            val key = resolveKey(context, keyOption)
            this.value += this.value.filter { it.key != key } +
                    mapOf(key to (this.value[key] ?: emptyList()) + valueOption)
            context.source.sendFeedback(i18n("command.append.success").text().style {
                color = Color.GREEN
            })
        }

        val valueOptions = this.valueOptions ?: return listOf(
            argument<String>(
                "value",
                StringArgumentType.string()
            ).executes { context ->
                append(context, this.valueConverter(StringArgumentType.getString(context, "value")))
                Command.SINGLE_SUCCESS
            })
        if (separator == null) {
            return valueOptions.map { valueOption ->
                literal(valueOption.toString()).executes { context ->
                    append(context, valueOption)
                    Command.SINGLE_SUCCESS
                }
            }
        }
        return listOf(segmentOption("value", separator, valueOptions) { context, valueOption ->
            append(context, valueOption)
        })
    }

    if (keyOptions != null && separator != null) {
        val key = segmentOption("key", separator, keyOptions, null)
        appendValue(null).forEach { key.then(it) }
        id.then(key)
        return
    }
    if (keyOptions != null) {
        keyOptions.forEach { keyOption ->
            val key = literal(keyOption.toString())
            appendValue(keyOption).forEach { key.then(it) }
            id.then(key)
        }
        return
    }
    val key = argument<String>("key", StringArgumentType.string())
    appendValue(null).forEach { key.then(it) }
    id.then(key)
}

/**
 * @author Enaium
 */
@Suppress("UNCHECKED_CAST")
fun MultimapConf<*, *>.remove(id: LiteralArgumentBuilder<CommonSource>) {
    this as MultimapConf<Any, Any>
    val separator = this.separator
    val keyOptions = this.keyOptions

    fun removeKey(context: CommandContext<CommonSource>, key: Any) {
        this.value = this.value.filter { it.key != key }
        context.source.sendFeedback(i18n("command.remove.success").text().style {
            color = Color.GREEN
        })
    }

    fun removeValue(keyOption: Any?): List<ArgumentBuilder<CommonSource, *>> {
        fun remove(context: CommandContext<CommonSource>, valueOption: Any) {
            val key = resolveKey(context, keyOption)
            this.value += this.value.filter { it.key != key } +
                    mapOf(key to (this.value[key] ?: emptyList()) - valueOption)
        }

        val valueOptions = this.valueOptions
        if (valueOptions == null) {
            return listOf(argument<String>("value", StringArgumentType.string()).executes { context ->
                remove(context, this.valueConverter(StringArgumentType.getString(context, "value")))
                Command.SINGLE_SUCCESS
            })
        }
        if (separator == null) {
            return valueOptions.map { valueOption ->
                literal(valueOption.toString()).executes { context ->
                    remove(context, valueOption)
                    Command.SINGLE_SUCCESS
                }
            }
        }
        return listOf(segmentOption("value", separator, valueOptions) { context, valueOption ->
            remove(context, valueOption)
        })
    }

    if (keyOptions != null && separator != null) {
        val key = segmentOption("key", separator, keyOptions) { context, keyOption ->
            removeKey(context, keyOption)
        }
        removeValue(null).forEach { key.then(it) }
        id.then(key)
        return
    }
    if (keyOptions != null) {
        keyOptions.forEach { keyOption ->
            val key = literal(keyOption.toString()).executes { context ->
                removeKey(context, keyOption)
                Command.SINGLE_SUCCESS
            }
            removeValue(keyOption).forEach { key.then(it) }
            id.then(key)
        }
        return
    }
    val key = argument<String>("key", StringArgumentType.string()).executes { context ->
        removeKey(context, this.keyConverter(StringArgumentType.getString(context, "key")))
        Command.SINGLE_SUCCESS
    }
    removeValue(null).forEach { key.then(it) }
    id.then(key)
}