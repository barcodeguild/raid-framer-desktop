package com.reoky.raidframer.ui.overlay

import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reoky.raidframer.core.config.RFConfig
import com.reoky.raidframer.core.config.RenderingBackendConfig
import org.jetbrains.skiko.SkikoProperties.renderApi
import com.reoky.raidframer.core.database.ConfigEntity
import com.reoky.raidframer.core.database.MAX_EXPORT_BACKGROUND_DIMNESS
import com.reoky.raidframer.core.locale.AppLocale
import com.reoky.raidframer.core.helpers.RFColors
import com.reoky.raidframer.core.helpers.formatFileSize
import com.reoky.raidframer.core.helpers.getDirectorySizeBytes
import com.reoky.raidframer.core.helpers.getExportDirectory
import com.reoky.raidframer.core.interactor.CompanionInteractor
import com.reoky.raidframer.core.interactor.PlayerCacheInteractor
import com.reoky.raidframer.core.seedtable.SeedTableInteractor
import com.reoky.raidframer.core.seedtable.SeedTableStatus
import com.reoky.raidframer.core.model.CombatRankingCategory
import com.reoky.raidframer.core.model.Faction
import com.reoky.raidframer.core.model.RaidBuffGracePeriod
import com.reoky.raidframer.core.definitions.serialize
import com.reoky.raidframer.ui.component.graphs.MemoryGraphComponent
import com.reoky.raidframer.AppGlobals
import com.reoky.raidframer.AppState
import com.reoky.raidframer.messageBox
import com.reoky.raidframer.core.helpers.UpdateHelper
import com.reoky.raidframer.core.helpers.UpdateStatus
import com.reoky.raidframer.core.helpers.UpdateDownloaderHelper
import com.reoky.raidframer.core.helpers.DownloadStatus
import com.reoky.raidframer.core.helpers.rememberSectionPulse
import com.reoky.raidframer.core.helpers.openMetaSpecs
import com.reoky.raidframer.core.helpers.showFileChooserTopmost
import com.reoky.raidframer.core.recovery.RecoveryRelauncher
import com.reoky.raidframer.ui.dialog.RFDialog
import com.reoky.raidframer.OverlayNav
import com.reoky.raidframer.ui.OverlayType
import com.reoky.raidframer.ui.WindowManager
import com.reoky.raidframer.ui.component.TitleBarComponent
import com.reoky.raidframer.ui.component.PatchNotesComponent
import com.reoky.raidframer.ui.component.ColorSliderComponent
import com.reoky.raidframer.ui.component.SettingsActionRow
import com.reoky.raidframer.ui.component.SettingsCheckbox
import com.reoky.raidframer.ui.component.SettingsDropdown
import com.reoky.raidframer.ui.component.SettingsGroupLabel
import com.reoky.raidframer.ui.component.SettingsHint
import com.reoky.raidframer.ui.component.SettingsIntSlider
import com.reoky.raidframer.ui.component.SettingsSection
import com.reoky.raidframer.ui.component.SettingsSlider
import com.reoky.raidframer.ui.export.ImageExportInteractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.painterResource
import raid_framer_desktop.composeapp.generated.resources.*
import kotlin.math.roundToInt
import java.awt.Desktop
import java.awt.image.BufferedImage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale.getDefault
import kotlin.system.exitProcess
import javax.imageio.ImageIO
import javax.swing.filechooser.FileNameExtensionFilter

/*
 * Settings is a single scrolling column of cards. Every card is a [SettingsSection]
 * built from the shared primitives in ui/component/SettingsComponents.kt, so the
 * screen stays on-theme by construction.
 *
 * Order follows how often the settings are touched: session status, then the overlay
 * switches, then data/performance, then export, then the rarely-changed app and game
 * configuration, and finally maintenance.
 */

@Composable
fun SettingsOverlay(wm: WindowManager? = null) {

  val config by RFConfig.state.collectAsState()
  val scrollState = rememberScrollState()
  val showUninstallConfirmDialog = remember { mutableStateOf(false) }
  val showUninstallingDialog = remember { mutableStateOf(false) }
  val showUninstallDoneDialog = remember { mutableStateOf(false) }
  val showRecoveryConfirmDialog = remember { mutableStateOf(false) }
  val showDistanceHelp = remember { mutableStateOf(false) }
  val showAbortConfirmDialog = remember { mutableStateOf(false) }
  val uninstallScope = rememberCoroutineScope()

  var generalOffset by remember { mutableStateOf(0) }
  var aboutOffset by remember { mutableStateOf(0) }
  var scrollToGeneral by remember { mutableStateOf(false) }
  var scrollToAbout by remember { mutableStateOf(false) }
  var generalPulseActive by remember { mutableStateOf(false) }

  // Jump to the About card when the update dialog offered an update.
  LaunchedEffect(Unit) {
    if (UpdateHelper.shouldScrollToUpdate) {
      UpdateHelper.shouldScrollToUpdate = false
      scrollToAbout = true
    }
  }

  // Flash + scroll to General Settings when requested (e.g. from the Raid Caller title).
  LaunchedEffect(OverlayNav.highlightSettingsGeneral.value) {
    if (OverlayNav.highlightSettingsGeneral.value) {
      OverlayNav.highlightSettingsGeneral.value = false
      generalPulseActive = true
      scrollToGeneral = true
    }
  }

  LaunchedEffect(scrollToGeneral) {
    if (scrollToGeneral) {
      scrollToGeneral = false
      delay(500) // wait for full layout composition
      if (generalOffset > 0) scrollState.animateScrollTo(generalOffset)
    }
  }

  LaunchedEffect(scrollToAbout) {
    if (scrollToAbout) {
      scrollToAbout = false
      delay(500)
      if (aboutOffset > 0) scrollState.animateScrollTo(aboutOffset)
    }
  }

  val generalPulse = rememberSectionPulse(generalPulseActive)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFF121212))
      .verticalScroll(scrollState)
  ) {
    Column {
      TitleBarComponent(
        title = stringResource(Res.string.settings_title),
        onClose = { wm?.closeWindow(OverlayType.SETTINGS) },
        actionLabel = stringResource(Res.string.help_button),
        onAction = {
          wm?.closeWindow(OverlayType.SETTINGS)
          wm?.openWindow(OverlayType.HELP)
        }
      )

      Spacer(modifier = Modifier.height(8.dp))

      // Session status — only rendered while it is relevant.
      if (config.lastSessionStart > 0) {
        RecordingSessionPanel(config, onRequestAbortConfirm = { showAbortConfirmDialog.value = true })
      } else {
        CrashRecoveryBanner()
      }

      GeneralSettingsPanel(wm, generalBorderColor = generalPulse) { generalOffset = it }
      OverlayAppearancePanel()
      RaidCallerDefaultsPanel(config)
      CombatOverlaySettingsPanel()
      PerformanceSettingsPanel(onShowDistanceHelp = { showDistanceHelp.value = true })
      RenderingBackendSettingsPanel()
      RamUsagePanel()
      ExportSettingsPanel(wm)
      ExportBackgroundSettingsPanel(wm)
      SeedTableSettingsPanel(wm)
      CharacterDisplayPanel()
      DataSourcingPanel(wm)
      LanguagePanel()
      VersionPanel { aboutOffset = it }
      MaintenancePanel(
        onRecoveryConfirm = { showRecoveryConfirmDialog.value = true },
        onUninstallConfirm = { showUninstallConfirmDialog.value = true }
      )

      Spacer(modifier = Modifier.height(16.dp))
    }
  }

  if (showRecoveryConfirmDialog.value) {
    RFDialog(
      title = stringResource(Res.string.settings_recovery_confirm_title),
      text = stringResource(Res.string.settings_recovery_confirm_text),
      onDismissRequest = { showRecoveryConfirmDialog.value = false },
      confirmLabel = stringResource(Res.string.settings_recovery_confirm_button),
      dismissLabel = stringResource(Res.string.general_cancel),
      onConfirm = {
        showRecoveryConfirmDialog.value = false
        RecoveryRelauncher.relaunchIntoRecovery()
      }
    )
  }

  if (showUninstallConfirmDialog.value) {
    RFDialog(
      title = stringResource(Res.string.settings_uninstall_confirm_title),
      text = stringResource(Res.string.settings_uninstall_confirm_text),
      onDismissRequest = { showUninstallConfirmDialog.value = false },
      confirmLabel = stringResource(Res.string.settings_uninstall_confirm_button),
      confirmColor = Color(0xFFB71C1C),
      dismissLabel = stringResource(Res.string.general_cancel),
      onConfirm = {
        showUninstallConfirmDialog.value = false
        showUninstallingDialog.value = true
        uninstallScope.launch {
          CompanionInteractor.uninstall()
          showUninstallingDialog.value = false
          showUninstallDoneDialog.value = true
        }
      }
    )
  }

  if (showUninstallingDialog.value) {
    RFDialog(
      title = stringResource(Res.string.settings_uninstall_confirm_title),
      onDismissRequest = {},
      dismissOnClickOutside = false,
      content = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            color = RFColors.AccentRed,
            strokeWidth = 2.dp
          )
          Spacer(modifier = Modifier.width(12.dp))
          Text(stringResource(Res.string.settings_uninstall_shutting_down), color = RFColors.TextSecondary)
        }
      }
    )
  }

  if (showUninstallDoneDialog.value) {
    RFDialog(
      title = stringResource(Res.string.settings_uninstall_done_title),
      text = stringResource(Res.string.settings_uninstall_done_text),
      onDismissRequest = {
        ProcessBuilder("control", "appwiz.cpl").start()
        exitProcess(0)
      },
      confirmLabel = stringResource(Res.string.general_exit),
      onConfirm = {
        ProcessBuilder("control", "appwiz.cpl").start()
        exitProcess(0)
      }
    )
  }

  // Distance help dialog (triggered from the performance panel)
  if (showDistanceHelp.value) {
    PerformanceDistanceHelpDialog(onDismiss = { showDistanceHelp.value = false })
  }

  // Abort session confirm (triggered from the recording session panel)
  if (showAbortConfirmDialog.value) {
    RFDialog(
      title = stringResource(Res.string.session_abort_confirm_title),
      text = stringResource(Res.string.session_abort_confirm_text),
      onDismissRequest = { showAbortConfirmDialog.value = false },
      confirmLabel = stringResource(Res.string.session_abort_confirm_button),
      confirmColor = Color.Red.copy(alpha = 0.75f),
      dismissLabel = stringResource(Res.string.general_cancel),
      onConfirm = {
        showAbortConfirmDialog.value = false
        PlayerCacheInteractor.abortSession()
      }
    )
  }
}

