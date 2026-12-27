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

package com.movtery.zalithlauncher.ui.screens.content.account

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberCoroutineScope
import com.movtery.zalithlauncher.game.account.isLocalAccount
import com.movtery.zalithlauncher.game.account.wardrobe.cape.AccountCapeStore
import com.movtery.zalithlauncher.path.PathManager
import com.movtery.zalithlauncher.utils.network.downloadFile
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.isMicrosoftAccount
import com.movtery.zalithlauncher.game.account.wardrobe.cape.capeLocalResByAlias
import com.movtery.zalithlauncher.game.download.addon.platform.Platform
import com.movtery.zalithlauncher.ui.components.ExpandableCard
import com.movtery.zalithlauncher.ui.components.LittleTextLabel
import com.movtery.zalithlauncher.viewmodel.WardrobeCapeViewModel

@Composable
fun WardrobeCapeContent(
    state: WardrobeCapeUiState,
    viewModel: WardrobeCapeViewModel,
    columnCount: Int,
    renderWidthPx: Int,
    contentPadding: PaddingValues,
    onOpenProjectPage: (projectId: String, platform: Platform) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    val context = LocalContext.current
    val capeRenderer = remember(context) { WardrobeThumbnailRenderer(context) }
    var capesExpanded by remember { mutableStateOf(true) }

    val capeRows = remember(state.capes, columnCount) { state.capes.chunked(columnCount) }
    val authRows = remember(state.authCapes, columnCount) { state.authCapes.chunked(columnCount) }
    var authExpanded by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = modifier,
        state = listState,
        contentPadding = contentPadding,
    ) {
        if (state.account?.isLocalAccount() == true) {
            item(key = "custom_cape_actions") {
                CustomCapeActions()
            }
        }

        if (capeRows.isNotEmpty()) {
            item(key = "microsoft_capes") {
                ExpandableCard(
                    title = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(text = stringResource(R.string.wardrobe_cape_library))

                            LittleTextLabel(
                                text = (state.capes.size - 1).toString(),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    },
                    expanded = capesExpanded,
                    onExpandedChange = { capesExpanded = it }
                ) {
                    WardrobeSlotGridRows(
                        rows = capeRows,
                        columnCount = columnCount
                    ) { slot ->
                        val selected = state.selectedCapeSlot?.id == slot.id
                        // 选中的不可应用槽位在卡片下方说明原因（仅微软披风适用“未拥有”说明）
                        val tooltipText = if (
                            selected && !slot.inUse && !slot.ownedByCurrent &&
                            slot.id != WARDROBE_EMPTY_CAPE_SLOT_ID &&
                            slot.serverName == null &&
                            state.account?.isMicrosoftAccount() == true
                        ) {
                            stringResource(R.string.wardrobe_cape_not_owned)
                        } else {
                            null
                        }
                        WardrobeCapeSlotCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.68f),
                            slot = slot,
                            selected = selected,
                            dimmed = !slot.inUse && !slot.ownedByCurrent &&
                                    slot.id != WARDROBE_EMPTY_CAPE_SLOT_ID &&
                                    state.account?.isMicrosoftAccount() == true,
                            renderer = capeRenderer,
                            renderWidthPx = renderWidthPx,
                            tooltipText = tooltipText,
                            onClick = { viewModel.selectCapeSlot(slot.id) }
                        )
                    }
                }
            }
        }

        if (authRows.isNotEmpty()) {
            item(key = "auth_capes") {
                ExpandableCard(
                    title = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(text = stringResource(R.string.wardrobe_auth_cape_library))

                            LittleTextLabel(
                                text = state.authCapes.size.toString(),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    },
                    expanded = authExpanded,
                    onExpandedChange = { authExpanded = it },
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    WardrobeSlotGridRows(
                        rows = authRows,
                        columnCount = columnCount
                    ) { slot ->
                        val selected = state.selectedCapeSlot?.id == slot.id
                        WardrobeCapeSlotCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.68f),
                            slot = slot,
                            selected = selected,
                            // 认证披风仅离线账号可绑定，微软账号查看时同样做半透明区分
                            dimmed = !slot.inUse && !slot.ownedByCurrent &&
                                    state.account?.isMicrosoftAccount() == true,
                            renderer = capeRenderer,
                            renderWidthPx = renderWidthPx,
                            tooltipText = null,
                            onClick = { viewModel.selectCapeSlot(slot.id) }
                        )
                    }
                }
            }
        }
    }

    if (state.hdWarning) {
        HDWarningDialog(
            dismissHdWarning = viewModel::dismissHdWarning,
            confirmHdWarning = viewModel::confirmHdWarning,
            onOpenProjectPage = onOpenProjectPage
        )
    }
}

