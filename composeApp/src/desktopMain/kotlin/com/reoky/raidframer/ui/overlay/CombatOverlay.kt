package com.reoky.raidframer.ui.overlay

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.reoky.raidframer.AppGlobals
import com.reoky.raidframer.core.helpers.copyImageToClipboard
import com.reoky.raidframer.core.helpers.FontsHelper
import com.reoky.raidframer.core.helpers.togglePlayerCard
import com.reoky.raidframer.core.interactor.CombatLogInteractor
import com.reoky.raidframer.core.interactor.PlayerCacheInteractor
import com.reoky.raidframer.ui.OverlayType
import com.reoky.raidframer.ui.OverlayHoverState
import com.reoky.raidframer.core.helpers.RFColors
import com.reoky.raidframer.ui.WindowManager
import com.reoky.raidframer.ui.capture.GameSnippingService
import com.reoky.raidframer.ui.capture.PocketWindowCaptureCoordinator
import com.reoky.raidframer.ui.capture.ScreenshotPreviewCoordinator
import com.reoky.raidframer.ui.component.titleBarCaptureActions
import com.reoky.raidframer.core.model.CombatRankingCategory
import com.reoky.raidframer.core.model.PlayerCard
import com.reoky.raidframer.core.helpers.humanReadableAbbreviation
import com.reoky.raidframer.core.helpers.toHumanDuration
import com.reoky.raidframer.core.helpers.UpdateHelper
import org.jetbrains.compose.resources.stringResource
import com.reoky.raidframer.ui.component.PlayerRankingRow
import com.reoky.raidframer.ui.component.TitleBarComponent
import com.reoky.raidframer.ui.component.graphs.GraphMetricType
import com.reoky.raidframer.core.config.RFConfig
import com.reoky.raidframer.quitAfterSessionStop
import com.reoky.raidframer.ui.dialog.updateDialog
import com.reoky.raidframer.ui.export.ImageExportInteractor
import com.reoky.raidframer.ui.dialog.RFDialog
import raid_framer_desktop.composeapp.generated.resources.general_cancel
import kotlinx.coroutines.flow.first
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Surface
import androidx.compose.ui.window.Popup
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.unit.IntOffset
import com.reoky.raidframer.core.interactor.Log
import org.jetbrains.skiko.SkikoProperties.renderApi
import raid_framer_desktop.composeapp.generated.resources.Res
import raid_framer_desktop.composeapp.generated.resources.combat_column_pvp_damage
import raid_framer_desktop.composeapp.generated.resources.combat_column_pvp_heals
import raid_framer_desktop.composeapp.generated.resources.combat_column_pvp_cc
import raid_framer_desktop.composeapp.generated.resources.combat_column_pve_damage
import raid_framer_desktop.composeapp.generated.resources.combat_column_pve_heals
import raid_framer_desktop.composeapp.generated.resources.combat_column_pve_cc
import raid_framer_desktop.composeapp.generated.resources.combat_no_columns_message
import raid_framer_desktop.composeapp.generated.resources.combat_open_settings
import raid_framer_desktop.composeapp.generated.resources.combat_press_plus_to_record
import raid_framer_desktop.composeapp.generated.resources.settings_combat_overlay_title
import raid_framer_desktop.composeapp.generated.resources.combat_stop_and_save
import raid_framer_desktop.composeapp.generated.resources.combat_abort_and_discard
import raid_framer_desktop.composeapp.generated.resources.combat_save_and_exit_tooltip
import raid_framer_desktop.composeapp.generated.resources.combat_export_saving_session
import raid_framer_desktop.composeapp.generated.resources.combat_export_saving_language
import raid_framer_desktop.composeapp.generated.resources.battle_graph_summary
import raid_framer_desktop.composeapp.generated.resources.combat_companion_disabled
import raid_framer_desktop.composeapp.generated.resources.combat_companion_disabled_hint
import raid_framer_desktop.composeapp.generated.resources.combat_ranking_disabled
import raid_framer_desktop.composeapp.generated.resources.combat_ranking_disabled_hint
import raid_framer_desktop.composeapp.generated.resources.tray_save_session
import raid_framer_desktop.composeapp.generated.resources.tray_abort_session
import raid_framer_desktop.composeapp.generated.resources.tray_new_session
import raid_framer_desktop.composeapp.generated.resources.tray_dragon_breaths
import raid_framer_desktop.composeapp.generated.resources.tray_raid_management
import raid_framer_desktop.composeapp.generated.resources.tray_battle_graph
import raid_framer_desktop.composeapp.generated.resources.tray_pocket_journal
import raid_framer_desktop.composeapp.generated.resources.tray_player_browser
import raid_framer_desktop.composeapp.generated.resources.tray_session_history
import raid_framer_desktop.composeapp.generated.resources.tray_help
import raid_framer_desktop.composeapp.generated.resources.tray_take_screenshot
import raid_framer_desktop.composeapp.generated.resources.app_tray_reset_positions
import raid_framer_desktop.composeapp.generated.resources.general_settings
import raid_framer_desktop.composeapp.generated.resources.general_exit
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_title
import raid_framer_desktop.composeapp.generated.resources.settings_skill_breakdown_close_prompt
import raid_framer_desktop.composeapp.generated.resources.settings_skill_breakdown_wait
import raid_framer_desktop.composeapp.generated.resources.settings_skill_breakdown_waiting
import raid_framer_desktop.composeapp.generated.resources.tray_copy_screenshot_to_clipboard

@Preview
@Composable
fun PreviewCombatOverlay() {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black)
  ) {
    CombatOverlay()
  }
}