/* ------------------------------------------------------------------ *
 * Overlays
 * ------------------------------------------------------------------ */

/** Which overlays are on, plus the meta-spec editor shortcut. */
@Composable
private fun GeneralSettingsPanel(
  wm: WindowManager? = null,
  generalBorderColor: Color = RFColors.CardBorder,
  onGeneralOffset: (Int) -> Unit = {}
) {
  val config by RFConfig.state.collectAsState()

  SettingsSection(
    title = stringResource(Res.string.settings_general_title),
    description = stringResource(Res.string.settings_general_description),
    borderColor = generalBorderColor,
    modifier = Modifier.onGloballyPositioned { coordinates ->
      onGeneralOffset(coordinates.positionInParent().y.roundToInt())
    }
  ) {
    OverlayToggle(
      checked = config.miniGraphEnabled,
      label = stringResource(Res.string.settings_mini_graph_description),
      onToggle = { isChecked ->
        RFConfig.update { it.copy(miniGraphEnabled = isChecked) }
        if (isChecked) {
          wm?.openWindow(OverlayType.MINI)
          OverlayNav.highlightMiniGraphOverlay.value = true
        } else {
          wm?.closeWindow(OverlayType.MINI)
        }
      }
    )

    OverlayToggle(
      checked = config.itemUseOverlayEnabled,
      label = stringResource(Res.string.settings_item_use_overlay),
      description = stringResource(Res.string.settings_item_use_overlay_hint),
      onToggle = { isChecked ->
        RFConfig.update { it.copy(itemUseOverlayEnabled = isChecked) }
        if (isChecked) {
          wm?.openWindow(OverlayType.ITEM_USE)
          OverlayNav.highlightItemUseOverlay.value = true
        } else {
          wm?.closeWindow(OverlayType.ITEM_USE)
        }
      }
    )

    OverlayToggle(
      checked = config.tabbedDetectionEnabled,
      label = stringResource(Res.string.settings_tabbed_detection),
      description = stringResource(Res.string.settings_tabbed_detection_hint),
      onToggle = { isChecked -> RFConfig.update { it.copy(tabbedDetectionEnabled = isChecked) } }
    )

    OverlayToggle(
      checked = config.combatOverlayAsTooltipEnabled,
      label = stringResource(Res.string.settings_combat_overlay_tooltip),
      description = stringResource(Res.string.settings_combat_overlay_tooltip_hint),
      onToggle = { isChecked -> RFConfig.update { it.copy(combatOverlayAsTooltipEnabled = isChecked) } }
    )

    OverlayToggle(
      checked = config.raidCallerOverlayEnabled,
      label = stringResource(Res.string.settings_raid_caller_overlay),
      description = stringResource(Res.string.settings_raid_caller_overlay_hint),
      onToggle = { isChecked ->
        RFConfig.update { it.copy(raidCallerOverlayEnabled = isChecked) }
        if (isChecked) {
          wm?.openWindow(OverlayType.RAID_CALLER)
          OverlayNav.highlightRaidCallerOverlay.value = true
        } else {
          wm?.closeWindow(OverlayType.RAID_CALLER)
        }
      }
    )

    Spacer(modifier = Modifier.height(12.dp))

    Button(
      onClick = { openMetaSpecs(wm) },
      colors = ButtonDefaults.buttonColors(RFColors.AccentRed),
      modifier = Modifier.fillMaxWidth()
    ) {
      Text(
        text = stringResource(Res.string.settings_meta_specs_button),
        color = Color.White,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1
      )
    }
    val metaSpecsCustom = config.customMetaSpecsJson.isNotBlank()
    SettingsHint(
      text = stringResource(
        Res.string.settings_meta_specs_state,
        stringResource(if (metaSpecsCustom) Res.string.meta_specs_custom else Res.string.meta_specs_stock)
      ),
      modifier = Modifier.padding(top = 4.dp)
    )
  }
}

/**
 * A toggle that also flips the matching overlay window. [onToggle] runs inside a
 * coroutine so window open/close never happens mid-recomposition.
 */
@Composable
private fun OverlayToggle(
  checked: Boolean,
  label: String,
  onToggle: (Boolean) -> Unit,
  description: String? = null
) {
  val scope = rememberCoroutineScope()
  SettingsCheckbox(
    checked = checked,
    onCheckedChange = { isChecked -> scope.launch { onToggle(isChecked) } },
    label = label,
    description = description
  )
}

/** Opacity and tint shared by every overlay window. */
@Composable
private fun OverlayAppearancePanel() {
  val config by RFConfig.state.collectAsState()

  SettingsSection(
    title = stringResource(Res.string.settings_general_overlay_title),
    description = stringResource(Res.string.settings_general_overlay_description)
  ) {
    SettingsSlider(
      label = stringResource(Res.string.settings_general_opacity_slider),
      value = config.windowOpacity,
      onValueChange = { newOpacity -> RFConfig.update { it.copy(windowOpacity = newOpacity) } }
    )

    Spacer(modifier = Modifier.height(8.dp))

    Text(
      text = stringResource(Res.string.settings_general_tint_slider),
      color = RFColors.TextPrimary,
      fontSize = 14.sp
    )
    ColorSliderComponent(
      color = config.windowColor,
      onColorChange = { color -> RFConfig.update { it.copy(windowColor = color) } }
    )
  }
}

/**
 * Defaults for the Raid Caller overlay. All three are kept in sync with the
 * Raid Overlay -> Buffs tab, which writes to the same config keys.
 */
@Composable
private fun RaidCallerDefaultsPanel(config: ConfigEntity) {
  val lootThreshold = config.raidCallerLootBuffThreshold.coerceIn(100, 600)

  SettingsSection(
    title = stringResource(Res.string.settings_raid_caller_defaults_title),
    description = stringResource(Res.string.settings_raid_caller_sync_note)
  ) {
    // 100% is the in-game baseline, so the slider starts there.
    SettingsIntSlider(
      label = stringResource(Res.string.settings_raid_caller_loot_threshold, "$lootThreshold%"),
      value = lootThreshold,
      range = 100..600,
      onValueChange = { threshold -> RFConfig.update { it.copy(raidCallerLootBuffThreshold = threshold) } },
      valueText = null,
      description = stringResource(Res.string.settings_raid_caller_loot_note)
    )

    SettingsDropdown(
      selected = config.raidCallerBuffRequirements,
      options = BUFF_PRESETS.map { it.requirements.serialize() },
      onSelect = { requirements -> RFConfig.update { it.copy(raidCallerBuffRequirements = requirements) } },
      label = stringResource(Res.string.settings_raid_caller_buff_requirement),
      optionLabel = { serialized ->
        BUFF_PRESETS.firstOrNull { it.requirements.serialize() == serialized }?.label
          ?: stringResource(Res.string.general_none)
      }
    )

    Spacer(modifier = Modifier.height(10.dp))

    SettingsDropdown(
      selected = RaidBuffGracePeriod.entries.firstOrNull { it.name == config.raidCallerBuffGracePeriod }
        ?: RaidBuffGracePeriod.FIFTEEN_MINUTES,
      options = RaidBuffGracePeriod.entries.toList(),
      onSelect = { period -> RFConfig.update { it.copy(raidCallerBuffGracePeriod = period.name) } },
      label = stringResource(Res.string.settings_raid_caller_grace_period),
      optionLabel = { it.label() }
    )
  }
}

