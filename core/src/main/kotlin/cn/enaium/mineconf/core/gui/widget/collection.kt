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

import cn.enaium.mineconf.core.conf.CollectionConf
import cn.enaium.mineconf.core.gui.render.matchesSearch
import cn.enaium.mineconf.core.utility.ImRemember
import cn.enaium.mineconf.core.utility.i18n
import imgui.ImGui
import imgui.ImVec2
import imgui.flag.ImGuiChildFlags
import imgui.type.ImString

/**
 * @author Enaium
 */
@Suppress("UNCHECKED_CAST")
fun CollectionConf<*>.collection(id: String) {
    this as CollectionConf<Any>
    ImGui.setNextItemWidth(-Float.MIN_VALUE)
    if (ImGui.beginListBox("${id}_list")) {
        this.value.forEachIndexed { index, item ->
            var remove = false
            valueRow(
                "${id}_${index}_item", this, item, ImGui.getTextLineHeight(), popup = {
                    remove = ImGui.menuItem(i18n("ui.mineconf.button.remove"))
                }
            )
            removePopup("${id}_${index}_remove", remove) {
                this.value = this.value.filterIndexed { filterIndex, _ -> filterIndex != index }
            }
            ImGui.separator()
        }
        ImGui.endListBox()
    }

    ImGui.setNextWindowSizeConstraints(ImVec2(0f, 0f), ImVec2(Float.MAX_VALUE, Float.MAX_VALUE))
    ImGui.setNextItemWidth(-Float.MIN_VALUE)
    if (ImGui.beginCombo("${id}_combo", "")) {
        val input by ImRemember.remember { ImString() }
        ImGui.setNextItemWidth(ImGui.getContentRegionAvail().x - ImGui.calcTextSize("Add").x * 1.5f)
        ImGui.inputTextWithHint("${id}_search", "", input)
        ImGui.sameLine()
            if (ImGui.button("Add $id")) {
            if (this.options?.contains(input.get()) != false) {
                this.value += converter(input.get())
            }
            ImGui.closeCurrentPopup()
        }
        ImGui.setNextWindowSizeConstraints(ImVec2(0f, 0f), ImVec2(Float.MAX_VALUE, 200f))
        if (ImGui.beginChild(
                "${id}_child",
                ImVec2(),
                ImGuiChildFlags.AutoResizeY or ImGuiChildFlags.AlwaysAutoResize
            )
        ) {
            this.options?.filter { matchesSearch(it, input.get()) }?.forEach {
                if (valueRow(it.toString(), this, it, ImGui.getTextLineHeight())) {
                    this.value += converter(it.toString())
                    ImGui.closeCurrentPopup()
                }
            }
            ImGui.endChild()
        }
        ImGui.endCombo()
    }
}