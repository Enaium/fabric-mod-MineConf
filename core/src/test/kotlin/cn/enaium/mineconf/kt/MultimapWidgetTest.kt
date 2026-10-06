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
import cn.enaium.mineconf.core.conf.Conf
import cn.enaium.mineconf.core.conf.MultimapConf
import cn.enaium.mineconf.core.gui.render.ScreenExtension
import cn.enaium.mineconf.core.gui.widget.multimap
import cn.enaium.mineconf.core.utility.ImRemember
import imgui.ImGui
import imgui.ImVec2
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * The rows of the multimap are selectables that draw their own content, so a test cannot ask ImGui for
 * the rect of a row: a screen extension is drawn for every row and records the position the row draws
 * its content at, which is where a click lands too.
 *
 * @author Enaium
 */
class MultimapWidgetTest {

    /**
     * Where the rows of every drawn value are, in the order they are drawn.
     */
    private class RowProbe : ScreenExtension {
        val rows = mutableListOf<Pair<String, ImVec2>>()

        override fun render(conf: Conf<*>, value: Any, height: Float): Boolean {
            if (conf !is MultimapConf<*, *>) {
                return false
            }
            rows += value.toString() to ImVec2(ImGui.getCursorScreenPosX(), ImGui.getCursorScreenPosY() + height * 0.5f)
            return false
        }
    }

    private fun frame(conf: Conf<*>, after: () -> Unit = {}) {
        // The state a widget remembers belongs to the frame it is drawn in, so the frame is bracketed
        // the way the screen of MineConf brackets it.
        ImRemember.beginState()
        ImGui.newFrame()
        ImGui.setNextWindowSize(ImVec2(800f, 600f))
        ImGui.begin("test")
        (conf as MultimapConf<*, *>).multimap("multimap")
        ImGui.end()
        ImRemember.endState()
        ImGui.endFrame()
        ImGui.render()
        after()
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

    private class Config {
        val multimap = ConfBuilder.create()
            .id("multimap").name("Multimap").description("")
            .multimap<String, String>()
            .build(linkedMapOf("first key" to listOf("first value"), "second key" to listOf("second value")))
    }

    private fun setup(probe: RowProbe): MultimapConf<*, *> {
        val mineConf = MineConf("test", "Test", Config())
        mineConf.extensions = listOf(probe)
        return mineConf.getConf("multimap") as MultimapConf<*, *>
    }

    private fun createContext() {
        ImGui.createContext()
        val io = ImGui.getIO()
        io.iniFilename = null
        io.displaySize = ImVec2(1280f, 720f)
        io.fonts.addFontDefault()
        io.fonts.build()
    }

    @Test
    fun clickingAKeyRowSelectsTheKey() {
        val probe = RowProbe()
        createContext()
        try {
            val conf = setup(probe)
            repeat(6) { frame(conf) }

            val key = probe.rows.first { it.first == "first key" }.second
            probe.rows.clear()

            click(conf, key.x, key.y)

            assertTrue(
                probe.rows.any { it.first == "first value" },
                "the values of the key that was clicked are not drawn"
            )
            assertFalse(
                probe.rows.any { it.first == "second value" },
                "the values of another key are drawn"
            )
        } finally {
            ImGui.destroyContext()
        }
    }

    @Test
    fun removingAKeyWithThePopupOfItsRowAsksFirstAndDropsItOnTheConfirm() {
        val probe = RowProbe()
        createContext()
        try {
            val conf = setup(probe)
            repeat(6) { frame(conf) }

            val key = probe.rows.first { it.first == "first key" }.second

            // open the popup of the row with the right mouse button, it is opened at the mouse
            val io = ImGui.getIO()
            io.addMousePosEvent(key.x, key.y)
            io.addMouseButtonEvent(1, true)
            frame(conf)
            io.addMousePosEvent(key.x, key.y)
            io.addMouseButtonEvent(1, false)
            frame(conf)

            // the menu opens at the mouse, offset by ImGui, and its first item starts at the padding of
            // the menu
            val style = ImGui.getStyle()
            val removeX = key.x + 2f + style.framePaddingX + 2f
            val removeY = key.y + 2f + style.framePaddingY + ImGui.getFrameHeight() * 0.5f
            click(conf, removeX, removeY)

            // the Remove only asks, the key stays until the confirm is clicked
            assertTrue(conf.value.containsKey("first key"), "the key was dropped without asking")

            // the confirm opens where the Remove was clicked, its text comes first and the confirm button
            // under it
            click(
                conf,
                removeX + 1f + style.windowPaddingX + ImGui.getFrameHeight() * 0.5f,
                removeY + style.windowPaddingY + ImGui.getTextLineHeight() + style.itemSpacingY
                    + ImGui.getFrameHeight() * 0.5f
            )

            assertFalse(conf.value.containsKey("first key"), "the key of the row the popup was opened on is still there")
            assertTrue(conf.value.containsKey("second key"), "the other key was removed too")
        } finally {
            ImGui.destroyContext()
        }
    }

    @Test
    fun removingAValueAsksFirstAndDropsItOnTheConfirm() {
        val probe = RowProbe()
        createContext()
        try {
            val conf = setup(probe)
            repeat(6) { frame(conf) }

            val key = probe.rows.first { it.first == "first key" }.second
            probe.rows.clear()
            click(conf, key.x, key.y)

            val value = probe.rows.firstOrNull { it.first == "first value" }?.second
                ?: error("the values of the selected key are not drawn: ${'$'}{probe.rows}")

            val io = ImGui.getIO()
            io.addMousePosEvent(value.x, value.y)
            io.addMouseButtonEvent(1, true)
            frame(conf)
            io.addMousePosEvent(value.x, value.y)
            io.addMouseButtonEvent(1, false)
            frame(conf)

            val style = ImGui.getStyle()
            val removeX = value.x + 2f + style.framePaddingX + 2f
            val removeY = value.y + 2f + style.framePaddingY + ImGui.getFrameHeight() * 0.5f
            click(conf, removeX, removeY)

            assertTrue(
                conf.value["first key"]!!.isNotEmpty(),
                "the value was dropped without asking"
            )

            click(
                conf,
                removeX + 1f + style.windowPaddingX + ImGui.getFrameHeight() * 0.5f,
                removeY + style.windowPaddingY + ImGui.getTextLineHeight() + style.itemSpacingY
                    + ImGui.getFrameHeight() * 0.5f
            )

            assertTrue(
                conf.value["first key"]!!.isEmpty(),
                "the value of the row the popup was opened on is still there"
            )
            assertTrue(
                conf.value["second key"]!!.isNotEmpty(),
                "the value of another key was removed too"
            )
        } finally {
            ImGui.destroyContext()
        }
    }
}