/* ------------------------------------------------------------------ *
 * Combat overlay
 * ------------------------------------------------------------------ */

@Composable
private fun CombatOverlaySettingsPanel() {
  val config by RFConfig.state.collectAsState()
  val categoryOptions = listOf("") + CombatRankingCategory.ALL_CATEGORIES.map { it.name }

  SettingsSection(
    title = stringResource(Res.string.settings_combat_overlay_title),
    description = stringResource(Res.string.settings_combat_overlay_description)
  ) {
    SettingsCheckbox(
      checked = config.combatShowDamageColumn,
      onCheckedChange = { isChecked -> RFConfig.update { it.copy(combatShowDamageColumn = isChecked) } },
      label = stringResource(Res.string.settings_show_damage_column)
    )
    SettingsCheckbox(
      checked = config.combatShowHealsColumn,
      onCheckedChange = { isChecked -> RFConfig.update { it.copy(combatShowHealsColumn = isChecked) } },
      label = stringResource(Res.string.settings_show_heals_column)
    )
    SettingsCheckbox(
      checked = config.combatShowCCColumn,
      onCheckedChange = { isChecked -> RFConfig.update { it.copy(combatShowCCColumn = isChecked) } },
      label = stringResource(Res.string.settings_show_cc_column)
    )
    SettingsCheckbox(
      checked = config.combatShowSpecIcons,
      onCheckedChange = { isChecked -> RFConfig.update { it.copy(combatShowSpecIcons = isChecked) } },
      label = stringResource(Res.string.settings_combat_show_spec_icons)
    )
    SettingsCheckbox(
      checked = config.combatControlsFadeEnabled,
      onCheckedChange = { isChecked -> RFConfig.update { it.copy(combatControlsFadeEnabled = isChecked) } },
      label = stringResource(Res.string.settings_combat_fade_controls)
    )

    Spacer(modifier = Modifier.height(12.dp))

    SettingsGroupLabel(stringResource(Res.string.settings_combat_custom_categories_title))
    SettingsHint(
      text = stringResource(Res.string.settings_combat_custom_categories_description),
      fontSize = 12.sp,
      modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
    )

    CategorySelect(
      label = stringResource(Res.string.settings_combat_custom_category_1),
      selected = config.combatCustomCategory1,
      options = categoryOptions,
      onSelected = { cat -> RFConfig.update { it.copy(combatCustomCategory1 = cat) } }
    )
    Spacer(modifier = Modifier.height(4.dp))
    CategorySelect(
      label = stringResource(Res.string.settings_combat_custom_category_2),
      selected = config.combatCustomCategory2,
      options = categoryOptions,
      onSelected = { cat -> RFConfig.update { it.copy(combatCustomCategory2 = cat) } }
    )
    Spacer(modifier = Modifier.height(4.dp))
    CategorySelect(
      label = stringResource(Res.string.settings_combat_custom_category_3),
      selected = config.combatCustomCategory3,
      options = categoryOptions,
      onSelected = { cat -> RFConfig.update { it.copy(combatCustomCategory3 = cat) } }
    )
  }
}

/** One of the three extra combat-overlay columns. */
@Composable
private fun CategorySelect(
  label: String,
  selected: String,
  options: List<String>,
  onSelected: (String) -> Unit
) {
  SettingsDropdown(
    selected = selected,
    options = options,
    onSelect = onSelected,
    label = label,
    optionLabel = { option ->
      if (option.isBlank()) stringResource(Res.string.general_none)
      else CombatRankingCategory.fromString(option)?.let { stringResource(it.displayNameRes) } ?: option
    }
  )
}

/* ------------------------------------------------------------------ *
 * Performance
 * ------------------------------------------------------------------ */

@Composable
private fun PerformanceSettingsPanel(onShowDistanceHelp: () -> Unit = {}) {
  val config by RFConfig.state.collectAsState()

  SettingsSection(
    title = stringResource(Res.string.settings_performance_title),
    description = stringResource(Res.string.settings_performance_description),
    action = {
      Text(
        text = stringResource(Res.string.settings_performance_distance_help),
        color = RFColors.AccentRed,
        fontSize = 11.sp,
        modifier = Modifier.clickable { onShowDistanceHelp() }
      )
    }
  ) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
      Text(
        text = stringResource(Res.string.settings_performance_tip_label),
        color = RFColors.TextPrimary,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = stringResource(Res.string.settings_performance_tip_text),
        color = RFColors.TextSecondary,
        fontSize = 12.sp,
        lineHeight = 16.sp
      )
    }

    Spacer(modifier = Modifier.height(8.dp))

    // Master toggle: everything below is inert once the companion is off.
    PerformanceOption(
      checked = !config.performanceCompanionEnabled,
      onCheckedChange = { isChecked -> RFConfig.update { it.copy(performanceCompanionEnabled = !isChecked) } },
      label = stringResource(Res.string.settings_performance_companion_enabled),
      description = stringResource(Res.string.settings_performance_companion_enabled_desc),
      impactLabel = stringResource(Res.string.settings_performance_impact_maximum),
      impactColor = RFColors.AccentRed
    )

    Divider(color = RFColors.CardBorder, modifier = Modifier.padding(vertical = 8.dp))

    PerformanceOption(
      checked = config.performanceRaidBuffScanning,
      onCheckedChange = { isChecked -> RFConfig.update { it.copy(performanceRaidBuffScanning = isChecked) } },
      label = stringResource(Res.string.settings_performance_raid_buff_scanning),
      description = stringResource(Res.string.settings_performance_raid_buff_scanning_desc),
      impactLabel = stringResource(Res.string.settings_performance_impact_heavy),
      impactColor = RFColors.AccentRed,
      enabled = config.performanceCompanionEnabled && config.performanceRaidRosterTracking
    )

    PerformanceOption(
      checked = config.performanceBuffDebuffTracking,
      onCheckedChange = { isChecked -> RFConfig.update { it.copy(performanceBuffDebuffTracking = isChecked) } },
      label = stringResource(Res.string.settings_performance_buff_debuff_tracking),
      description = stringResource(Res.string.settings_performance_buff_debuff_tracking_desc),
      impactLabel = stringResource(Res.string.settings_performance_impact_heavy),
      impactColor = RFColors.AccentRed,
      enabled = config.performanceCompanionEnabled
    )

    PerformanceOption(
      checked = config.performanceRaidRosterTracking,
      onCheckedChange = { isChecked ->
        RFConfig.update {
          it.copy(
            performanceRaidRosterTracking = isChecked,
            // Buff scanning depends on the roster, so it goes down with it.
            performanceRaidBuffScanning = if (!isChecked) false else it.performanceRaidBuffScanning
          )
        }
      },
      label = stringResource(Res.string.settings_performance_raid_roster_tracking),
      description = stringResource(Res.string.settings_performance_raid_roster_tracking_desc),
      impactLabel = stringResource(Res.string.settings_performance_impact_medium),
      impactColor = RFColors.UpdateGold,
      enabled = config.performanceCompanionEnabled
    )

    PerformanceOption(
      checked = config.performanceDuelTracking,
      onCheckedChange = { isChecked -> RFConfig.update { it.copy(performanceDuelTracking = isChecked) } },
      label = stringResource(Res.string.settings_performance_duel_tracking),
      description = stringResource(Res.string.settings_performance_duel_tracking_desc),
      impactLabel = stringResource(Res.string.settings_performance_impact_very_light),
      impactColor = RFColors.UpdateGreen,
      enabled = config.performanceCompanionEnabled
    )

    PerformanceOption(
      checked = config.performanceTargetChangedTracking,
      onCheckedChange = { isChecked -> RFConfig.update { it.copy(performanceTargetChangedTracking = isChecked) } },
      label = stringResource(Res.string.settings_performance_target_changed_tracking),
      description = stringResource(Res.string.settings_performance_target_changed_tracking_desc),
      impactLabel = stringResource(Res.string.settings_performance_impact_very_light),
      impactColor = RFColors.UpdateGreen,
      enabled = config.performanceCompanionEnabled
    )

    PerformanceOption(
      checked = config.performanceBattleGraphEnabled,
      onCheckedChange = { isChecked -> RFConfig.update { it.copy(performanceBattleGraphEnabled = isChecked) } },
      label = stringResource(Res.string.settings_performance_battle_graph),
      description = stringResource(Res.string.settings_performance_battle_graph_desc),
      impactLabel = stringResource(Res.string.settings_performance_impact_medium),
      impactColor = RFColors.UpdateGold,
      enabled = config.performanceCompanionEnabled
    )

    Divider(color = RFColors.CardBorder, modifier = Modifier.padding(vertical = 8.dp))

    val playerCount = PlayerCacheInteractor.trackedPlayerCount

    // Event history depth: ~10 event lists per player, ~200 bytes per event, plus the
    // flat adjacency maps (9 types x players^2 / 2 x 80 bytes).
    val depth = config.performanceEventHistoryDepth
    val eventListBytes = depth.toLong() * 10 * playerCount * 200L
    val flatAdjBytes = 9L * playerCount.toLong() * (playerCount.toLong() / 2) * 80L
    SettingsIntSlider(
      label = stringResource(Res.string.settings_performance_event_history_depth),
      value = depth,
      range = 50..5000,
      onValueChange = { next -> RFConfig.update { it.copy(performanceEventHistoryDepth = next) } },
      valueColor = eventHistoryDepthColor(depth),
      description = stringResource(Res.string.settings_performance_event_history_depth_desc),
      caption = stringResource(
        Res.string.settings_performance_event_history_estimate,
        depth.toString(),
        playerCount,
        formatBytes(eventListBytes + flatAdjBytes)
      )
    )

    // Battle graph spell depth: 9 BySpell maps x depth targets x 10 spells x 80 bytes,
    // plus the same flat adjacency maps.
    val bgDepth = config.performanceBattleGraphSpellDepth
    val bgSpellBytes = 9L * bgDepth * 10L * 80L * playerCount
    val bgFlatBytes = 9L * playerCount.toLong() * (playerCount.toLong() / 2) * 80L
    SettingsIntSlider(
      label = stringResource(Res.string.settings_performance_battle_graph_spell_depth),
      value = bgDepth,
      range = 10..200,
      onValueChange = { next -> RFConfig.update { it.copy(performanceBattleGraphSpellDepth = next) } },
      valueColor = battleGraphSpellDepthColor(bgDepth),
      description = stringResource(Res.string.settings_performance_battle_graph_spell_depth_desc),
      caption = stringResource(
        Res.string.settings_performance_battle_graph_estimate,
        bgDepth,
        playerCount,
        formatBytes(bgSpellBytes + bgFlatBytes)
      )
    )
  }
}

