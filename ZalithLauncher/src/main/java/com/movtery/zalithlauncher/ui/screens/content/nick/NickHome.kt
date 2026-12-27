package com.movtery.zalithlauncher.ui.screens.content.nick

import com.movtery.zalithlauncher.ui.theme.nick.NickThemes
import com.movtery.zalithlauncher.ui.theme.nick.NickThemeGallery
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import com.movtery.zalithlauncher.nickmusic.NickMusicDialog
import com.movtery.zalithlauncher.nickopt.NickOptimizerDialog
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.account.getAccountTypeName
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.ui.components.BackgroundCard
import com.movtery.zalithlauncher.ui.screens.NestedNavKey
import com.movtery.zalithlauncher.ui.screens.content.FirstLoginMenu
import com.movtery.zalithlauncher.ui.screens.content.elements.CommonVersionInfoLayout
import com.movtery.zalithlauncher.ui.screens.content.elements.PlayerFace
import com.movtery.zalithlauncher.ui.screens.content.elements.VersionIconImage
import com.movtery.zalithlauncher.viewmodel.ScreenBackStackViewModel

@Composable
fun NickHome(
    backStackViewModel: ScreenBackStackViewModel,
    onLaunchGame: (Version?) -> Unit,
    onShowCards: () -> Unit,
    modifier: Modifier = Modifier
) {
    val version by VersionsManager.currentVersion.collectAsStateWithLifecycle()
    val navigator = NickNavigator(backStackViewModel, version)
    var showMusic by rememberSaveable { mutableStateOf(false) }
    var showOptimizer by rememberSaveable { mutableStateOf(false) }
    var showThemes by rememberSaveable { mutableStateOf(false) }
    var showClient by rememberSaveable { mutableStateOf(false) }
    val theme = NickThemes.active

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val pageHeight = maxHeight
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            //hero side: brand on top, the way into the game at the bottom
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = pageHeight)
                    .padding(bottom = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    val shadow = Shadow(color = Color.Black.copy(alpha = 0.7f), blurRadius = 12f)
                    Text(
                        text = "NICK",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontWeight = FontWeight.Black, letterSpacing = 6.sp, shadow = shadow
                        ),
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = "L A U N C H E R",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold, shadow = shadow
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                    Text(
                        text = "${theme.emoji}  ${theme.tagline}",
                        style = MaterialTheme.typography.bodyMedium.copy(shadow = shadow),
                        color = Color.White,
                        maxLines = 1
                    )
                }

                Column(
                    modifier = Modifier.widthIn(max = 340.dp).padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NickVersionCard(version = version, openLibrary = navigator::library)
                    val installed = version?.isValid() == true
                    NickPlayButton(
                        installed = installed,
                        onClick = { if (installed) onLaunchGame(null) else navigator.downloads() }
                    )
                }
            }

            //side panel: who is playing and where to go
            Column(
                modifier = Modifier
                    .width(232.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NickProfileCard(
                    onClick = {
                        backStackViewModel.mainScreen.navigateTo(
                            screenKey = NestedNavKey.AccountManager(FirstLoginMenu.NONE),
                            useClassEquality = true
                        )
                    }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NickTile(R.drawable.ic_dashboard_outlined, R.string.nick_nav_versions, navigator::library)
                    NickTile(R.drawable.ic_extension_outlined, R.string.nick_nav_mods, navigator::mods)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NickTile(R.drawable.ic_music_note, R.string.nick_nav_music) { showMusic = true }
                    NickTile(R.drawable.ic_format_paint_outlined, R.string.nick_nav_themes) { showThemes = true }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NickTile(R.drawable.ic_extension_outlined, R.string.nick_nav_client) { showClient = true }
                    NickTile(R.drawable.ic_dashboard_outlined, R.string.nick_nav_optimizer) { showOptimizer = true }
                }
                TextButton(modifier = Modifier.align(Alignment.End), onClick = onShowCards) {
                    Text(stringResource(R.string.nick_classic), color = Color.White)
                }
            }
        }
    }

    if (showMusic) {
        NickMusicDialog(onDismiss = { showMusic = false })
    }
    if (showOptimizer) {
        NickOptimizerDialog(version = version, onDismiss = { showOptimizer = false })
    }
    if (showThemes) {
        NickThemeGallery(onDismiss = { showThemes = false })
    }
    if (showClient) {
        NickClientDialog(
            onOpenMod = { projectId ->
                showClient = false
                navigator.modrinthMod(projectId)
            },
            onDismiss = { showClient = false }
        )
    }
}

@Composable
private fun NickPlayButton(installed: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "nickPlayScale")
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            //graphicsLayer only redraws, the page is not laid out again
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        interactionSource = interaction,
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.primary,
        contentColor = colors.onPrimary,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.background(
                Brush.horizontalGradient(listOf(colors.primary, lerp(colors.primary, colors.secondary, 0.7f)))
            ),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (installed) {
                Icon(
                    modifier = Modifier.size(36.dp),
                    painter = painterResource(R.drawable.ic_play_arrow_filled),
                    contentDescription = null
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = stringResource(if (installed) R.string.nick_play_now else R.string.nick_install),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            )
        }
    }
}

@Composable
private fun RowScope.NickTile(icon: Int, label: Int, onClick: () -> Unit) {
    BackgroundCard(
        modifier = Modifier.weight(1f),
        shape = MaterialTheme.shapes.extraLarge,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                modifier = Modifier.size(28.dp),
                painter = painterResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(label),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun NickProfileCard(onClick: () -> Unit) {
    val account0 by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
    val account = account0

    BackgroundCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (account != null) {
                PlayerFace(account = account, avatarSize = 44.dp)
            } else {
                Icon(
                    modifier = Modifier.size(32.dp),
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null
                )
            }
            Column {
                Text(
                    text = account?.username ?: stringResource(R.string.account_add_new_account),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1
                )
                if (account != null) {
                    Text(
                        text = getAccountTypeName(account),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun NickVersionCard(
    version: Version?,
    openLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val versions by VersionsManager.versions.collectAsStateWithLifecycle()
    var expanded by remember { mutableStateOf(false) }

    BackgroundCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        onClick = { if (versions.isEmpty()) openLibrary() else expanded = true }
    ) {
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                VersionIconImage(version = version, modifier = Modifier.size(40.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = version?.getVersionName()
                            ?: stringResource(R.string.versions_manage_no_versions),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1
                    )
                    val summary = remember(version) {
                        version?.takeIf { it.isValid() }?.getVersionSummary()
                    }
                    val installed = version?.isValid() == true
                    val status = stringResource(
                        if (installed) R.string.nick_installed else R.string.nick_not_installed
                    )
                    Text(
                        text = if (summary != null) "\u25CF $status  \u00B7  $summary" else "\u25CF $status",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (installed) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_drop_down_rounded),
                    contentDescription = null
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                versions.forEach { item ->
                    DropdownMenuItem(
                        text = { CommonVersionInfoLayout(version = item, iconSize = 28.dp) },
                        onClick = {
                            VersionsManager.saveVersion(item)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
