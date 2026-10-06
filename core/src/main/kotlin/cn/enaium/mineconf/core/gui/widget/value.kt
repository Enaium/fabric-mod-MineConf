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

import cn.enaium.mineconf.core.conf.Conf
import cn.enaium.mineconf.core.gui.render.displayName
import cn.enaium.mineconf.core.gui.render.drawValue
import cn.enaium.mineconf.core.utility.i18n
import imgui.ImGui
import imgui.ImVec2
import imgui.flag.ImGuiSelectableFlags

/**
 * A row of a list holding one value of [conf], drawn by a screen extension of the conf that owns it
 * or as plain text. Only the extensions of that conf are used, so a row never shows something meant
 * for the value of another mod.
 *
 * The row is a selectable under [id], so clicking, the highlight and [popup] keep working whatever
 * ends up drawn in it. The selectable shows no label of its own, the content is drawn over it, so the
 * context popup has to be opened here while this row is still the last item ImGui knows about, and it
 * needs the very same [id] to anchor to it.
 *
 * @param id the name of the row, unique among the rows of the list it belongs to.
 * @param popup drawn inside the right click menu of the row, null when it has none.
 * @return true when the row was clicked.
 */
fun valueRow(
    id: String,
    conf: Conf<*>,
    value: Any,
    height: Float,
    selected: Boolean = false,
    popup: (() -> Unit)? = null
): Boolean {
    // The leading "##" keeps ImGui from drawing a label of its own, which would land on top of the
    // content drawn below.
    val label = "##$id"
    val clicked = ImGui.selectable(label, selected, ImGuiSelectableFlags.None, ImVec2(0f, height))
    val rect = ImGui.getItemRectMin()
    if (popup != null && ImGui.beginPopupContextItem(label)) {
        popup()
        ImGui.endPopup()
    }
    // A selectable indents its label by the frame padding and centers it in the row, so the content has
    // to start where the label would have started.
    val textHeight = ImGui.getTextLineHeight()
    ImGui.setCursorScreenPos(
        rect.x + ImGui.getStyle().framePadding.x,
        rect.y + (height - textHeight) * 0.5f
    )
    val text = value.toString()
    if (!drawValue(conf.owner?.extensions.orEmpty(), conf, value, height)) {
        ImGui.textUnformatted(text)
    }
    return clicked
}

/**
 * The popup that confirms dropping a value of a list, asked for by the Remove of the context popup of
 * a row. It asks the same way the reset of a conf does, so a click in a list never drops a value by
 * accident.
 *
 * The popup is opened here and not by the Remove itself, because a popup opened from inside the menu of
 * the row is closed together with that menu, which would leave the confirm unseen.
 *
 * @param id the name of the popup, unique among the popups of the list.
 * @param ask whether the Remove of the row was clicked.
 * @param remove drops the value.
 * @return true while the popup is open.
 */
fun removePopup(id: String, ask: Boolean, remove: () -> Unit): Boolean {
    if (ask) {
        ImGui.openPopup(id)
    }
    if (ImGui.beginPopup(id)) {
        ImGui.text(i18n("ui.mineconf.text.remove"))
        if (ImGui.button(i18n("ui.button.confirm"))) {
            remove()
            ImGui.closeCurrentPopup()
        }
        ImGui.endPopup()
    }
    return ImGui.isPopupOpen(id)
}