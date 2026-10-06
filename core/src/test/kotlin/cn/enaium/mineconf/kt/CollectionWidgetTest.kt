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

package cn.enaium.mineconf.kt

import cn.enaium.mineconf.core.ConfBuilder
import cn.enaium.mineconf.core.MineConf
import cn.enaium.mineconf.core.conf.CollectionConf
import cn.enaium.mineconf.core.conf.Conf
import cn.enaium.mineconf.core.gui.render.ScreenExtension
import cn.enaium.mineconf.core.gui.widget.collection
import cn.enaium.mineconf.core.utility.ImRemember
import imgui.ImGui
import imgui.ImVec2
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * The Remove of a value of a list asks before it drops the value, the same way the reset of a conf
 * asks, so a click in a list never drops a value by accident.
 *
 * The rows of the list are selectables that draw their own content, so a test cannot ask ImGui for the
 * rect of a row: a screen extension is drawn for every row and records the position the row draws its
 * content at, which is where a click lands too.
 *
 * @author Enaium
 */
class CollectionWidgetTest {

    /** Where the rows of every drawn value are, in the order they are drawn. */
    private class RowProbe : ScreenExtension {
        val rows = mutableListOf<Pair<String, ImVec2>>()

        override fun render(conf: Conf<*>, value: Any, height: Float): Boolean {
            if (conf !is CollectionConf<*>) {
                return false
            }
            rows += value.toString() to ImVec2(ImGui.getCursorScreenPosX(), ImGui.getCursorScreenPosY() + height * 0.5f)
            return false
        }
    }

    private class Config {
        val collection: CollectionConf<String> = ConfBuilder.create()
            .id("collection").name("Collection").description("")
            .collection<String>()
            .build(mutableListOf("first value", "second value"))
    }

    private fun createContext() {
        ImGui.createContext()
        val io = ImGui.getIO()
        io.iniFilename = null
        io.displaySize = ImVec2(1280f, 720f)
        io.fonts.addFontDefault()
        io.fonts.build()
    }

    private fun frame(conf: Conf<*>) {
        // The state a widget remembers belongs to the frame it is drawn in, so the frame is bracketed
        // the way the screen of MineConf brackets it.
        ImRemember.beginState()
        ImGui.newFrame()
        ImGui.setNextWindowSize(ImVec2(800f, 600f))
        ImGui.begin("test")
        (conf as CollectionConf<*>).collection("collection")
        ImGui.end()
        ImRemember.endState()
        ImGui.endFrame()
        ImGui.render()
    }

    private fun click(conf: Conf<*>, x: Float, y: Float) {
        val io = ImGui.getIO()
        io.addMousePosEvent(x, y)
        frame(conf)
        io.addMousePosEvent(x, y)
        io.addMouseButtonEvent(0, true)
        frame(conf)
        io.addMousePosEvent(x, y)
        io.addMouseButtonEvent(0, false)
        frame(conf)
    }

    @Test
    fun removingAValueAsksFirstAndDropsItOnTheConfirm() {
        val probe = RowProbe()
        createContext()
        try {
            val mineConf = MineConf("test", "Test", Config())
            mineConf.extensions = listOf(probe)
            val conf = mineConf.getConf("collection")!!
            repeat(6) { frame(conf) }

            val row = probe.rows.first { it.first == "first value" }.second

            // open the menu of the row with the right mouse button, it is opened at the mouse
            val io = ImGui.getIO()
            io.addMousePosEvent(row.x, row.y)
            io.addMouseButtonEvent(1, true)
            frame(conf)
            io.addMousePosEvent(row.x, row.y)
            io.addMouseButtonEvent(1, false)
            frame(conf)

            // the menu opens at the mouse, offset by ImGui, and its first item starts at the padding of
            // the menu
            val style = ImGui.getStyle()
            val removeX = row.x + 2f + style.framePaddingX + 2f
            val removeY = row.y + 2f + style.framePaddingY + ImGui.getFrameHeight() * 0.5f
            click(conf, removeX, removeY)

            // the Remove only asks, the value stays until the confirm is clicked
            assertEquals(
                listOf("first value", "second value"), (conf as CollectionConf<*>).value.toList(),
                "the value was dropped without asking"
            )

            // the confirm opens where the Remove was clicked, its text comes first and the confirm button
            // under it
            click(
                conf,
                removeX + 1f + style.windowPaddingX + ImGui.getFrameHeight() * 0.5f,
                removeY + style.windowPaddingY + ImGui.getTextLineHeight() + style.itemSpacingY
                    + ImGui.getFrameHeight() * 0.5f
            )

            assertEquals(
                listOf("second value"), conf.value.toList(),
                "the value of the row the popup was opened on is still there"
            )
        } finally {
            ImGui.destroyContext()
        }
    }
}