/** Compact "B / KB / MB" rendering for the live memory estimates. */
private fun formatBytes(bytes: Long): String = when {
  bytes < 1024 -> "${bytes}B"
  bytes < 1024 * 1024 -> "${bytes / 1024}KB"
  else -> String.format("%.1fMB", bytes / (1024.0 * 1024.0))
}

/**
 * Returns a color for the event history depth value.
 * Green at ~500, orange at ~1500, red at ~3000+.
 */
private fun eventHistoryDepthColor(depth: Int): Color = when {
  depth < 500 -> RFColors.gearBlue       // safe
  depth < 1000 -> RFColors.gearGreen     // fine
  depth < 1500 -> RFColors.gearYellow    // moderate
  depth < 2500 -> RFColors.gearOrange    // heavy
  else -> RFColors.gearRed               // expensive
}

/**
 * Returns a color for the battle graph spell depth value.
 * Green at ~30, yellow at ~80, red at ~150+.
 */
private fun battleGraphSpellDepthColor(depth: Int): Color = when {
  depth <= 30 -> RFColors.gearGreen      // optimal
  depth <= 50 -> RFColors.gearBlue       // fine
  depth <= 80 -> RFColors.gearYellow     // moderate
  depth <= 150 -> RFColors.gearOrange    // heavy
  else -> RFColors.gearRed               // expensive
}

@Composable
private fun PerformanceOption(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  label: String,
  description: String,
  impactLabel: String,
  impactColor: Color,
  enabled: Boolean = true
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 2.dp),
    verticalAlignment = Alignment.Top
  ) {
    Checkbox(
      checked = checked,
      onCheckedChange = if (enabled) onCheckedChange else null,
      colors = CheckboxDefaults.colors(
        checkmarkColor = Color.White,
        checkedColor = if (enabled) RFColors.AccentRed else RFColors.TextTertiary,
        uncheckedColor = RFColors.TextTertiary
      ),
      modifier = Modifier.size(32.dp)
    )
    Spacer(modifier = Modifier.width(4.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        color = if (enabled) RFColors.TextPrimary else RFColors.TextTertiary,
        fontSize = 14.sp
      )
      Text(
        text = description,
        color = if (enabled) RFColors.TextSecondary else RFColors.TextTertiary,
        fontSize = 11.sp,
        lineHeight = 14.sp
      )
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = stringResource(Res.string.settings_performance_impact_label),
          color = RFColors.TextTertiary,
          fontSize = 10.sp
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = impactLabel,
          color = impactColor,
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold
        )
      }
    }
  }
}

@Composable
private fun PerformanceDistanceHelpDialog(onDismiss: () -> Unit) {
  RFDialog(
    title = stringResource(Res.string.performance_distance_help_title),
    onDismissRequest = onDismiss,
    showCloseButton = true,
    content = {
      Image(
        painter = painterResource(Res.drawable.game_settings_distance_info),
        contentDescription = "ArcheAge game settings showing combat info and distance filters",
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(6.dp))
      )
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = stringResource(Res.string.performance_distance_help_body),
        color = RFColors.TextPrimary,
        fontSize = 13.sp,
        lineHeight = 19.sp
      )
    },
    confirmLabel = stringResource(Res.string.general_ok),
    onConfirm = onDismiss
  )
}

/* ------------------------------------------------------------------ *
 * Rendering & memory
 * ------------------------------------------------------------------ */

@Composable
private fun RenderingBackendSettingsPanel() {
  val config by RFConfig.state.collectAsState()
  val options = listOf("DIRECTX", "OPENGL", "SOFTWARE")

  SettingsSection(
    title = stringResource(Res.string.settings_rendering_backend_title),
    description = stringResource(Res.string.settings_rendering_backend_description)
  ) {
    Text(
      text = stringResource(Res.string.settings_rendering_backend_current_format, renderApi.name),
      color = RFColors.UpdateGreen,
      fontSize = 12.sp,
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 8.dp)
    )
    SettingsDropdown(
      selected = config.renderingBackend,
      options = options,
      onSelect = { option ->
        RFConfig.update { it.copy(renderingBackend = option) }
        RenderingBackendConfig.save(option)
      },
      label = stringResource(Res.string.settings_rendering_backend_label)
    )
  }
}

@Composable
private fun RamUsagePanel() {
  SettingsSection(
    title = stringResource(Res.string.settings_ram_usage_title),
    description = stringResource(Res.string.settings_ram_usage_description)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 4.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      MemoryGraphComponent(
        modifier = Modifier.fillMaxWidth(),
        title = stringResource(Res.string.settings_ram_graph_jvm_heap)
      )
      Divider(color = RFColors.CardBorder, modifier = Modifier.padding(vertical = 8.dp))
      MemoryGraphComponent(
        modifier = Modifier.fillMaxWidth(),
        title = stringResource(Res.string.settings_ram_graph_process_memory),
        processMemory = true
      )
    }
  }
}

/* ------------------------------------------------------------------ *
 * Export
 * ------------------------------------------------------------------ */

