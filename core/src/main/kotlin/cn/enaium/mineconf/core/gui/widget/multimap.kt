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

import cn.enaium.mineconf.core.conf.MultimapConf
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
fun MultimapConf<*, *>.multimap(id: String) {
    this as MultimapConf<Any, Any>

    var currentKey by ImRemember.remember { null as Any? }

    val width = ImGui.getContentRegionAvail().x
    val spacing = ImGui.getStyle().itemSpacing.x
    val half = (width - spacing) * 0.5f

    if (ImGui.beginChild(
            "${id}_left",
            ImVec2(half, 0f),
            ImGuiChildFlags.AutoResizeY or ImGuiChildFlags.AlwaysAutoResize
        )
    ) {
        ImGui.setNextItemWidth(-Float.MIN_VALUE)
        if (ImGui.beginListBox("${id}_key_list")) {
            this.value.keys.forEachIndexed { index, item ->
                var remove = false
                if (valueRow(
                        "${id}_${index}_key", this, item, ImGui.getTextLineHeight(), item == currentKey, popup = {
                        remove = ImGui.menuItem(i18n("ui.mineconf.button.remove"))
                    })
                ) {
                    currentKey = item
                }
                removePopup("${id}_${index}_key_remove", remove) {
                    this.value = this.value.filterKeys { it != item }
                    if (currentKey == item) {
                        currentKey = null
                    }
                }
                ImGui.separator()
            }
            ImGui.endListBox()
        }

        ImGui.setNextWindowSizeConstraints(ImVec2(0f, 0f), ImVec2(Float.MAX_VALUE, Float.MAX_VALUE))
        ImGui.setNextItemWidth(-Float.MIN_VALUE)
        if (ImGui.beginCombo("${id}_key_combo", "")) {
            val input by ImRemember.remember { ImString() }
            ImGui.setNextItemWidth(ImGui.getContentRegionAvail().x - ImGui.calcTextSize("Add").x * 1.5f)
            ImGui.inputTextWithHint("${id}_search", "", input)
            ImGui.sameLine()
            if (ImGui.button("Add $id")) {
                if (this.keyOptions?.contains(input.get()) != false) {
                    this.value = this.value + mapOf(keyConverter(input.get()) to emptyList())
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
                this.keyOptions?.filter { matchesSearch(it, input.get()) }?.forEach {
                    if (valueRow("${it}${id}", this, it, ImGui.getTextLineHeight())) {
                        this.value = this.value + mapOf(keyConverter(it.toString()) to emptyList())
                        ImGui.closeCurrentPopup()
                    }
                }
                ImGui.endChild()
            }
            ImGui.endCombo()
        }
        ImGui.endChild()
    }
    ImGui.sameLine()
    if (ImGui.beginChild(
            "${id}_right",
            ImVec2(half, 0f),
            ImGuiChildFlags.AutoResizeY or ImGuiChildFlags.AlwaysAutoResize
        )
    ) {
        ImGui.beginDisabled(currentKey == null)
        ImGui.setNextItemWidth(-Float.MIN_VALUE)
        if (ImGui.beginListBox("${id}_value_list")) {
            this.value[currentKey]?.forEachIndexed { index, item ->
                var remove = false
                valueRow(
                    "${id}_${index}_value", this, item, ImGui.getTextLineHeight(), popup = {
                        remove = ImGui.menuItem(i18n("ui.mineconf.button.remove"))
                    }
                )
                removePopup("${id}_${index}_value_remove", remove) {
                    this.value = this.value.mapValues { (key, values) ->
                        if (key == currentKey) {
                            values.filterIndexed { filterIndex, _ -> filterIndex != index }
                        } else {
                            values
                        }
                    }
                }
                ImGui.separator()
            }
            ImGui.endListBox()
        }

        ImGui.setNextWindowSizeConstraints(ImVec2(0f, 0f), ImVec2(Float.MAX_VALUE, Float.MAX_VALUE))
        ImGui.setNextItemWidth(-Float.MIN_VALUE)
        if (ImGui.beginCombo("${id}_value_combo", "")) {
            val input by ImRemember.remember { ImString() }
            ImGui.setNextItemWidth(ImGui.getContentRegionAvail().x - ImGui.calcTextSize("Add").x * 1.5f)
            ImGui.inputTextWithHint("${id}_search", "", input)
            ImGui.sameLine()
            if (ImGui.button("Add $id")) {
                if (this.valueOptions?.contains(input.get()) != false) {
                    this.value =
                        ((this.value.filter { it.key != currentKey } + mapOf(
                            currentKey to (this.value[currentKey] ?: emptyList()) + valueConverter(input.get())
                        )) as Map<Any, Collection<Any>>)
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
                this.valueOptions?.filter { matchesSearch(it, input.get()) }?.forEach {
                    if (valueRow(it.toString(), this, it, ImGui.getTextLineHeight())) {
                        this.value =
                            ((this.value.filter { it.key != currentKey } + mapOf(
                                currentKey to (this.value[currentKey] ?: emptyList()) + valueConverter(it.toString())
                            )) as Map<Any, Collection<Any>>)
                        ImGui.closeCurrentPopup()
                    }
                }
                ImGui.endChild()
            }
            ImGui.endCombo()
        }
        ImGui.endDisabled()
        ImGui.endChild()
    }
}