@Composable
fun CombatOverlay(wm: WindowManager? = null, window: ComposeWindow? = null) {

  val scope = rememberCoroutineScope()
  val exportProgress by ImageExportInteractor.progress.collectAsState()
  var showCloseDuringExportDialog by remember { mutableStateOf(false) }
  val requestClose: () -> Unit = {
    if (ImageExportInteractor.skillBreakdownExporting.value || CombatLogInteractor.isRecording.value || CombatLogInteractor.isExporting) {
      showCloseDuringExportDialog = true
    } else {
      scope.launch { quitAfterSessionStop() }
      Unit
    }
  }

  LaunchedEffect(Unit) {
    Log.debug("CombatOverlay", "Actual Skiko render API: ${renderApi.name}")
  }

  // Update dialog — shown once on startup if an update is available
  val shouldShowUpdateDialog = remember { mutableStateOf(false) }
  val pendingUpdate by UpdateHelper.pendingUpdate.collectAsState()
  LaunchedEffect(pendingUpdate) {
    if (pendingUpdate != null && !shouldShowUpdateDialog.value) {
      shouldShowUpdateDialog.value = true
    }
  }
  updateDialog(
    shouldShowUpdateDialog = shouldShowUpdateDialog,
    updateInfo = pendingUpdate,
    onDownloadAndInstall = {
      UpdateHelper.shouldScrollToUpdate = true
      wm?.openWindow(OverlayType.SETTINGS)
    }
  )

  // Collect the sorted lists from the PlayerCacheInteractor
  val sortedDamage by PlayerCacheInteractor.topDamage.collectAsState()
  val sortedHeals by PlayerCacheInteractor.topHeals.collectAsState()
  val sortedCC by PlayerCacheInteractor.topCC.collectAsState()

  // config state for showing/hiding columns
  val config by RFConfig.state.collectAsState()

  val customCategories = remember { mutableStateListOf<Pair<CombatRankingCategory, StateFlow<List<PlayerCard>>>>() }
  LaunchedEffect(config.combatCustomCategory1, config.combatCustomCategory2, config.combatCustomCategory3) {
    customCategories.clear()
    listOf(
      config.combatCustomCategory1,
      config.combatCustomCategory2,
      config.combatCustomCategory3
    ).forEach { categoryName ->
      if (categoryName.isNotBlank()) {
        CombatRankingCategory.fromString(categoryName)?.let { category ->
          customCategories.add(category to PlayerCacheInteractor.getRankingFlow(category))
        }
      }
    }
  }

  val customListStates = remember { mutableStateMapOf<String, LazyListState>() }
  LaunchedEffect(config.combatCustomCategory1, config.combatCustomCategory2, config.combatCustomCategory3) {
    val neededKeys = customCategories.map { it.first.name }.toSet()
    val existingKeys = customListStates.keys.toSet()
    (existingKeys - neededKeys).forEach { key -> customListStates.remove(key) }
    (neededKeys - existingKeys).forEach { key -> customListStates[key] = LazyListState() }
  }

  var isCustomStickyMap by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
  customCategories.forEach { (category, flow) ->
    val listState = customListStates[category.name] ?: return@forEach
    val categoryName = category.name
    LaunchedEffect(categoryName) {
      snapshotFlow { listState.isScrollInProgress to listState.firstVisibleItemIndex }
        .collect { (isScrolling, index) ->
          isCustomStickyMap = isCustomStickyMap + (categoryName to if (isScrolling) false else (index == 0 && listState.firstVisibleItemScrollOffset == 0))
        }
    }
    LaunchedEffect(categoryName) {
      if (isCustomStickyMap[categoryName] != false) listState.scrollToItem(0)
    }
  }

  // the animation for red flashing text
  val flashingColorState = rememberInfiniteTransition().animateColor(
    initialValue = Color.White,
    targetValue = Color.Red,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1000, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse
    )
  )

  val damageListState = rememberLazyListState()
  val healsListState = rememberLazyListState()
  val ccListState = rememberLazyListState()

  // Stop/abort popup state
  var showStopPopup by remember { mutableStateOf(false) }
  val stopPopupInteractionSource = remember { MutableInteractionSource() }
  val isStopPopupHovered by stopPopupInteractionSource.collectIsHoveredAsState()

  // Menu popup state (full system tray menu)
  var showMenuPopup by remember { mutableStateOf(false) }
  val menuPopupInteractionSource = remember { MutableInteractionSource() }
  val isMenuPopupHovered by menuPopupInteractionSource.collectIsHoveredAsState()

  val damageColumnText = stringResource(
    if (config.allowPVEDamage) Res.string.combat_column_pve_damage else Res.string.combat_column_pvp_damage
  )
  val healsColumnText = stringResource(
    if (config.allowPVEDamage) Res.string.combat_column_pve_heals else Res.string.combat_column_pvp_heals
  )
  val ccColumnText = stringResource(
    if (config.allowPVEDamage) Res.string.combat_column_pve_cc else Res.string.combat_column_pvp_cc
  )

  val anyColumnVisibleGlobal by remember { derivedStateOf {
    config.combatShowDamageColumn || config.combatShowHealsColumn || config.combatShowCCColumn || customCategories.isNotEmpty()
  } }

  // --- Controls fade logic ---
  // Use hoverable + collectIsHoveredAsState so no experimental API is needed
  val overlayInteractionSource = remember { MutableInteractionSource() }
  val isOverlayHovered by overlayInteractionSource.collectIsHoveredAsState()

  // Shared hover state — triggers when ANY overlay is hovered
  val isAnyOverlayHovered by OverlayHoverState.isAnyOverlayHovered.collectAsState()

  // Dismiss stop popup when cursor leaves both the overlay and the popup
  LaunchedEffect(isOverlayHovered, isStopPopupHovered) {
    if (!isOverlayHovered && !isStopPopupHovered && showStopPopup) {
      showStopPopup = false
    }
  }

  // Dismiss menu popup when cursor leaves both the overlay and the popup
  LaunchedEffect(isOverlayHovered, isMenuPopupHovered) {
    if (!isOverlayHovered && !isMenuPopupHovered && showMenuPopup) {
      showMenuPopup = false
    }
  }

  val controlsAlpha by animateFloatAsState(
    targetValue = if (!config.combatControlsFadeEnabled || isOverlayHovered || isAnyOverlayHovered) 1f else 0f,
    animationSpec = tween(durationMillis = 500)
  )
  // Animate the title padding to match the icon row width (3 × 32dp = 96dp) so titles
  // expand into the space the icons occupied as they fade out.
  val controlsPaddingFloat by animateFloatAsState(
    targetValue = if (!config.combatControlsFadeEnabled || isOverlayHovered || isAnyOverlayHovered) 96f else 0f,
    animationSpec = tween(durationMillis = 500)
  )

  // --- Sticky Scroll Logic ---
  var isDamageSticky by remember { mutableStateOf(true) }
  LaunchedEffect(damageListState) {
    snapshotFlow { damageListState.isScrollInProgress to damageListState.firstVisibleItemIndex }
      .collect { (isScrolling, index) ->
        if (isScrolling) {
          isDamageSticky = (index == 0)
        } else {
          if (index == 0 && damageListState.firstVisibleItemScrollOffset == 0) isDamageSticky = true
        }
      }
  }
  LaunchedEffect(sortedDamage) { if (isDamageSticky) damageListState.scrollToItem(0) }

  var isHealsSticky by remember { mutableStateOf(true) }
  LaunchedEffect(healsListState) {
    snapshotFlow { healsListState.isScrollInProgress to healsListState.firstVisibleItemIndex }
      .collect { (isScrolling, index) ->
        if (isScrolling) {
          isHealsSticky = (index == 0)
        } else {
          if (index == 0 && healsListState.firstVisibleItemScrollOffset == 0) isHealsSticky = true
        }
      }
  }
  LaunchedEffect(sortedHeals) { if (isHealsSticky) healsListState.scrollToItem(0) }

  var isCCSticky by remember { mutableStateOf(true) }
  LaunchedEffect(ccListState) {
    snapshotFlow { ccListState.isScrollInProgress to ccListState.firstVisibleItemIndex }
      .collect { (isScrolling, index) ->
        if (isScrolling) {
          isCCSticky = (index == 0)
        } else {
          if (index == 0 && ccListState.firstVisibleItemScrollOffset == 0) isCCSticky = true
        }
      }
  }
  LaunchedEffect(sortedCC) { if (isCCSticky) ccListState.scrollToItem(0) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .hoverable(interactionSource = overlayInteractionSource)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .then(if (exportProgress.isExporting) Modifier.alpha(0f) else Modifier)
    ) {
      // In tool-tip mode, add a title-bar (like settings) whose ✕ performs the same save & exit.
      if (config.combatOverlayAsTooltipEnabled) {
        TitleBarComponent(
          title = stringResource(Res.string.settings_combat_overlay_title),
          onClose = requestClose,
          captureActions = if (window != null && wm != null) titleBarCaptureActions(
            window, wm, stringResource(Res.string.settings_combat_overlay_title)
          ) else null
        )
      }

      if (anyColumnVisibleGlobal) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 32.dp)
            .padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 0.dp)
            .zIndex(1f)
        ) {
          // center titles — full width, padded to avoid icons when visible
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = controlsPaddingFloat.dp)
              .align(Alignment.Center),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
          ) {
            if (config.combatShowDamageColumn) {
              Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) { Text(text = damageColumnText, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            if (config.combatShowHealsColumn) {
              Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) { Text(text = healsColumnText, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            if (config.combatShowCCColumn) {
              Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) { Text(text = ccColumnText, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            customCategories.forEach { (category, _) ->
              Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                  Text(text = category.icon, color = Color.White, fontFamily = FontsHelper.faSolid(), fontSize = 13.sp)
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(text = stringResource(category.displayNameRes), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(text = category.icon, color = Color.White, fontFamily = FontsHelper.faSolid(), fontSize = 13.sp)
                }
              }
            }
          }

          // left icons — overlaid at start edge, never affects title layout
          Row(modifier = Modifier.align(Alignment.CenterStart).alpha(controlsAlpha), verticalAlignment = Alignment.CenterVertically) {
            Box {
              val closeInteractionSource = remember { MutableInteractionSource() }
              val isCloseHovered by closeInteractionSource.collectIsHoveredAsState()
              IconButton(onClick = requestClose, modifier = Modifier.size(32.dp)) {
                Text(text = "\uf00d", fontFamily = FontsHelper.faSolid(), fontSize = 16.sp, color = if (isCloseHovered) Color.Red else Color.White, modifier = Modifier.hoverable(interactionSource = closeInteractionSource))
              }
              if (isCloseHovered) {
                Popup(alignment = Alignment.TopCenter, offset = IntOffset(0, 36)) {
                  Surface(
                    shape = RoundedCornerShape(4.dp),
                    elevation = 4.dp,
                    color = Color.Black.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, Color.Gray)
                  ) {
                    Text(
                      text = stringResource(Res.string.combat_save_and_exit_tooltip),
                      color = Color.White,
                      modifier = Modifier.padding(4.dp),
                      fontSize = 10.sp
                    )
                  }
                }
              }
            }
            IconButton(onClick = { wm?.openWindow(OverlayType.POCKET_JOURNAL) }, modifier = Modifier.size(32.dp)) {
              val journalInteractionSource = remember { MutableInteractionSource() }
              Text(text = "\uf02d", fontFamily = FontsHelper.faSolid(), fontSize = 13.sp, color = if (journalInteractionSource.collectIsHoveredAsState().value) Color.Red else Color.White, modifier = Modifier.hoverable(interactionSource = journalInteractionSource))
            }
            IconButton(onClick = { wm?.openWindow(OverlayType.RAID) }, modifier = Modifier.size(32.dp)) {
              val raidInteractionSource = remember { MutableInteractionSource() }
              Text(text = "\uf0c0", fontFamily = FontsHelper.faSolid(), fontSize = 13.sp, color = if (raidInteractionSource.collectIsHoveredAsState().value) Color.Red else Color.White, modifier = Modifier.hoverable(interactionSource = raidInteractionSource))
            }
          }

          // right icons — overlaid at end edge, never affects title layout
          Row(modifier = Modifier.align(Alignment.CenterEnd).alpha(controlsAlpha), verticalAlignment = Alignment.CenterVertically) {
            // Summary — opens Battle Summary directly
            IconButton(onClick = { wm?.openWindow(OverlayType.SUMMARY) }, modifier = Modifier.size(32.dp)) {
              val summaryInteractionSource = remember { MutableInteractionSource() }
              Text(text = "\uf200", fontFamily = FontsHelper.faSolid(), fontSize = 13.sp, color = if (summaryInteractionSource.collectIsHoveredAsState().value) Color.Red else Color.White, modifier = Modifier.hoverable(interactionSource = summaryInteractionSource))
            }
            // Menu button — opens full system tray menu
            Box {
              val menuInteractionSource = remember { MutableInteractionSource() }
              val isMenuHovered by menuInteractionSource.collectIsHoveredAsState()
              val hasUpdate = pendingUpdate != null
              val menuColor = when {
                isMenuHovered -> Color.Red
                hasUpdate -> RFColors.UpdateGold
                else -> Color.White
              }
              IconButton(onClick = { showMenuPopup = !showMenuPopup }, modifier = Modifier.size(32.dp)) {
                Text(text = "\uf013", fontFamily = FontsHelper.faSolid(), fontSize = 13.sp, color = menuColor, modifier = Modifier.hoverable(interactionSource = menuInteractionSource))
              }
              if (showMenuPopup) {
                val isRecording = CombatLogInteractor.isRecording.collectAsState()
                Popup(
                  alignment = Alignment.TopEnd,
                  offset = IntOffset(0, 36)
                ) {
                  Surface(
                    shape = RoundedCornerShape(4.dp),
                    elevation = 4.dp,
                    color = Color.Black.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, Color.Gray),
                    modifier = Modifier.hoverable(interactionSource = menuPopupInteractionSource)
                  ) {
                    // Flatten menu into entries so column count adapts to available height.
                    // Each entry: icon, label resolver, color flag, divider-after, action.
                    data class MenuEntry(
                      val icon: String,
                      val label: String,
                      val isDestructive: Boolean = false,
                      val dividerAfter: Boolean = false,
                      val onClick: () -> Unit
                    )
                    val dismissAnd = { block: () -> Unit -> { showMenuPopup = false; block() } }
                    val entries = buildList {
                      if (isRecording.value) {
                        add(MenuEntry("\uf0c7", stringResource(Res.string.tray_save_session), onClick = dismissAnd {
                          PlayerCacheInteractor.stopSession()
                          val s = RFConfig.state.value.lastSessionStart
                          RFConfig.update { it.copy(lastSessionStart = 0L, previousSessionStart = s) }
                        }))
                        add(MenuEntry("\uf057", stringResource(Res.string.tray_abort_session), isDestructive = true, dividerAfter = true, onClick = dismissAnd {
                          PlayerCacheInteractor.abortSession()
                        }))
                      } else {
                        add(MenuEntry("\uf067", stringResource(Res.string.tray_new_session), dividerAfter = true, onClick = dismissAnd {
                          wm?.openWindow(OverlayType.NEW_SESSION)
                        }))
                      }
                      add(MenuEntry("\uf6d5", stringResource(Res.string.tray_dragon_breaths), onClick = dismissAnd { wm?.openWindow(OverlayType.POKEMON) }))
                      add(MenuEntry("\uf0c0", stringResource(Res.string.tray_raid_management), onClick = dismissAnd { wm?.openWindow(OverlayType.RAID) }))
                      add(MenuEntry("\uf080", stringResource(Res.string.battle_graph_summary), onClick = dismissAnd { wm?.openWindow(OverlayType.SUMMARY) }))
                      add(MenuEntry("\uf030", stringResource(Res.string.tray_take_screenshot), onClick = dismissAnd {
                        scope.launch {
                          delay(150)
                          val image = GameSnippingService.capture(
                            windowsToHide = listOfNotNull(wm?.nativeWindow(OverlayType.COMBAT))
                          ) ?: return@launch
                          val result = PocketWindowCaptureCoordinator.saveSnippet(image) ?: return@launch
                          ScreenshotPreviewCoordinator.show(result)
                          wm?.openWindow(OverlayType.SCREENSHOT_PREVIEW)
                        }
                      }))
                      add(MenuEntry("\uf0c8", stringResource(Res.string.tray_copy_screenshot_to_clipboard), onClick = dismissAnd {
                        scope.launch {
                          delay(150)
                          val image = GameSnippingService.capture(
                            windowsToHide = listOfNotNull(wm?.nativeWindow(OverlayType.COMBAT))
                          ) ?: return@launch
                          copyImageToClipboard(image)
                        }
                      }))
                      add(MenuEntry("\uf02d", stringResource(Res.string.tray_pocket_journal), onClick = dismissAnd { wm?.openWindow(OverlayType.POCKET_JOURNAL) }))
                      add(MenuEntry("\uf2bd", stringResource(Res.string.tray_player_browser), onClick = dismissAnd { wm?.openWindow(OverlayType.PLAYER_BROWSER) }))
                      add(MenuEntry("\uf1da", stringResource(Res.string.tray_session_history), onClick = dismissAnd { wm?.openWindow(OverlayType.SESSION_HISTORY) }))
                      add(MenuEntry("\uf0e7", stringResource(Res.string.skill_breakdowns_title), onClick = dismissAnd { wm?.openWindow(OverlayType.SKILL_BREAKDOWNS) }))
                      if (config.performanceBattleGraphEnabled) {
                        add(MenuEntry("\uf1e0", stringResource(Res.string.tray_battle_graph), onClick = dismissAnd { wm?.openWindow(OverlayType.BATTLE_GRAPH) }))
                      }
                      add(MenuEntry("\uf128", stringResource(Res.string.tray_help), onClick = dismissAnd { wm?.openWindow(OverlayType.HELP) }))
                      add(MenuEntry("\uf013", stringResource(Res.string.general_settings), dividerAfter = true, onClick = dismissAnd { wm?.openWindow(OverlayType.SETTINGS) }))
                      add(MenuEntry("\uf0e2", stringResource(Res.string.app_tray_reset_positions), onClick = dismissAnd { wm?.resetAllWindowPositions() }))
                      add(MenuEntry("\uf011", stringResource(Res.string.general_exit), onClick = dismissAnd { requestClose() }))
                    }
                    BoxWithConstraints(modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
                      // 26.dp rows + ~1.dp dividers; pick 2 cols when it fits, else 3.
                      // Vertical scroll remains as final fallback for very short windows.
                      val rowH = 26.dp
                      val twoColRows = (entries.size + 1) / 2
                      val twoColHeight = rowH * twoColRows
                      val columnCount = if (twoColHeight <= maxHeight) 2 else 3
                      val chunked = entries.chunked((entries.size + columnCount - 1) / columnCount)
                      Row(
                        modifier = Modifier
                          .heightIn(max = maxHeight)
                          .verticalScroll(rememberScrollState())
                      ) {
                        chunked.forEachIndexed { ci, chunk ->
                          if (ci > 0) MenuPopupVerticalDivider()
                          Column(modifier = Modifier.weight(1f)) {
                            chunk.forEach { e ->
                              MenuPopupItem(e.icon, e.label, textColor = if (e.isDestructive) RFColors.AccentRed else Color.White, onClick = e.onClick)
                              if (e.dividerAfter) MenuPopupDivider()
                            }
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
            IconButton(onClick = {
              if (CombatLogInteractor.isRecording.value) {
                showStopPopup = !showStopPopup
              } else {
                wm?.openWindow(OverlayType.NEW_SESSION)
              }
            }, modifier = Modifier.size(32.dp)) {
              val isRecording = CombatLogInteractor.isRecording.collectAsState()
              val plusInteractionSource = remember { MutableInteractionSource() }
              val icon = if (isRecording.value) "\uf04d" else "\u002b"
              val color = if (plusInteractionSource.collectIsHoveredAsState().value) RFColors.AccentRed else if (isRecording.value) RFColors.AccentRed else Color.White
              Text(text = icon, fontFamily = FontsHelper.faSolid(), fontSize = 15.sp, color = color, modifier = Modifier.hoverable(interactionSource = plusInteractionSource))
            }
            // Stop session popup — offers "Save & Stop" and "Abort & Discard" options
            if (showStopPopup) {
              Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(0, 36)
              ) {
                Surface(
                  shape = RoundedCornerShape(4.dp),
                  elevation = 4.dp,
                  color = Color.Black.copy(alpha = 0.92f),
                  border = BorderStroke(1.dp, Color.Gray),
                  modifier = Modifier.hoverable(interactionSource = stopPopupInteractionSource)
                ) {
                  Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    TextButton(
                      onClick = {
                        showStopPopup = false
                        PlayerCacheInteractor.stopSession()
                        val currentSessionStart = RFConfig.state.value.lastSessionStart
                        RFConfig.update { it.copy(lastSessionStart = 0L, previousSessionStart = currentSessionStart) }
                      },
                      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                      Text(text = stringResource(Res.string.combat_stop_and_save), color = Color.White, fontSize = 11.sp)
                    }
                    TextButton(
                      onClick = {
                        showStopPopup = false
                        PlayerCacheInteractor.abortSession()
                      },
                      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                      Text(text = stringResource(Res.string.combat_abort_and_discard), color = RFColors.AccentRed, fontSize = 11.sp)
                    }
                  }
                }
              }
            }
          }
        }

        if (CombatLogInteractor.showHint.collectAsState().value) {
          Box(
            modifier = Modifier.fillMaxWidth().heightIn(min = 20.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = stringResource(Res.string.combat_press_plus_to_record),
              color = RFColors.TextTertiary,
              fontSize = 11.sp,
              maxLines = 1
            )
          }
        }

        // Body columns row below header ~ columns fill full width and extend to edges
        // Performance: show companion disabled message when companion is disabled
        if (!config.performanceCompanionEnabled) {
          Box(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentAlignment = Alignment.Center
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = stringResource(Res.string.combat_companion_disabled),
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = stringResource(Res.string.combat_companion_disabled_hint),
                color = RFColors.AccentRed,
                fontSize = 13.sp,
                modifier = Modifier.clickable { wm?.openWindow(OverlayType.SETTINGS) }
              )
            }
          }
        } else {
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
          Row(modifier = Modifier.fillMaxSize()) {
            if (config.combatShowDamageColumn) {
              Column(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                LazyColumn(
                  contentPadding = PaddingValues(0.dp),
                  state = damageListState,
                  modifier = Modifier
                    .padding(start = 12.dp, bottom = 6.dp)
                    .fillMaxWidth()
                ) {
                  itemsIndexed(sortedDamage, key = { _, card -> card.name }) { index, card ->
                    PlayerRankingRow(
                      index = index,
                      card = card,
                      valueText = card.sessionDamageTotal.humanReadableAbbreviation(),
                      valueColor = RFColors.dpsOrange,
                      isRetribution = card.mistRetributionActiveSince > 0L,
                      flashingColor = flashingColorState.value,
                      isOwnCharacter = card.name == config.playerName,
                      onClick = { togglePlayerCard(wm, card.name, GraphMetricType.DAMAGE) }
                    )
                  }
                }
              }
            }

            if (config.combatShowHealsColumn) {
              Column(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                LazyColumn(
                  contentPadding = PaddingValues(0.dp),
                  state = healsListState,
                  modifier = Modifier
                    .padding(start = 12.dp, bottom = 6.dp)
                    .fillMaxWidth()
                ) {
                  itemsIndexed(sortedHeals, key = { _, card -> card.name }) { index, card ->
                    PlayerRankingRow(
                      index = index,
                      card = card,
                      valueText = card.sessionHealTotal.humanReadableAbbreviation(),
                      valueColor = RFColors.healsGreen,
                      isRetribution = card.mistRetributionActiveSince > 0L,
                      flashingColor = flashingColorState.value,
                      isOwnCharacter = card.name == config.playerName,
                      onClick = { togglePlayerCard(wm, card.name, GraphMetricType.HEALING) }
                    )
                  }
                }
              }
            }

            if (config.combatShowCCColumn) {
              Column(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                LazyColumn(
                  contentPadding = PaddingValues(0.dp),
                  state = ccListState,
                  modifier = Modifier
                    .padding(start = 12.dp, bottom = 6.dp)
                    .fillMaxWidth()
                ) {
                  itemsIndexed(sortedCC, key = { _, card -> card.name }) { index, card ->
                    PlayerRankingRow(
                      index = index,
                      card = card,
                      valueText = card.sessionCCTotal.toString(),
                      valueColor = RFColors.ccCyan,
                      isRetribution = card.mistRetributionActiveSince > 0L,
                      flashingColor = flashingColorState.value,
                      isOwnCharacter = card.name == config.playerName,
                      onClick = { togglePlayerCard(wm, card.name, GraphMetricType.CC) }
                    )
                  }
                }
              }
            }

            customCategories.forEach { (category, flow) ->
              val sortedList by flow.collectAsState()
              val listState = customListStates[category.name] ?: return@forEach

              // Performance: check if this category depends on disabled tracking
              val buffDebuffCategories = setOf(
                CombatRankingCategory.BUFFS, CombatRankingCategory.SONGS,
                CombatRankingCategory.DEBUFFS, CombatRankingCategory.CHARMS,
                CombatRankingCategory.SILENCES, CombatRankingCategory.DISTRESSES
              )
              val isDisabledByPerformance = !config.performanceBuffDebuffTracking && category in buffDebuffCategories

              Column(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                if (isDisabledByPerformance) {
                  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                      Text(
                        text = stringResource(Res.string.combat_ranking_disabled),
                        color = RFColors.TextTertiary,
                        fontSize = 12.sp
                      )
                      Text(
                        text = stringResource(Res.string.combat_ranking_disabled_hint),
                        color = RFColors.AccentRed,
                        fontSize = 11.sp,
                        modifier = Modifier.clickable { wm?.openWindow(OverlayType.SETTINGS) }
                      )
                    }
                  }
                } else {
                  LazyColumn(
                    contentPadding = PaddingValues(0.dp),
                    state = listState,
                    modifier = Modifier
                      .padding(start = 12.dp, bottom = 6.dp)
                      .fillMaxWidth()
                  ) {
                    itemsIndexed(sortedList, key = { _, card -> card.name }) { index, card ->
                      PlayerRankingRow(
                        index = index,
                        card = card,
                        valueText = when (category) {
                          CombatRankingCategory.CHARMS -> card.sessionCharmTotal.toString()
                          CombatRankingCategory.SILENCES -> card.sessionSilenceTotal.toString()
                          CombatRankingCategory.DISTRESSES -> card.sessionDistressTotal.toString()
                          CombatRankingCategory.DEBUFFS -> card.sessionDebuffTotal.toString()
                          CombatRankingCategory.SONGS -> card.sessionSongsTotal.toString()
                          CombatRankingCategory.BUFFS -> card.sessionBuffTotal.toString()
                          CombatRankingCategory.POTIONS -> card.sessionPotionTotal.toString()
                          CombatRankingCategory.GLIDERS -> card.sessionGliderTotal.toString()
                          CombatRankingCategory.ITEMS -> card.sessionItemSkillTotal.toString()
                          CombatRankingCategory.TIGER_STRIKES -> card.sessionTigerStrikeTotal.toString()
                          CombatRankingCategory.FREEZES -> card.sessionFreezeTotal.toString()
                          CombatRankingCategory.KILLS -> card.sessionKillTotal.toString()
                          CombatRankingCategory.TRIPS -> card.sessionTripsTotal.toString()
                          CombatRankingCategory.BUBBLES -> card.sessionBubblesTotal.toString()
                          CombatRankingCategory.BRACINGS -> card.sessionBracingsTotal.toString()
                          CombatRankingCategory.SHIELD_STRIP -> card.sessionShieldStripTotal.toString()
                          CombatRankingCategory.WEAPON_DISABLES -> card.sessionWeaponDisablesTotal.toString()
                          CombatRankingCategory.POTION_DISABLES -> card.sessionPotionDisablesTotal.toString()
                          CombatRankingCategory.BD_GLIDER -> card.sessionBdGliderTotal.toString()
                          CombatRankingCategory.CRYSTAL_WINGS -> card.sessionCrystalWingsTotal.toString()
                          CombatRankingCategory.GLIDER_DISABLES -> card.sessionGliderDisablesTotal.toString()
                          CombatRankingCategory.PROVOKED -> card.sessionProvokedTotal.toString()
                          CombatRankingCategory.COHERENCE_RENDER -> card.sessionCoherenceRenderMs.toHumanDuration()
                          CombatRankingCategory.COHERENCE_RAID -> card.sessionCoherenceRaidMs.toHumanDuration()
                          CombatRankingCategory.COHERENCE_CLUMP -> card.sessionCoherenceClumpMs.toHumanDuration()
                          CombatRankingCategory.DEATHS -> card.sessionDeathTotal.toString()
                          CombatRankingCategory.DAMAGE_TAKEN -> card.sessionDamageTakenTotal.toLong().humanReadableAbbreviation()
                          CombatRankingCategory.HEALS_RECEIVED -> card.sessionHealsReceivedTotal.toLong().humanReadableAbbreviation()
                          CombatRankingCategory.ODE_HEALS -> card.sessionOdeHealsTotal.humanReadableAbbreviation()
                          CombatRankingCategory.KILLS_KB -> card.sessionKillTotalKB.toString()
                          CombatRankingCategory.DEFIANCE -> card.sessionDefianceTotal.toString()
                          CombatRankingCategory.GARDEN_DEFIANCE -> card.sessionGardenDefianceTotal.toString()
                          CombatRankingCategory.PURGES -> card.sessionPurgeTotal.toString()
                          CombatRankingCategory.SAC_DANCES -> card.sessionSacDanceTotal.toString()
                          CombatRankingCategory.DEEP_TRANQUILITY -> card.sessionDeepTranquilityTotal.toString()
                          CombatRankingCategory.DEEPEND_DEBUFF -> card.sessionDeependDebuffTotal.toString()
                          CombatRankingCategory.THROW_DAGGER -> card.sessionThrowDaggerTotal.toString()
                          CombatRankingCategory.STUNS -> card.sessionStunsTotal.toString()
                          CombatRankingCategory.STAGGERS -> card.sessionStaggersTotal.toString()
                          CombatRankingCategory.PETRIFICATION -> card.sessionPetrificationTotal.toString()
                          CombatRankingCategory.ABSORB_LIFEFORCE -> card.sessionAbsorbLifeforceTotal.toString()
                          CombatRankingCategory.CORROSIVE_BARRAGE -> card.sessionCorrosiveBarrageTotal.toString()
                          CombatRankingCategory.BLINDED_BY_CROWS -> card.sessionBlindedByCrowsTotal.toString()
                          CombatRankingCategory.MIST_SUNDER -> card.sessionMistSunderTotal.toString()
                          CombatRankingCategory.REGULAR_SUNDER -> card.sessionRegularSunderTotal.toString()
                          CombatRankingCategory.IMPALE_IMMUNITY -> card.sessionImpaleImmunityTotal.toString()
                          CombatRankingCategory.PROTECTIVE_WINGS -> card.sessionProtectiveWingsTotal.toString()
                          CombatRankingCategory.COURAGEOUS_ACTION -> card.sessionCourageousActionTotal.toString()
                          CombatRankingCategory.MANA_BARRIER -> card.sessionManaBarrierTotal.toString()
                          CombatRankingCategory.REVIVE -> card.sessionReviveTotal.toString()
                          CombatRankingCategory.BLOCKS -> card.sessionBlockTotal.toString()
                          CombatRankingCategory.PARRIES -> card.sessionParryTotal.toString()
                          CombatRankingCategory.EVADES -> card.sessionEvadeTotal.toString()
                          CombatRankingCategory.IMMUNES -> card.sessionImmuneTotal.toString()
                          CombatRankingCategory.MISSES -> card.sessionMissTotal.toString()
                          CombatRankingCategory.ABSORBS -> card.sessionAbsorbTotal.humanReadableAbbreviation()
                          CombatRankingCategory.DAMAGE_BLOCKED -> card.sessionBlockMitigated.humanReadableAbbreviation()
                          CombatRankingCategory.DAMAGE_PARRIED -> card.sessionParryMitigated.humanReadableAbbreviation()
                          CombatRankingCategory.CRITS -> "${card.sessionCritDamageCount}"
                          CombatRankingCategory.MAX_HIT -> card.sessionMaxHitDamage.toString()
                          CombatRankingCategory.AVERAGE_HIT -> {
                            if (card.sessionDamageHitCount > 0) {
                              val avg = card.sessionDamageTotal / card.sessionDamageHitCount
                              avg.toString()
                            } else "0"
                          }
                          CombatRankingCategory.CRIT_HEALS -> "${card.sessionCritHealCount}"
                          CombatRankingCategory.MAX_HEAL -> card.sessionMaxHitHeal.toString()
                          CombatRankingCategory.AVERAGE_HEAL -> {
                            if (card.sessionHealHitCount > 0) {
                              val avg = card.sessionHealTotal / card.sessionHealHitCount
                              avg.toString()
                            } else "0"
                          }
                          // Songcraft triplet tracking (10/18/26)
                          CombatRankingCategory.DISSONANCE_QUAKE -> card.sessionDissonanceQuakeTotal.toString()
                          CombatRankingCategory.CRITICAL_DISCORD_AOE -> card.sessionCriticalDiscordAoETotal.toString()
                          CombatRankingCategory.SHACKLE -> card.sessionShackleTotal.toString()
                          CombatRankingCategory.DISSONANCE_NON_AOE -> card.sessionDissonanceNonAoETotal.toString()
                          CombatRankingCategory.CRITICAL_DISCORD_NON_AOE -> card.sessionCriticalDiscordNonAoETotal.toString()
                          CombatRankingCategory.BATTLE_HYMN -> card.sessionBattleHymnTotal.toString()
                          CombatRankingCategory.BANISHMENT -> card.sessionBanishmentTotal.toString()
                          CombatRankingCategory.BACKDRAFT -> card.sessionBackdraftDamage.humanReadableAbbreviation()
                          CombatRankingCategory.MIST_RETRIBUTION ->
                            "${card.sessionMistRetributionMs.toHumanDuration()} (${card.sessionMistRetributionCasts}x)"
                          CombatRankingCategory.ENERVATED -> card.sessionEnervatedTotal.toString()
                          CombatRankingCategory.ENERVATED_GALE -> card.sessionEnervatedGaleTotal.toString()
                          CombatRankingCategory.ENERVATED_LIGHTNING -> card.sessionEnervatedLightningTotal.toString()
                        },
                        valueColor = category.valueColor,
                        isRetribution = card.mistRetributionActiveSince > 0L,
                        flashingColor = flashingColorState.value,
                        isOwnCharacter = card.name == config.playerName,
                        onClick = { togglePlayerCard(wm, card.name) }
                      )
                    }
                  }
                }
              }
            }
          }
        }
        } // end companion enabled else
      } else {
        // If all columns are hidden, show a friendly message directing user to settings cause that's hilarious
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp)
            .wrapContentHeight(),
          contentAlignment = Alignment.Center
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = stringResource(Res.string.combat_no_columns_message), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = { wm?.openWindow(OverlayType.SETTINGS) }, colors = ButtonDefaults.buttonColors(Color.White)) {
              Text(text = stringResource(Res.string.combat_open_settings), color = Color.Black)
            }
          }
        }
      }
    }
    // Export progress — vertically centered in the full overlay
    if (exportProgress.isExporting) {
      Surface(
        modifier = Modifier
          .align(Alignment.Center)
          .fillMaxWidth()
          .padding(horizontal = 48.dp),
        shape = RoundedCornerShape(6.dp),
        color = Color.Black.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Text(
            text = if (exportProgress.languageCode.isBlank()) {
              stringResource(Res.string.combat_export_saving_session, exportProgress.current, exportProgress.total)
            } else {
              stringResource(
                Res.string.combat_export_saving_language,
                exportProgress.item.ifBlank { exportProgress.languageCode },
                exportProgress.current,
                exportProgress.total,
                ""
              )
            },
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
          )
          Spacer(modifier = Modifier.height(8.dp))
          LinearProgressIndicator(
            progress = exportProgress.progress,
            modifier = Modifier.fillMaxWidth().height(3.dp),
            color = RFColors.AccentRed,
            backgroundColor = RFColors.CardBorder
          )
        }
      }
    }
    if (showCloseDuringExportDialog) {
      RFDialog(
        title = stringResource(if (ImageExportInteractor.skillBreakdownExporting.value || CombatLogInteractor.isExporting) Res.string.settings_skill_breakdown_waiting else Res.string.settings_skill_breakdown_wait),
        text = stringResource(Res.string.settings_skill_breakdown_close_prompt),
        onDismissRequest = { showCloseDuringExportDialog = false },
        dismissOnClickOutside = false,
        confirmLabel = stringResource(Res.string.settings_skill_breakdown_wait),
        onConfirm = {
          showCloseDuringExportDialog = false
          scope.launch {
            ImageExportInteractor.skillBreakdownExporting.first { !it }
            quitAfterSessionStop()
          }
        },
        dismissLabel = stringResource(Res.string.general_cancel)
      )
    }
    // Watermark footer — faint version/ode status for screenshots
    // Uses align(BottomEnd) inside the Box parent so it takes zero layout space.
    val odeStatus = if (config.allowOdeToRecoveryCountAsHeals) " ode" else ""
    Text(
      text = "v${AppGlobals.APP_VERSION}$odeStatus",
      modifier = Modifier.align(Alignment.BottomEnd).wrapContentSize().padding(end = 6.dp, bottom = 2.dp),
      color = Color.White.copy(alpha = 0.18f),
      fontSize = 8.sp,
      fontWeight = FontWeight.Light
    )
  }
}

@Composable
private fun MenuPopupItem(
  iconCode: String,
  text: String,
  textColor: Color = Color.White,
  onClick: () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isHovered by interactionSource.collectIsHoveredAsState()
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier
      .fillMaxWidth()
      .height(26.dp)
      .hoverable(interactionSource = interactionSource)
      .clickable(onClick = onClick)
      .padding(horizontal = 10.dp)
  ) {
    Text(text = iconCode, fontFamily = FontsHelper.faSolid(), fontSize = 13.sp, color = if (isHovered) Color.Red else textColor)
    Spacer(modifier = Modifier.width(8.dp))
    Text(text = text, color = if (isHovered) Color.Red else textColor, fontSize = 11.sp, maxLines = 1)
  }
}

@Composable
private fun MenuPopupDivider() {
  Spacer(
    modifier = Modifier
      .fillMaxWidth()
      .height(1.dp)
      .padding(horizontal = 4.dp)
      .background(Color.White.copy(alpha = 0.15f))
  )
}

@Composable
private fun MenuPopupVerticalDivider() {
  Spacer(
    modifier = Modifier
      .width(1.dp)
      .fillMaxHeight()
      .padding(vertical = 4.dp)
      .background(Color.White.copy(alpha = 0.15f))
  )
}