@Composable
private fun ExportSettingsPanel(wm: WindowManager?) {
  val config by RFConfig.state.collectAsState()
  val scope = rememberCoroutineScope()
  val exportProgress by ImageExportInteractor.progress.collectAsState()
  val exportDir = getExportDirectory()
  val directorySize = remember(exportDir) {
    if (exportDir != null) getDirectorySizeBytes(exportDir) else 0L
  }

  SettingsSection(
    title = stringResource(Res.string.settings_export_title),
    description = stringResource(Res.string.settings_export_description)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(Res.string.settings_export_directory_label),
          color = RFColors.TextSecondary,
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold
        )
        Text(
          text = exportDir ?: stringResource(Res.string.settings_export_directory_not_found),
          color = if (exportDir != null) RFColors.UpdateGreen else RFColors.AccentRed,
          fontSize = 13.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = "${stringResource(Res.string.settings_export_size_label)} ${formatFileSize(directorySize)}",
          color = RFColors.TextSecondary,
          fontSize = 12.sp
        )
      }
      Button(
        onClick = {
          if (exportDir != null) {
            Desktop.getDesktop().open(File(exportDir))
            wm?.closeWindow(OverlayType.SETTINGS)
          }
        },
        colors = ButtonDefaults.buttonColors(RFColors.AccentRed),
        enabled = exportDir != null
      ) {
        Text(
          text = stringResource(Res.string.settings_export_open_folder),
          color = Color.White,
          fontWeight = FontWeight.SemiBold,
          fontSize = 13.sp
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
    Divider(color = RFColors.CardBorder)
    Spacer(modifier = Modifier.height(4.dp))

    SettingsCheckbox(
      checked = config.exportPngEnabled,
      onCheckedChange = { isChecked -> RFConfig.update { it.copy(exportPngEnabled = isChecked) } },
      label = stringResource(Res.string.settings_export_png)
    )
    SettingsCheckbox(
      checked = config.exportIncludeRawJsonLogs,
      onCheckedChange = { isChecked -> RFConfig.update { it.copy(exportIncludeRawJsonLogs = isChecked) } },
      label = stringResource(Res.string.settings_export_include_raw_json)
    )
    SettingsCheckbox(
      checked = config.exportHidePirateWhenUnranked,
      onCheckedChange = { isChecked -> RFConfig.update { it.copy(exportHidePirateWhenUnranked = isChecked) } },
      label = stringResource(Res.string.settings_export_hide_pirate)
    )
    SettingsCheckbox(
      checked = config.exportSkillBreakdownsEnabled,
      onCheckedChange = { checked -> RFConfig.update { it.copy(exportSkillBreakdownsEnabled = checked) } },
      label = stringResource(Res.string.settings_skill_breakdown_export_toggle)
    )
    SettingsDropdown(
      selected = config.exportSkillBreakdownPlayerCount.toString(),
      options = listOf("50", "100"),
      onSelect = { selected -> RFConfig.update { it.copy(exportSkillBreakdownPlayerCount = selected.toInt()) } },
      label = stringResource(Res.string.settings_skill_breakdown_player_count),
      optionLabel = { stringResource(Res.string.settings_skill_breakdown_top_performers, it) }
    )
    SettingsDropdown(
      selected = config.exportSkillBreakdownSpellCount.toString(),
      options = listOf("5", "7", "10", "15"),
      onSelect = { selected -> RFConfig.update { it.copy(exportSkillBreakdownSpellCount = selected.toInt()) } },
      label = stringResource(Res.string.settings_skill_breakdown_spell_count),
      optionLabel = { stringResource(Res.string.settings_skill_breakdown_top_spells_count, it) }
    )
    SettingsHint(
      text = stringResource(Res.string.settings_skill_breakdown_export_count, ImageExportInteractor.skillBreakdownPngCount()),
      fontSize = 11.sp,
      modifier = Modifier.padding(top = 4.dp)
    )
    Button(
      onClick = { scope.launch { ImageExportInteractor.exportSkillBreakdowns() } },
      enabled = config.exportSkillBreakdownsEnabled && !exportProgress.isExporting,
      colors = ButtonDefaults.buttonColors(RFColors.AccentRed),
      modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
    ) {
      Text(
        text = stringResource(Res.string.settings_skill_breakdown_export_now),
        color = Color.White,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp
      )
    }

    Spacer(modifier = Modifier.height(8.dp))
    Button(
      onClick = {
        scope.launch {
          val data = ImageExportInteractor.captureSnapshot()
          ImageExportInteractor.exportToPng(data)
        }
      },
      enabled = !exportProgress.isExporting,
      colors = ButtonDefaults.buttonColors(RFColors.AccentRed),
      modifier = Modifier.fillMaxWidth()
    ) {
      Text(
        text = stringResource(Res.string.settings_export_now),
        color = Color.White,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp
      )
    }

    SettingsHint(
      text = stringResource(Res.string.settings_export_storage_estimate),
      fontSize = 11.sp,
      modifier = Modifier.padding(top = 8.dp)
    )

    Spacer(modifier = Modifier.height(12.dp))
    Divider(color = RFColors.CardBorder)
    Spacer(modifier = Modifier.height(8.dp))

    SettingsGroupLabel(stringResource(Res.string.settings_export_languages_label))
    SettingsHint(
      text = stringResource(Res.string.settings_export_languages_description),
      fontSize = 12.sp,
      modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
    )
    SettingsHint(
      text = stringResource(Res.string.settings_export_spell_language_notice),
      fontSize = 11.sp,
      modifier = Modifier.padding(bottom = 6.dp)
    )

    val currentLanguage = config.preferredLanguage
    val resolvedDefaultCode = if (currentLanguage.isBlank()) AppLocale.resolveSystemDefault().code else null
    val additionalLanguages = remember(config.exportPngLanguages) {
      config.exportPngLanguages.split(',').filter { it.isNotBlank() }.toSet()
    }
    AppLocale.ENTRIES.forEach { entry ->
      val isCurrent = entry.code == currentLanguage || (resolvedDefaultCode != null && entry.code == resolvedDefaultCode)
      SettingsCheckbox(
        checked = isCurrent || entry.code in additionalLanguages,
        onCheckedChange = { checked ->
          if (!isCurrent) {
            RFConfig.update { current ->
              val selected = current.exportPngLanguages.split(',')
                .filter { it.isNotBlank() }
                .toMutableSet()
              if (checked) selected += entry.code else selected -= entry.code
              current.copy(exportPngLanguages = selected.sorted().joinToString(","))
            }
          }
        },
        label = if (isCurrent) "${entry.nativeLabel} (${stringResource(Res.string.settings_export_language_current)})"
        else entry.nativeLabel,
        enabled = !isCurrent
      )
    }
  }
}

private enum class ExportBackgroundOption(
  val key: String,
  val thumbnailPath: String?
) {
  REOKY("REOKY", "drawable/reoky_wallpaper_thumb.png"),
  SPAGUETTI("SPAGUETTI", "drawable/spaguetti_wallpaper_thumb.png"),
  SPACEA("SPACEA", "drawable/spacea_wallpaper_thumb.png"),
  BROOKLYYN("BROOKLYYN", "drawable/brooklyyn_wallpaper_thumb.png"),
  SOLID_COLOR("SOLID_COLOR", null),
  CUSTOM("CUSTOM", null)
}

@Composable
private fun ExportBackgroundSettingsPanel(wm: WindowManager?) {
  val config by RFConfig.state.collectAsState()
  val customPickerTitle = stringResource(Res.string.settings_export_background_picker_title)
  val customPickerFilter = stringResource(Res.string.settings_export_background_picker_filter)
  val customInvalidFileMessage = stringResource(Res.string.settings_export_background_invalid_file)
  val customResolutionMessage = stringResource(Res.string.settings_export_background_resolution_error)
  val customMessageTitle = stringResource(Res.string.settings_export_background_custom)
  val customFile = remember(config.exportCustomBackgroundPath) {
    config.exportCustomBackgroundPath.takeIf { it.isNotBlank() }?.let(::File)
  }
  val customImage = remember(customFile) {
    customFile?.takeIf { it.isFile }?.let { runCatching { ImageIO.read(it) }.getOrNull() }
  }

  // Fall back to a stock background if the custom PNG disappeared.
  LaunchedEffect(config.exportBackgroundSelection, config.exportCustomBackgroundPath) {
    if (config.exportBackgroundSelection == ExportBackgroundOption.CUSTOM.key &&
      (customFile == null || customImage == null)
    ) {
      RFConfig.update { it.copy(exportBackgroundSelection = ExportBackgroundOption.REOKY.key, exportCustomBackgroundPath = "") }
    }
  }

  SettingsSection(
    title = stringResource(Res.string.settings_export_background_title),
    description = stringResource(Res.string.settings_export_background_description)
  ) {
    SettingsHint(
      text = stringResource(Res.string.settings_export_background_note),
      fontSize = 11.sp
    )
    Spacer(modifier = Modifier.height(10.dp))

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      ExportBackgroundOption.entries.chunked(2).forEach { row ->
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          row.forEach { option ->
            ExportBackgroundCard(
              option = option,
              selected = config.exportBackgroundSelection == option.key,
              customImage = customImage,
              customFileName = customFile?.name,
              solidColor = Color(config.exportBackgroundColor),
              dimness = config.exportBackgroundDimness,
              modifier = Modifier.weight(1f),
              onClick = {
                when (option) {
                  ExportBackgroundOption.CUSTOM -> {
                    // Swing file choosers must not sit behind this always-on-top overlay.
                    wm?.closeWindow(OverlayType.SETTINGS)
                    chooseCustomExportBackground(
                      title = customPickerTitle,
                      filterDescription = customPickerFilter,
                      invalidFileMessage = customInvalidFileMessage,
                      resolutionMessage = customResolutionMessage
                    ) { path, error ->
                      CoroutineScope(Dispatchers.Main).launch {
                        if (path != null) {
                          RFConfig.update { it.copy(exportBackgroundSelection = option.key, exportCustomBackgroundPath = path) }
                        }
                        if (error != null) messageBox(customMessageTitle, error)
                        wm?.openWindow(OverlayType.SETTINGS)
                      }
                    }
                  }
                  else -> RFConfig.update {
                    it.copy(exportBackgroundSelection = option.key, exportCustomBackgroundPath = "")
                  }
                }
              }
            )
          }
        }
      }
    }

    if (config.exportBackgroundSelection == ExportBackgroundOption.SOLID_COLOR.key) {
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = stringResource(Res.string.settings_export_background_color),
        color = RFColors.TextPrimary,
        fontSize = 14.sp
      )
      ColorSliderComponent(
        color = config.exportBackgroundColor,
        onColorChange = { color -> RFConfig.update { it.copy(exportBackgroundColor = color) } }
      )
    }

    SettingsSlider(
      label = stringResource(Res.string.settings_export_background_dimness),
      value = config.exportBackgroundDimness,
      onValueChange = { value -> RFConfig.update { it.copy(exportBackgroundDimness = value.coerceIn(0f, MAX_EXPORT_BACKGROUND_DIMNESS)) } },
      valueRange = 0f..MAX_EXPORT_BACKGROUND_DIMNESS,
      modifier = Modifier.padding(top = 8.dp)
    )
  }
}

