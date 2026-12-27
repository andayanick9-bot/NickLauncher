/*
 * Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.setting

import androidx.compose.ui.geometry.Offset
import com.movtery.layer_controller.utils.snap.SnapMode
import com.movtery.zalithlauncher.setting.enums.FpsDisplayMode
import com.movtery.zalithlauncher.ui.control.HotbarRule

object GameUiSettings : SettingsRegistry() {
    /**
     * 在游戏菜单悬浮窗上显示帧率
     */
    val showFPS = boolSetting("showFPS", true)

    /**
     * 游戏内帧率的展示模式
     */
    val fpsDisplayMode = enumSetting("fpsDisplayMode", FpsDisplayMode.NUMBER)

    /**
     * 在游戏菜单悬浮窗上显示内存
     */
    val showMemory = boolSetting("showMemory", false)

    /**
     * 在游戏画面上展示菜单悬浮窗
     */
    val showMenuBall = boolSetting("showMenuBall", true)

    /**
     * 游戏菜单悬浮窗位置
     */
    val menuBallPos = offsetSetting("menuBallPos", Offset.Zero)

    /**
     * 游戏菜单悬浮窗不透明度
     */
    val menuBallOpacity = intSetting("menuBallOpacity", 100, 20..100)

    /** Nick HUD widgets over the game, each draggable. */
    val hudCps = boolSetting("nickHudCps", false)
    val hudClock = boolSetting("nickHudClock", false)
    val hudSession = boolSetting("nickHudSession", false)
    val hudFps = boolSetting("nickHudFps", false)
    val hudMemory = boolSetting("nickHudMemory", false)
    val hudKeys = boolSetting("nickHudKeys", false)
    val hudGg = boolSetting("nickHudGg", false)
    val hudGgText = stringSetting("nickHudGgText", "gg")
    val hudFpsPos = offsetSetting("nickHudFpsPos", Offset(40f, 120f))
    val hudMemoryPos = offsetSetting("nickHudMemoryPos", Offset(40f, 500f))
    val hudKeysPos = offsetSetting("nickHudKeysPos", Offset(300f, 200f))
    val hudGgPos = offsetSetting("nickHudGgPos", Offset(600f, 80f))
    val hudOpacity = intSetting("nickHudOpacity", 45, 0..90)
    val hudScale = intSetting("nickHudScale", 100, 70..180)

    /** Nick in-game lyrics */
    val lyricsOn = boolSetting("nickLyricsOn", true)
    val lyricsOnline = boolSetting("nickLyricsOnline", false)
    val lyricsSize = intSetting("nickLyricsSize", 16, 10..36)
    val lyricsOpacity = intSetting("nickLyricsOpacity", 80, 20..100)
    val lyricsSpeed = intSetting("nickLyricsSpeed", 100, 0..300)
    val lyricsX = intSetting("nickLyricsX", 22, 0..100)
    val lyricsY = intSetting("nickLyricsY", 45, 5..90)
    val lyricsStyle = stringSetting("nickLyricsStyle", "WHITE")
    val lyricsWave = boolSetting("nickLyricsWave", true)
    val lyricsWorm = boolSetting("nickLyricsWorm", false)
    val lyricsGlow = boolSetting("nickLyricsGlow", false)
    val lyricsParticles = boolSetting("nickLyricsParticles", false)
    val lyricsRain = boolSetting("nickLyricsRain", false)
    val lyricsLightning = boolSetting("nickLyricsLightning", false)
    val hudCpsPos = offsetSetting("nickHudCpsPos", Offset(40f, 200f))
    val hudClockPos = offsetSetting("nickHudClockPos", Offset(40f, 300f))
    val hudSessionPos = offsetSetting("nickHudSessionPos", Offset(40f, 400f))

    /** Floating music mini player over the game. */
    val showMusicPlayer = boolSetting("nickShowMusicPlayer", true)

    /** Position of the music mini player, shared by the launcher and the game. */
    val musicPlayerPos = offsetSetting("nickMusicPlayerPos", Offset(160f, 5000f))

    /** Size of the floating FPS / menu ball, in percent. */
    val menuBallScale = intSetting("menuBallScale", 100, 60..200)

    /**
     * 快捷栏判定箱计算规则
     */
    val hotbarRule = enumSetting("hotbarRule", HotbarRule.Auto)

    /**
     * 快捷栏宽度百分比
     */
    val hotbarWidth = intSetting("hotbarWidth", 500, 0..1000)

    /**
     * 快捷栏高度百分比
     */
    val hotbarHeight = intSetting("hotbarHeight", 100, 0..1000)

    /**
     * 快捷栏双击与副手交换物品
     */
    val hotbarDoubleClick = boolSetting("hotbarDoubleClick", true)

    /**
     * 快捷栏长按丢弃所选物品
     */
    val hotbarLongClick = boolSetting("hotbarLongClick", true)

    /**
     * 快捷栏长按快捷栏触发延迟
     */
    val hotbarLongClickDelay = intSetting("hotbarLongClickDelay", 300, 100..1000)

    /**
     * 游戏内控制布局的整体不透明度
     */
    val controlsOpacity = intSetting("controlsOpacity", 100, 0..100)

    /**
     * 控制布局编辑器：是否开启控件吸附功能
     */
    val editorEnableWidgetSnap = boolSetting("editorEnableWidgetSnap", true)

    /**
     * 控制布局编辑器：是否在所有控件层范围内吸附
     */
    val editorSnapInAllLayers = boolSetting("editorSnapInAllLayers", false)

    /**
     * 控制布局编辑器：控件吸附模式
     */
    val editorWidgetSnapMode = enumSetting("editorWidgetSnapMode", SnapMode.FullScreen)
}
