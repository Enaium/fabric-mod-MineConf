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

/**
 * How the value of a conf is drawn. It knows nothing about the conf it draws, so the same renderer
 * serves every conf that accepts it. Returning false leaves the value to the plain text, which is how
 * a renderer declines the values it does not know.
 */
fun interface ValueRender {
    fun draw(conf: Conf<*>, value: Any, height: Float): Boolean

    /**
     * Applies this renderer to the confs [accepts] matches only. For a matcher of your own, e.g.
     * `itemRender().where { it is CollectionConf<*> }`, since [IdExtension] and [TypeExtension] cover
     * the confs of an id and the confs of a type.
     */
    fun where(accepts: (Conf<*>) -> Boolean): ScreenExtension {
        return ScreenExtension { conf, value, height -> accepts(conf) && draw(conf, value, height) }
    }
}

/**
 * The rows a mod draws itself: which of the confs of its screen the extension applies to and what is
 * drawn in their rows. A mod returns one per thing it adds from its [cn.enaium.mineconf.core.MineConfService],
 * so MineConf only ever applies it to the screen of the confs of that mod and an extension can never
 * touch the values of another mod.
 *
 * The two matchers [IdExtension] and [TypeExtension] cover the confs of an id and the confs of a type,
 * which is what most of the extensions want. An extension that matches its confs in another way is one
 * itself, [ValueRender.where] on a renderer of the presets or `ScreenExtension { conf, value, height ->
 * ... }`.
 */
fun interface ScreenExtension {
    /**
     * Draws [value] of [conf] after the current ImGui cursor. False leaves the value to the plain text,
     * which is how an extension declines a conf or a value it does not draw.
     */
    fun render(conf: Conf<*>, value: Any, height: Float): Boolean
}

/** Applies to the confs with one of the [ids]. */
class IdExtension(
    private val ids: Collection<String>,
    private val render: ValueRender
) : ScreenExtension {
    override fun render(conf: Conf<*>, value: Any, height: Float): Boolean {
        return conf.id in ids && render.draw(conf, value, height)
    }
}

/** Applies to every conf of one of the [types], e.g. `EnumConf::class.java`. */
class TypeExtension(
    private val types: Collection<Class<out Conf<*>>>,
    private val render: ValueRender
) : ScreenExtension {
    override fun render(conf: Conf<*>, value: Any, height: Float): Boolean {
        return types.any { it.isInstance(conf) } && render.draw(conf, value, height)
    }
}

/** Draws [value] with the first of [extensions] that applies to [conf] and draws it. */
fun drawValue(extensions: Collection<ScreenExtension>, conf: Conf<*>, value: Any, height: Float): Boolean {
    for (extension in extensions) {
        if (extension.render(conf, value, height)) {
            return true
        }
    }
    return false
}