@Composable
private fun ExportBackgroundCard(
  option: ExportBackgroundOption,
  selected: Boolean,
  customImage: BufferedImage?,
  customFileName: String?,
  solidColor: Color,
  dimness: Float,
  modifier: Modifier,
  onClick: () -> Unit
) {
  val border = if (selected) RFColors.AccentRed else RFColors.CardBorder
  Surface(
    modifier = modifier
      .border(2.dp, border, RoundedCornerShape(8.dp))
      .clickable(onClick = onClick),
    color = RFColors.BadgeBackground,
    shape = RoundedCornerShape(8.dp)
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(82.dp),
        contentAlignment = Alignment.Center
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          when {
            option.thumbnailPath != null -> Image(
              painter = painterResource(option.thumbnailPainter()),
              contentDescription = null,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize()
            )
            option == ExportBackgroundOption.SOLID_COLOR -> Box(
              modifier = Modifier
                .fillMaxSize()
                .background(solidColor)
            )
            option == ExportBackgroundOption.CUSTOM -> CustomBackgroundStatusPreview(
              applied = customImage != null,
              fileName = customFileName,
              dimensions = customImage?.let { "${it.width} x ${it.height}" }
            )
            else -> Box(
              modifier = Modifier
                .fillMaxSize()
                .background(RFColors.CardBackground)
            )
          }
          Canvas(modifier = Modifier.fillMaxSize()) {
            clipRect(left = size.width / 2f) {
              drawRect(Color.Black.copy(alpha = dimness.coerceIn(0f, MAX_EXPORT_BACKGROUND_DIMNESS)))
            }
          }
        }
      }
      Text(
        text = option.label(),
        color = RFColors.TextPrimary,
        fontSize = 12.sp,
        modifier = Modifier.padding(vertical = 6.dp)
      )
    }
  }
}

private fun ExportBackgroundOption.thumbnailPainter() = when (this) {
  ExportBackgroundOption.REOKY -> Res.drawable.reoky_wallpaper_thumb
  ExportBackgroundOption.SPAGUETTI -> Res.drawable.spaguetti_wallpaper_thumb
  ExportBackgroundOption.SPACEA -> Res.drawable.spacea_wallpaper_thumb
  ExportBackgroundOption.BROOKLYYN -> Res.drawable.brooklyyn_wallpaper_thumb
  else -> Res.drawable.reoky_wallpaper_thumb
}

@Composable
private fun ExportBackgroundOption.label(): String = when (this) {
  ExportBackgroundOption.REOKY -> stringResource(Res.string.settings_export_background_reoky)
  ExportBackgroundOption.SPAGUETTI -> stringResource(Res.string.settings_export_background_spaguetti)
  ExportBackgroundOption.SPACEA -> stringResource(Res.string.settings_export_background_spacea)
  ExportBackgroundOption.BROOKLYYN -> stringResource(Res.string.settings_export_background_brooklyyn)
  ExportBackgroundOption.SOLID_COLOR -> stringResource(Res.string.settings_export_background_solid)
  ExportBackgroundOption.CUSTOM -> stringResource(Res.string.settings_export_background_custom)
}

@Composable
private fun CustomBackgroundStatusPreview(
  applied: Boolean,
  fileName: String?,
  dimensions: String?
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(if (applied) RFColors.UpdateGreen.copy(alpha = 0.25f) else Color(0xFF555555)),
    contentAlignment = Alignment.Center
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        stringResource(if (applied) Res.string.settings_export_background_applied_icon else Res.string.settings_export_background_missing_icon),
        color = if (applied) RFColors.UpdateGreen else RFColors.TextSecondary,
        fontSize = 32.sp,
        fontWeight = FontWeight.Bold
      )
      Text(
        text = fileName ?: stringResource(Res.string.settings_export_background_custom),
        color = RFColors.TextPrimary,
        fontSize = 10.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 4.dp),
        textAlign = TextAlign.Center
      )
      if (dimensions != null) Text(dimensions, color = RFColors.TextSecondary, fontSize = 9.sp)
    }
  }
}

private fun chooseCustomExportBackground(
  title: String,
  filterDescription: String,
  invalidFileMessage: String,
  resolutionMessage: String,
  onResult: (String?, String?) -> Unit
) {
  Thread {
    val chooser = javax.swing.JFileChooser()
    chooser.dialogTitle = title
    chooser.fileFilter = FileNameExtensionFilter(filterDescription, "png")
    if (showFileChooserTopmost(chooser) != javax.swing.JFileChooser.APPROVE_OPTION) {
      onResult(null, null)
      return@Thread
    }
    val file = chooser.selectedFile
    val image = runCatching { ImageIO.read(file) }.getOrNull()
    if (!file.isFile || image == null) {
      onResult(null, invalidFileMessage)
    } else if (image.width < 2000 || image.height < 2000) {
      onResult(null, resolutionMessage)
    } else {
      onResult(file.absolutePath, null)
    }
  }.start()
}

/* ------------------------------------------------------------------ *
 * Seed table
 * ------------------------------------------------------------------ */

