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
package cn.enaium.mineconf.core

import cn.enaium.mineconf.core.gui.render.ScreenExtension

/**
 * @author Enaium
 */
interface MineConfService {
    fun conf(): MineConf

    /**
     * The screen extensions of this mod. They are only used by the screen of this mod, so an extension
     * can draw whatever the values of its own mod look like without checking whose screen it is on,
     * and it never sees the values of another mod. Attached while the service is loaded.
     *
     * Most extensions are a matcher of [cn.enaium.mineconf.core.gui.render.IdExtension] or
     * [cn.enaium.mineconf.core.gui.render.TypeExtension] around one of the renderers of the presets,
     * `IdExtension(listOf("axe"), itemRender())`, or `where` on a preset for a matcher of your own.
     */
    fun extensions(): Collection<ScreenExtension> {
        return emptyList()
    }
}
