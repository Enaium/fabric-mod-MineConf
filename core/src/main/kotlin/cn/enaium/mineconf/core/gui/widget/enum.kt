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

package cn.enaium.mineconf.core.gui.widget

import cn.enaium.mineconf.core.conf.EnumConf
import cn.enaium.mineconf.core.gui.render.displayName
import imgui.ImGui

/**
 * @author Enaium
 */
@Suppress("UNCHECKED_CAST", "UPPER_BOUND_VIOLATED_IN_TYPE_OPERATOR_OR_PARAMETER_BOUNDS_WARNING")
fun EnumConf<*>.enum(id: String) {
    this as EnumConf<Enum<*>>
    ImGui.setNextItemWidth(-Float.MIN_VALUE)
    // A combo only takes its preview as text, so the name the game gives the value is used here.
    if (ImGui.beginCombo(id, displayName(this.value))) {
        this.type.enumConstants.forEach {
            if (valueRow(it.toString(), this, it, ImGui.getTextLineHeight())) {
                this.value = it
            }
        }
        ImGui.endCombo()
    }
}