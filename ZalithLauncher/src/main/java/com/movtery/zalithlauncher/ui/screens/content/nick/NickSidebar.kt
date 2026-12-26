package com.movtery.zalithlauncher.ui.screens.content.nick

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.ui.components.BackgroundCard
import com.movtery.zalithlauncher.ui.screens.NestedNavKey
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.viewmodel.ScreenBackStackViewModel

/** Main navigation. Shows labels on the home screen when there is room, icons elsewhere. */
@Composable
fun NickSidebar(
    screenBackStackModel: ScreenBackStackViewModel,
    modifier: Modifier = Modifier
) {
    val version by VersionsManager.currentVersion.collectAsStateWithLifecycle()
    val navigator = NickNavigator(screenBackStackModel, version)

    val key = screenBackStackModel.mainScreen.currentKey
    val onHome = key == null || key is NormalNavKey.LauncherMain
    val manager = (key as? NestedNavKey.VersionSettings)?.currentKey
    val download = (key as? NestedNavKey.Download)?.currentKey
    val setting = (key as? NestedNavKey.Settings)?.currentKey

    val expanded = onHome && LocalConfiguration.current.screenWidthDp >= 720
    val width by animateDpAsState(if (expanded) 156.dp else 56.dp, label = "nickSidebarWidth")

    BackgroundCard(
        modifier = modifier
            .padding(start = 8.dp, top = 4.dp, bottom = 8.dp)
            .width(width)
            .fillMaxHeight(),
        shape = MaterialTheme.shapes.large
    ) {
        BoxWithConstraints {
            //share the height between the nine entries; scroll only on very short screens
            val itemHeight = ((maxHeight - 24.dp) / 9).coerceIn(30.dp, 44.dp)
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                NickNavItem(R.drawable.ic_home_filled, R.string.nick_nav_home, onHome, expanded, itemHeight, navigator::home)
                NickNavItem(
                    R.drawable.ic_dashboard_outlined, R.string.nick_nav_library,
                    key is NormalNavKey.VersionsManager, expanded, itemHeight, navigator::library
                )
                NickNavItem(
                    R.drawable.ic_extension_outlined, R.string.nick_nav_mods,
                    manager is NormalNavKey.Versions.ModsManager, expanded, itemHeight, navigator::mods
                )
                NickNavItem(
                    R.drawable.ic_package_2_outlined, R.string.nick_nav_modpacks,
                    download is NestedNavKey.DownloadModPack, expanded, itemHeight, navigator::modpacks
                )
                NickNavItem(
                    R.drawable.ic_format_paint_outlined, R.string.nick_nav_resource_packs,
                    manager is NormalNavKey.Versions.ResourcePackManager, expanded, itemHeight, navigator::resourcePacks
                )
                NickNavItem(
                    R.drawable.ic_lightbulb, R.string.nick_nav_shaders,
                    manager is NormalNavKey.Versions.ShadersManager, expanded, itemHeight, navigator::shaders
                )
                NickNavItem(
                    R.drawable.ic_videogame_asset_outlined, R.string.nick_nav_controls,
                    setting is NormalNavKey.Settings.ControlManager, expanded, itemHeight, navigator::controls
                )
                NickNavItem(
                    R.drawable.ic_download_2_filled, R.string.nick_nav_downloads,
                    key is NestedNavKey.Download && download !is NestedNavKey.DownloadModPack,
                    expanded, itemHeight, navigator::downloads
                )
                NickNavItem(
                    R.drawable.ic_settings_filled, R.string.nick_nav_settings,
                    key is NestedNavKey.Settings && setting !is NormalNavKey.Settings.ControlManager,
                    expanded, itemHeight, navigator::settings
                )
            }
        }
    }
}

@Composable
private fun NickNavItem(
    icon: Int,
    label: Int,
    selected: Boolean,
    expanded: Boolean,
    height: Dp,
    onClick: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val container by animateColorAsState(
        if (selected) accent.copy(alpha = 0.18f) else Color.Transparent,
        label = "nickNavContainer"
    )
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(height),
        shape = MaterialTheme.shapes.medium,
        color = container,
        contentColor = if (selected) accent else MaterialTheme.colorScheme.onSurface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                modifier = Modifier.size(20.dp),
                painter = painterResource(icon),
                contentDescription = stringResource(label)
            )
            if (expanded) {
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(label),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1
                )
            }
        }
    }
}
