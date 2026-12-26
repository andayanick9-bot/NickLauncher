package com.movtery.zalithlauncher.ui.screens.content.nick

import com.movtery.zalithlauncher.game.download.addon.platform.PlatformClasses
import com.movtery.zalithlauncher.game.download.addon.platform.Platform
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.ui.screens.NestedNavKey
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.content.navigateToDownload
import com.movtery.zalithlauncher.viewmodel.ScreenBackStackViewModel
import kotlin.reflect.KClass

/** Jumps between top level destinations without stacking them on each other. */
class NickNavigator(
    private val model: ScreenBackStackViewModel,
    private val version: Version?
) {
    private val versionScreens: List<KClass<*>> = listOf(
        NestedNavKey.VersionSettings::class,
        NestedNavKey.VersionExport::class,
        NormalNavKey.VersionsManager::class
    )

    private fun leaveVersionScreens() {
        model.mainScreen.backStack.removeIf { it::class in versionScreens }
    }

    fun home() = model.mainScreen.clearWith(NormalNavKey.LauncherMain)

    fun library() {
        leaveVersionScreens()
        model.mainScreen.removeAndNavigateTo(model.clearBeforeNavKeys, NormalNavKey.VersionsManager)
    }

    /** Opens a manager for the selected version, or the library when nothing is installed. */
    private fun manage(screen: NormalNavKey.Versions) {
        val selected = version ?: return library()
        leaveVersionScreens()
        val key = NestedNavKey.VersionSettings(selected)
        key.backStack.add(screen)
        model.mainScreen.removeAndNavigateTo(model.clearBeforeNavKeys, key)
    }

    fun mods() = manage(NormalNavKey.Versions.ModsManager)
    fun resourcePacks() = manage(NormalNavKey.Versions.ResourcePackManager)
    fun shaders() = manage(NormalNavKey.Versions.ShadersManager)

    fun modpacks() {
        leaveVersionScreens()
        model.navigateToDownload(model.downloadModPackScreen)
    }

    fun downloads() {
        leaveVersionScreens()
        model.navigateToDownload()
    }

    fun settings() {
        leaveVersionScreens()
        model.mainScreen.removeAndNavigateTo(model.clearBeforeNavKeys, model.settingsScreen)
    }

    fun background() {
        model.settingsScreen.clearWith(NormalNavKey.Settings.Launcher)
        settings()
    }

    /** Opens a mod's download page, where the user picks a version and installs it. */
    fun modrinthMod(projectId: String) {
        leaveVersionScreens()
        model.mainScreen.removeAndNavigateTo(
            NestedNavKey.AddonInfo::class,
            NestedNavKey.AddonInfo(Platform.MODRINTH, projectId, PlatformClasses.MOD)
        )
    }

    fun controls() {
        model.settingsScreen.clearWith(NormalNavKey.Settings.ControlManager)
        settings()
    }
}