@Composable
private fun CustomCapeActions() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showLink by remember { mutableStateOf(false) }
    var link by remember { mutableStateOf("") }

    fun save(alias: String, load: suspend () -> ByteArray) {
        scope.launch {
            val message = try {
                AccountCapeStore.importCustomCape(load(), alias)
                "Capa adicionada"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                "Não deu certo: use um PNG de capa (64x32)"
            }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            save("Minha capa") {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(modifier = Modifier.weight(1f), onClick = { picker.launch("image/png") }) {
            Text(text = "Importar capa")
        }
        Button(modifier = Modifier.weight(1f), onClick = { showLink = true }) {
            Text(text = "Baixar por link")
        }
    }

    if (showLink) {
        AlertDialog(
            onDismissRequest = { showLink = false },
            title = { Text(text = "Baixar capa") },
            text = {
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it },
                    singleLine = true,
                    label = { Text(text = "Link direto do PNG (https)") }
                )
            },
            confirmButton = {
                TextButton(
                    enabled = link.trim().startsWith("https://"),
                    onClick = {
                        showLink = false
                        val url = link.trim()
                        save("Capa baixada") {
                            withContext(Dispatchers.IO) {
                                val temp = File.createTempFile("custom-cape-", ".png", PathManager.DIR_CACHE)
                                try {
                                    downloadFile(url = url, outputFile = temp)
                                    temp.readBytes()
                                } finally {
                                    temp.delete()
                                }
                            }
                        }
                    }
                ) { Text(text = "Baixar") }
            },
            dismissButton = {
                TextButton(onClick = { showLink = false }) { Text(text = "Cancelar") }
            }
        )
    }
}

@Composable
private fun WardrobeCapeSlotCard(
    slot: WardrobeCapeSlot,
    selected: Boolean,
    dimmed: Boolean,
    renderer: WardrobeThumbnailRenderer,
    renderWidthPx: Int,
    tooltipText: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    WardrobeSlotCardScaffold(
        selected = selected,
        inUse = slot.inUse,
        tooltipText = tooltipText,
        onClick = onClick,
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .alpha(if (dimmed) 0.5f else 1f)
            ) {
                StaticPetModelView(
                    modifier = Modifier.fillMaxSize(),
                    spec = WardrobeThumbnailSpec.Cape(slot),
                    renderer = renderer,
                    renderWidthPx = renderWidthPx,
                    contentDescription = capeSlotDisplayName(slot)
                )

                if (slot.hd) {
                    LittleTextLabel(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                        text = "HD",
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                if (slot.inUse) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(20.dp),
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = CircleShape,
                    ) {
                        Icon(
                            modifier = Modifier
                                .padding(4.dp)
                                .size(16.dp),
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = null,
                        )
                    }
                }
            }
        }

        WardrobeSlotBanner(
            modifier = Modifier.align(Alignment.BottomCenter),
            text = slot.ownerName ?: capeSlotDisplayName(slot),
            subText = slot.serverName,
        )
    }
}

@Composable
private fun capeSlotDisplayName(slot: WardrobeCapeSlot): String {
    if (slot.id == WARDROBE_EMPTY_CAPE_SLOT_ID) return stringResource(R.string.cape_name_none)
    // 认证披风没有官方别名，展示名由属主与服务器名组成
    slot.ownerName?.let { owner ->
        return slot.serverName?.let { server -> "$owner · $server" } ?: owner
    }
    val name = capeLocalResByAlias(slot.alias)?.let { stringResource(it) } ?: slot.alias
    return name
}