@Composable
private fun SeedTableSettingsPanel(wm: WindowManager? = null) {
  val status by SeedTableInteractor.status.collectAsState()

  SettingsSection(
    title = stringResource(Res.string.settings_seed_table_title),
    description = stringResource(Res.string.settings_seed_table_description)
  ) {
    when (val s = status) {
      is SeedTableStatus.None -> Text(
        text = stringResource(Res.string.settings_seed_table_none),
        color = RFColors.TextSecondary,
        fontSize = 13.sp
      )
      is SeedTableStatus.Applied -> {
        val days = s.ageMs / (24 * 60 * 60 * 1000)
        val hours = (s.ageMs % (24 * 60 * 60 * 1000)) / (60 * 60 * 1000)
        val createdDate = SimpleDateFormat("MMM d, yyyy", getDefault()).format(java.util.Date(System.currentTimeMillis() - s.ageMs))
        val dateStr = String.format(stringResource(Res.string.settings_seed_table_date_format), createdDate, days, hours)
        Text(
          text = String.format(stringResource(Res.string.settings_seed_table_applied), s.playerCount, dateStr),
          color = if (s.isStale) RFColors.AccentRed else RFColors.UpdateGreen,
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Button(
        onClick = {
          wm?.closeWindow(OverlayType.SETTINGS)
          SeedTableInteractor.showExportFileChooser { file ->
            SeedTableInteractor.exportSeedTable(file)
            wm?.openWindow(OverlayType.SETTINGS)
          }
        },
        colors = ButtonDefaults.buttonColors(RFColors.AccentRed),
        modifier = Modifier.weight(1f)
      ) {
        Text(
          text = stringResource(Res.string.settings_seed_table_export),
          color = Color.White,
          fontWeight = FontWeight.SemiBold,
          fontSize = 13.sp
        )
      }
      Button(
        onClick = {
          wm?.closeWindow(OverlayType.SETTINGS)
          SeedTableInteractor.showImportFileChooser { file ->
            SeedTableInteractor.importSeedTable(file)
            wm?.openWindow(OverlayType.SETTINGS)
          }
        },
        colors = ButtonDefaults.buttonColors(RFColors.CardBorder),
        modifier = Modifier.weight(1f)
      ) {
        Text(
          text = stringResource(Res.string.settings_seed_table_import),
          color = RFColors.TextPrimary,
          fontWeight = FontWeight.SemiBold,
          fontSize = 13.sp
        )
      }
      if (status is SeedTableStatus.Applied) {
        Button(
          onClick = { SeedTableInteractor.removeSeedTable() },
          colors = ButtonDefaults.buttonColors(Color(0xFFB71C1C)),
          modifier = Modifier.weight(1f)
        ) {
          Text(
            text = stringResource(Res.string.settings_seed_table_remove),
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
          )
        }
      }
    }
  }
}

/* ------------------------------------------------------------------ *
 * Character, game data & language
 * ------------------------------------------------------------------ */

@Composable
private fun CharacterDisplayPanel() {
  val config by RFConfig.state.collectAsState()
  SettingsSection(
    title = stringResource(Res.string.settings_character_title),
    description = stringResource(Res.string.settings_character_description)
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      TextField(
        value = config.playerName,
        onValueChange = { newValue ->
          RFConfig.update { config ->
            val newPlayerName = newValue.lowercase(getDefault())
              .replaceFirstChar { if (it.isLowerCase()) it.titlecase(getDefault()) else it.toString() }
            config.copy(playerName = newPlayerName)
          }
        },
        textStyle = TextStyle(
          textAlign = TextAlign.Center,
          fontSize = 20.sp,
          color = RFColors.TextPrimary
        ),
        singleLine = true,
        maxLines = 1,
        placeholder = { Text(stringResource(Res.string.settings_name_placeholder), color = RFColors.TextTertiary) },
        colors = TextFieldDefaults.textFieldColors(
          textColor = RFColors.TextPrimary,
          backgroundColor = Color(0xFF1E1E1E),
          focusedIndicatorColor = RFColors.AccentRed,
          unfocusedIndicatorColor = RFColors.CardBorder,
          placeholderColor = RFColors.TextTertiary,
          cursorColor = RFColors.AccentRed
        ),
        modifier = Modifier.width(220.dp)
      )

      Spacer(modifier = Modifier.height(12.dp))

      val factionOptions = Faction.entries.filter { it != Faction.UNKNOWN }.map { it.value }
      Row(
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth()
      ) {
        factionOptions.forEach { option ->
          Row(
            modifier = Modifier
              .padding(horizontal = 6.dp)
              .clickable { RFConfig.update { it.copy(playerFaction = option) } },
            verticalAlignment = Alignment.CenterVertically
          ) {
            RadioButton(
              selected = (option == config.playerFaction),
              onClick = { RFConfig.update { it.copy(playerFaction = option) } },
              colors = RadioButtonDefaults.colors(
                selectedColor = RFColors.AccentRed,
                unselectedColor = RFColors.TextTertiary
              )
            )
            Text(
              text = option,
              color = RFColors.TextPrimary,
              fontSize = 14.sp,
              modifier = Modifier.padding(start = 4.dp)
            )
          }
        }
      }
    }
  }
}

/** Where the game data lives, plus the shortcuts that configure the companion. */
@Composable
private fun DataSourcingPanel(wm: WindowManager?) {
  val config by RFConfig.state.collectAsState()

  SettingsSection(
    title = stringResource(Res.string.settings_data_sourcing_title),
    description = stringResource(Res.string.settings_data_sourcing_description)
  ) {
    if (config.defaultArcheRageDirectory.isNotBlank()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = stringResource(Res.string.settings_arche_rage_directory_label),
          color = RFColors.TextSecondary,
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = config.defaultArcheRageDirectory,
          color = RFColors.UpdateGreen,
          fontSize = 13.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f, fill = false)
        )
      }
    } else {
      Text(
        text = stringResource(Res.string.settings_specify_directory_hint),
        color = RFColors.AccentRed,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center
      )
    }

    Spacer(modifier = Modifier.height(12.dp))

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      Button(
        onClick = { wm?.openWindow(OverlayType.COMPANION) },
        colors = ButtonDefaults.buttonColors(RFColors.AccentRed),
        modifier = Modifier.weight(1f)
      ) {
        Text(
          text = stringResource(Res.string.settings_lua_companion_options),
          maxLines = 1,
          color = Color.White,
          fontWeight = FontWeight.SemiBold
        )
      }
      Button(
        onClick = { wm?.openWindow(OverlayType.ABOUT) },
        colors = ButtonDefaults.buttonColors(RFColors.CardBorder),
        modifier = Modifier.weight(1f)
      ) {
        Text(
          text = stringResource(Res.string.general_about),
          maxLines = 1,
          color = RFColors.TextPrimary,
          fontWeight = FontWeight.SemiBold
        )
      }
    }
  }
}

@Composable
private fun LanguagePanel() {
  val config by RFConfig.state.collectAsState()

  SettingsSection(
    title = stringResource(Res.string.settings_language_label),
    description = stringResource(Res.string.settings_language_restart_notice)
  ) {
    SettingsDropdown(
      selected = AppLocale.entryFor(config.preferredLanguage),
      options = listOf(AppLocale.SYSTEM_DEFAULT) + AppLocale.ENTRIES,
      onSelect = { entry ->
        RFConfig.update { current ->
          val cleanedLanguages = current.exportPngLanguages.split(',')
            .filter { it.isNotBlank() && it != entry.code }
            .joinToString(",")
          current.copy(
            preferredLanguage = entry.code,
            exportPngLanguages = cleanedLanguages
          )
        }
      },
      optionLabel = { it.nativeLabel }
    )
  }
}

/* ------------------------------------------------------------------ *
 * About / updates
 * ------------------------------------------------------------------ */

@Composable
private fun VersionPanel(onAboutOffset: (Int) -> Unit = {}) {
  val currentVersion = AppGlobals.APP_VERSION
  var updateStatus by remember { mutableStateOf<UpdateStatus>(UpdateStatus.Idle) }
  var downloadStatus by remember { mutableStateOf<DownloadStatus?>(null) }
  val scope = rememberCoroutineScope()
  val config by RFConfig.state.collectAsState()
  val pendingUpdate by UpdateHelper.pendingUpdate.collectAsState()

  val hasUpdate = updateStatus is UpdateStatus.Available || pendingUpdate != null
  val sectionBorderColor = rememberSectionPulse(hasUpdate)

  SettingsSection(
    title = stringResource(Res.string.settings_about_title),
    description = stringResource(Res.string.settings_about_github_note),
    borderColor = sectionBorderColor,
    modifier = Modifier.onGloballyPositioned { coordinates ->
      onAboutOffset(coordinates.positionInParent().y.roundToInt())
    }
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = stringResource(Res.string.settings_auto_update_toggle),
        color = RFColors.TextSecondary,
        fontSize = 13.sp
      )
      Switch(
        checked = config.autoUpdateEnabled,
        onCheckedChange = { RFConfig.update { it.copy(autoUpdateEnabled = it.autoUpdateEnabled.not()) } },
        colors = SwitchDefaults.colors(
          checkedThumbColor = Color.White,
          checkedTrackColor = RFColors.AccentRed,
          uncheckedThumbColor = RFColors.TextTertiary,
          uncheckedTrackColor = RFColors.BadgeBackground
        )
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = stringResource(Res.string.settings_about_version_label),
            color = RFColors.TextSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = currentVersion,
            color = RFColors.TextPrimary,
            fontSize = 13.sp
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
        when (val status = updateStatus) {
          is UpdateStatus.Available -> Text(
            text = stringResource(Res.string.settings_update_available, status.updateInfo.version),
            color = RFColors.UpdateGreen,
            fontSize = 12.sp
          )
          is UpdateStatus.Checking -> Text(
            text = stringResource(Res.string.settings_update_checking),
            color = RFColors.TextSecondary,
            fontSize = 12.sp
          )
          is UpdateStatus.UpToDate -> Text(
            text = stringResource(Res.string.settings_update_up_to_date),
            color = RFColors.TextSecondary,
            fontSize = 12.sp
          )
          is UpdateStatus.Error -> Text(
            text = stringResource(Res.string.settings_update_check_failed),
            color = RFColors.AccentRed,
            fontSize = 12.sp
          )
          is UpdateStatus.Idle -> {}
        }

        val ds = downloadStatus
        if (ds != null) {
          Spacer(modifier = Modifier.height(6.dp))
          when (ds) {
            is DownloadStatus.Progress -> {
              LinearProgressIndicator(
                progress = ds.percent / 100f,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(4.dp),
                color = RFColors.AccentRed,
                backgroundColor = RFColors.BadgeBackground
              )
              Spacer(modifier = Modifier.height(2.dp))
              val downloadedStr = formatFileSize(ds.bytesDownloaded)
              val totalStr = if (ds.totalBytes > 0) formatFileSize(ds.totalBytes) else "?"
              Text(
                // String.format on purpose: compose's resource formatter only handles
                // %N$d/%N$s and passes a literal %% through unescaped (would render "%%").
                text = String.format(stringResource(Res.string.settings_update_downloading), ds.percent.toInt(), downloadedStr, totalStr),
                color = RFColors.TextSecondary,
                fontSize = 11.sp
              )
            }
            is DownloadStatus.Verifying -> Text(
              text = stringResource(Res.string.settings_update_verifying),
              color = RFColors.TextSecondary,
              fontSize = 11.sp
            )
            is DownloadStatus.Installing -> Text(
              text = stringResource(Res.string.settings_update_installing),
              color = RFColors.UpdateGreen,
              fontSize = 11.sp
            )
            is DownloadStatus.Error -> Text(
              text = stringResource(Res.string.settings_update_download_failed, ds.message),
              color = RFColors.AccentRed,
              fontSize = 11.sp
            )
            is DownloadStatus.Success -> Text(
              text = stringResource(Res.string.settings_update_install_complete),
              color = RFColors.UpdateGreen,
              fontSize = 11.sp
            )
            is DownloadStatus.Cancelled -> Text(
              text = stringResource(Res.string.settings_update_cancelled),
              color = RFColors.TextSecondary,
              fontSize = 11.sp
            )
          }
        }
      }

      // "Download & Install" while an update is waiting, "Check for Updates" otherwise.
      if (updateStatus is UpdateStatus.Available && downloadStatus == null) {
        Button(
          onClick = {
            val info = (updateStatus as UpdateStatus.Available).updateInfo
            downloadStatus = DownloadStatus.Progress(0f, 0L, 0L)
            scope.launch(Dispatchers.IO) {
              val result = UpdateDownloaderHelper.downloadAndInstall(info) { status ->
                scope.launch(Dispatchers.Main) { downloadStatus = status }
              }
              scope.launch(Dispatchers.Main) {
                downloadStatus = result
                if (result is DownloadStatus.Success || result is DownloadStatus.Installing) {
                  // MSI runs in its own process — exit now so it can replace files.
                  // The updater thread in UpdateDownloader relaunches after install.
                  delay(500) // brief pause so the user sees "Installing..."
                  exitProcess(0)
                }
              }
            }
          },
          colors = ButtonDefaults.buttonColors(RFColors.AccentRed)
        ) {
          Text(
            text = stringResource(Res.string.settings_update_download_install_button),
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
          )
        }
      } else if (downloadStatus is DownloadStatus.Progress || downloadStatus is DownloadStatus.Verifying) {
        Button(
          onClick = { UpdateDownloaderHelper.cancel() },
          colors = ButtonDefaults.buttonColors(RFColors.TextTertiary)
        ) {
          Text(
            text = stringResource(Res.string.general_cancel),
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
          )
        }
      } else {
        Button(
          onClick = {
            updateStatus = UpdateStatus.Checking
            downloadStatus = null
            scope.launch(Dispatchers.IO) {
              UpdateHelper.checkForUpdates { status ->
                scope.launch(Dispatchers.Main) { updateStatus = status }
              }
            }
          },
          colors = ButtonDefaults.buttonColors(RFColors.AccentRed),
          enabled = downloadStatus == null ||
            downloadStatus is DownloadStatus.Error ||
            downloadStatus is DownloadStatus.Success ||
            downloadStatus is DownloadStatus.Cancelled
        ) {
          Text(
            text = stringResource(Res.string.settings_about_check_updates_button),
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
          )
        }
      }
    }

    if (updateStatus is UpdateStatus.Available) {
      Spacer(modifier = Modifier.height(8.dp))
      val releaseUrl = (updateStatus as UpdateStatus.Available).updateInfo.releaseUrl
      Text(
        text = releaseUrl,
        color = RFColors.LinkBlue,
        fontSize = 12.sp,
        modifier = Modifier.clickable {
          if (Desktop.isDesktopSupported()) {
            Desktop.getDesktop().browse(java.net.URI(releaseUrl))
          }
        }
      )

      val releaseNotes = (updateStatus as UpdateStatus.Available).updateInfo.releaseNotes
      PatchNotesComponent(releaseNotes)
    }
  }
}

/* ------------------------------------------------------------------ *
 * Session status & maintenance
 * ------------------------------------------------------------------ */

@Composable
private fun CrashRecoveryBanner() {
  val sessionTitle = AppState.crashRecoverySessionTitle
  val dismissed by AppState.crashRecoveryDismissed.collectAsState()
  if (sessionTitle == null || dismissed) return

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 6.dp),
    shape = RoundedCornerShape(10.dp),
    color = RFColors.AccentRed.copy(alpha = 0.12f),
    border = BorderStroke(1.dp, RFColors.AccentRed.copy(alpha = 0.4f))
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(Res.string.settings_crash_recovery_title),
          color = RFColors.AccentRed,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = stringResource(Res.string.settings_crash_recovery_message),
          color = RFColors.TextSecondary,
          fontSize = 12.sp
        )
      }
      TextButton(onClick = { AppState.dismissCrashRecovery() }) {
        Text(
          text = stringResource(Res.string.general_ok),
          color = RFColors.AccentRed,
          fontWeight = FontWeight.SemiBold
        )
      }
    }
  }
}

@Composable
private fun RecordingSessionPanel(config: ConfigEntity, onRequestAbortConfirm: () -> Unit = {}) {
  val mode = if (config.allowPVEDamage) "PvE" else "PvP"
  var elapsedSeconds by remember { mutableStateOf(0L) }

  LaunchedEffect(config.lastSessionStart) {
    while (config.lastSessionStart > 0) {
      elapsedSeconds = (System.currentTimeMillis() - config.lastSessionStart) / 1000
      delay(1000)
    }
  }

  val timeStr = String.format("%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)

  SettingsSection(
    title = stringResource(Res.string.settings_recording_session_title),
    description = stringResource(Res.string.settings_recording_session_description_format, config.lastSessionTitle)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(Res.string.settings_recording_session_type_format, config.lastSessionType, mode),
          color = RFColors.TextPrimary,
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium
        )
        Text(
          text = stringResource(Res.string.settings_recording_session_duration_format, timeStr),
          color = RFColors.TextSecondary,
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium
        )
      }
      TextButton(onClick = { onRequestAbortConfirm() }) {
        Text(
          text = stringResource(Res.string.settings_recording_session_abort),
          color = RFColors.AccentRed,
          fontWeight = FontWeight.SemiBold,
          fontSize = 13.sp
        )
      }
      Button(
        onClick = {
          PlayerCacheInteractor.stopSession()
          val currentSessionStart = RFConfig.state.value.lastSessionStart
          RFConfig.update { it.copy(lastSessionStart = 0L, previousSessionStart = currentSessionStart) }
        },
        colors = ButtonDefaults.buttonColors(RFColors.AccentRed)
      ) {
        Text(
          text = stringResource(Res.string.settings_recording_session_stop),
          color = Color.White,
          fontWeight = FontWeight.SemiBold,
          fontSize = 13.sp
        )
      }
    }
  }
}

/** Recovery and Uninstall — the two things you only ever reach for deliberately. */
@Composable
private fun MaintenancePanel(
  onRecoveryConfirm: () -> Unit,
  onUninstallConfirm: () -> Unit
) {
  SettingsSection(title = stringResource(Res.string.settings_maintenance_title)) {
    SettingsActionRow(
      description = stringResource(Res.string.settings_recovery_description),
      buttonLabel = stringResource(Res.string.settings_recovery_button),
      buttonColor = RFColors.CardBorder,
      buttonTextColor = RFColors.TextPrimary,
      onAction = onRecoveryConfirm
    )
    Divider(color = RFColors.CardBorder, modifier = Modifier.padding(vertical = 12.dp))
    SettingsActionRow(
      description = stringResource(Res.string.settings_uninstall_description),
      buttonLabel = stringResource(Res.string.settings_uninstall_button),
      buttonColor = Color(0xFFB71C1C),
      buttonTextColor = Color.White,
      onAction = onUninstallConfirm
    )
  }
}

@Preview
@Composable
fun PreviewSettings() {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black)
  ) {
    SettingsOverlay()
  }
}
