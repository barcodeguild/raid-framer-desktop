@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.reoky.raidframer.ui.overlay

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.StringResource
import com.reoky.raidframer.core.definitions.SpecType
import com.reoky.raidframer.core.definitions.findDebuffById
import com.reoky.raidframer.core.definitions.findDebuffByName
import com.reoky.raidframer.core.definitions.localizedDisplayNameRes
import com.reoky.raidframer.core.definitions.sortedByDisplayOrder
import com.reoky.raidframer.core.database.lifetimeTotalCCDelivered
import com.reoky.raidframer.core.database.lifetimeTotalDamage
import com.reoky.raidframer.core.database.lifetimeTotalHealing
import com.reoky.raidframer.core.helpers.RFColors
import com.reoky.raidframer.core.helpers.humanReadableAbbreviation
import com.reoky.raidframer.core.helpers.factionHighlightColor
import com.reoky.raidframer.core.interactor.PlayerCacheInteractor
import com.reoky.raidframer.core.model.Faction
import com.reoky.raidframer.core.model.PlayerCard
import com.reoky.raidframer.core.model.pvpPerformancePoints
import com.reoky.raidframer.ui.LocalDragLock
import com.reoky.raidframer.ui.OverlayType
import com.reoky.raidframer.ui.WindowManager
import com.reoky.raidframer.ui.component.TitleBarComponent
import com.reoky.raidframer.core.helpers.skillTreeIconPainterFor
import com.reoky.raidframer.ui.component.titleBarCaptureActions
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import raid_framer_desktop.composeapp.generated.resources.Res
import raid_framer_desktop.composeapp.generated.resources.haranyan_emblem
import raid_framer_desktop.composeapp.generated.resources.haranyan_standard_large
import raid_framer_desktop.composeapp.generated.resources.nuian_emblem
import raid_framer_desktop.composeapp.generated.resources.nuian_standard_large
import raid_framer_desktop.composeapp.generated.resources.pirate_emblem
import raid_framer_desktop.composeapp.generated.resources.pirate_standard_large
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_cc
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_damage
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_dashboard
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_selected_share
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_comparison
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_gear_score
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_unknown_spec
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_stat_session
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_stat_lifetime
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_activity_normalize
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_activity_normalize_hint
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_activity_normalize_on
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_filter_all
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_filter_faction
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_filter_guild
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_per_minute
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_empty
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_empty_title
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_factions
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_haranya
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_heals
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_no_players_match
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_no_spells
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_nuia
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_players
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_pirates
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_prior_sessions
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_search
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_search_spells
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_refresh_in
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_title
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_previous_page
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_next_page
import raid_framer_desktop.composeapp.generated.resources.skill_breakdowns_page_format
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_buffs
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_debuffs
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_charms
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_distress
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_silence
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_glider
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_items
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_potions
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_kills
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_deaths
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_total_damage_taken
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_total_heals_received
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_kills_most_damage
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_kills_killing_blow
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_tiger_strikes
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_freezes
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_trips
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_bubbles
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_bracings
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_shield_strip
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_weapon_disables
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_potion_disables
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_bd_glider
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_crystal_wings
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_glider_disables
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_provoked
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_stillness_cleanses
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_stillness_dispels
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_stillness_charms_cleansed
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_stillness_most_affected
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_stillness_avg_affected
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_stillness_least_affected
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_defiance
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_garden_defiance
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_purges
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_sac_dances
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_deep_tranquility
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_throw_dagger
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_stuns
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_staggers
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_petrification
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_absorb_lifeforce
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_corrosive_barrage
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_blinded_by_crows
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_mist_sunder
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_regular_sunder
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_protective_wings
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_courageous_action
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_mana_barrier
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_revive

private enum class BreakdownTab { PLAYERS, FACTIONS }

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SkillBreakdownsOverlay(wm: WindowManager?, window: androidx.compose.ui.awt.ComposeWindow? = null) {
  val dragLock = LocalDragLock.current
  val players by PlayerCacheInteractor.skillBreakdownPlayers.collectAsState()
  val latestPlayers = rememberUpdatedState(players)
  var displayedPlayers by remember { mutableStateOf(players) }
  var refreshIntervalSeconds by remember { mutableStateOf(15) }
  var refreshCountdownSeconds by remember { mutableStateOf(15) }
  var refreshTimerGeneration by remember { mutableStateOf(0) }
  var normalizeByActivity by remember { mutableStateOf(false) }
  var selectedPlayerName by remember { mutableStateOf<String?>(null) }
  var rotatingStatIndex by remember { mutableStateOf(0) }
  var dashboardPage by remember { mutableStateOf(0) }
  var tab by remember { mutableStateOf(BreakdownTab.PLAYERS) }
  var metric by remember { mutableStateOf(PlayerCacheInteractor.SkillBreakdownMetric.DAMAGE) }
  var query by remember { mutableStateOf("") }
  var factionQuery by remember { mutableStateOf("") }
  var guildFilter by remember { mutableStateOf("") }
  var factionFilter by remember { mutableStateOf("") }
  var guildFilterExpanded by remember { mutableStateOf(false) }
  var factionFilterExpanded by remember { mutableStateOf(false) }
  var searchFocused by remember { mutableStateOf(false) }
  var dropdownVisible by remember { mutableStateOf(false) }
  var selectionHold by remember { mutableStateOf(false) }
  var selectedIndex by remember { mutableStateOf(-1) }
  var factionTotals by remember { mutableStateOf(emptyList<PlayerCacheInteractor.SkillFactionTotals>()) }
  var priorTotals by remember { mutableStateOf<com.reoky.raidframer.core.database.PlayerSessionTotalsEntity?>(null) }
  var priorLoading by remember { mutableStateOf(false) }
  var overlayOrigin by remember { mutableStateOf(Offset.Zero) }
  var playerSearchBounds by remember { mutableStateOf<Rect?>(null) }
  var playerSuggestionsBounds by remember { mutableStateOf<Rect?>(null) }
  var factionSearchBounds by remember { mutableStateOf<Rect?>(null) }
  val scope = rememberCoroutineScope()
  val focusManager = LocalFocusManager.current
  val playerListState = rememberLazyListState()
  var currentTimeMillis by remember { mutableStateOf(System.currentTimeMillis()) }

  LaunchedEffect(Unit) {
    while (true) {
      delay(15_000)
      currentTimeMillis = System.currentTimeMillis()
    }
  }
  LaunchedEffect(Unit) {
    while (true) {
      delay(15_000)
      rotatingStatIndex++
    }
  }
  LaunchedEffect(refreshIntervalSeconds, refreshTimerGeneration) {
    refreshCountdownSeconds = refreshIntervalSeconds
    while (true) {
      delay(1_000)
      if (refreshCountdownSeconds <= 1) {
        displayedPlayers = latestPlayers.value.sortedByDescending { it.pvpPerformancePoints() }
        refreshCountdownSeconds = refreshIntervalSeconds
      } else {
        refreshCountdownSeconds--
      }
    }
  }
  LaunchedEffect(players) {
    if (displayedPlayers.isEmpty() && players.isNotEmpty()) {
      displayedPlayers = players.sortedByDescending { it.pvpPerformancePoints() }
      refreshCountdownSeconds = refreshIntervalSeconds
    }
  }
  LaunchedEffect(displayedPlayers) {
    if (displayedPlayers.isNotEmpty() && displayedPlayers.none { it.name == selectedPlayerName }) {
      selectedPlayerName = displayedPlayers.first().name
    }
  }

  fun refreshPlayers() {
    displayedPlayers = latestPlayers.value.sortedByDescending { it.pvpPerformancePoints() }
    refreshCountdownSeconds = refreshIntervalSeconds
    refreshTimerGeneration++
  }

  fun syncDragLock() {
    dragLock.value = dropdownVisible || searchFocused || selectionHold
  }

  fun selectPlayer(name: String) {
    selectedPlayerName = name
    query = ""
    dropdownVisible = false
    searchFocused = false
    focusManager.clearFocus()
    selectionHold = true
    syncDragLock()
    scope.launch {
      delay(150)
      selectionHold = false
      syncDragLock()
    }
    scope.launch { playerListState.animateScrollToItem(0) }
  }

  val visiblePlayers = remember(displayedPlayers, query, guildFilter, factionFilter) {
    displayedPlayers.filter { player ->
      player.name.contains(query.trim(), ignoreCase = true) &&
        (guildFilter.isBlank() || player.lastKnownGuild.equals(guildFilter, ignoreCase = true)) &&
        (factionFilter.isBlank() || player.lastKnownFaction.equals(factionFilter, ignoreCase = true))
    }
  }
  LaunchedEffect(searchFocused, tab) {
    if (!searchFocused) {
      dropdownVisible = false
      selectedIndex = -1
    }
    if (tab == BreakdownTab.FACTIONS) dropdownVisible = false
  }
  val suggestions = remember(visiblePlayers) { visiblePlayers.take(8) }
  val visibleFactionTotals = remember(factionTotals, factionQuery) {
    factionTotals.filter { it.spell.contains(factionQuery.trim(), ignoreCase = true) }
  }
  LaunchedEffect(suggestions) {
    if (selectedIndex >= suggestions.size) selectedIndex = suggestions.size - 1
  }
  LaunchedEffect(dropdownVisible, searchFocused, selectionHold) {
    syncDragLock()
  }
  LaunchedEffect(tab) {
    if (tab == BreakdownTab.FACTIONS) {
      dropdownVisible = false
      selectedIndex = -1
      focusManager.clearFocus()
    }
  }
  LaunchedEffect(tab, metric) {
    if (tab == BreakdownTab.FACTIONS) {
      factionTotals = emptyList()
      factionTotals = PlayerCacheInteractor.getSkillFactionTotals(metric)
    }
  }
  LaunchedEffect(query, displayedPlayers) {
    val selectedPlayer = displayedPlayers.firstOrNull { it.name.equals(query.trim(), ignoreCase = true) }
    if (selectedPlayer == null || query.isBlank()) {
      priorTotals = null
      priorLoading = false
    } else {
      priorLoading = true
      priorTotals = PlayerCacheInteractor.getHistoricalTotalsForPlayer(selectedPlayer.name, limit = 1)
      priorLoading = false
    }
  }
  DisposableEffect(Unit) {
    onDispose { dragLock.value = false }
  }

  Column(
    Modifier.fillMaxSize().background(Color(0xFF0E0E0E).copy(alpha = 0.97f))
      .onGloballyPositioned { overlayOrigin = it.boundsInRoot().topLeft }
      .onPointerEvent(PointerEventType.Press) { event ->
        val pointerPosition = event.changes.firstOrNull()?.position?.plus(overlayOrigin)
        val isInsideActiveSearch = if (tab == BreakdownTab.PLAYERS) {
          pointerPosition != null && (playerSearchBounds?.contains(pointerPosition) == true || playerSuggestionsBounds?.contains(pointerPosition) == true)
        } else pointerPosition != null && factionSearchBounds?.contains(pointerPosition) == true
        if (searchFocused && !isInsideActiveSearch) {
          searchFocused = false
          dropdownVisible = false
          selectedIndex = -1
          focusManager.clearFocus()
          syncDragLock()
        }
      }
  ) {
    TitleBarComponent(
      title = stringResource(Res.string.skill_breakdowns_title),
      onClose = { wm?.closeWindow(OverlayType.SKILL_BREAKDOWNS) },
      captureActions = if (window != null && wm != null) {
        titleBarCaptureActions(window, wm, stringResource(Res.string.skill_breakdowns_title))
      } else null
    )
    Row(
      Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      ControlButton(stringResource(Res.string.skill_breakdowns_players), tab == BreakdownTab.PLAYERS) { tab = BreakdownTab.PLAYERS }
      ControlButton(stringResource(Res.string.skill_breakdowns_factions), tab == BreakdownTab.FACTIONS) { tab = BreakdownTab.FACTIONS }
      if (tab == BreakdownTab.PLAYERS) {
        ControlButton(
          stringResource(if (normalizeByActivity) Res.string.skill_breakdowns_activity_normalize_on else Res.string.skill_breakdowns_activity_normalize),
          normalizeByActivity
        ) { normalizeByActivity = !normalizeByActivity }
        ControlButton("15s", refreshIntervalSeconds == 15) { refreshIntervalSeconds = 15 }
        ControlButton("30s", refreshIntervalSeconds == 30) { refreshIntervalSeconds = 30 }
        ControlButton(stringResource(Res.string.skill_breakdowns_refresh_in, refreshCountdownSeconds), false, ::refreshPlayers)
      }
      if (tab == BreakdownTab.FACTIONS) {
        listOf(
          PlayerCacheInteractor.SkillBreakdownMetric.DAMAGE to stringResource(Res.string.skill_breakdowns_damage),
          PlayerCacheInteractor.SkillBreakdownMetric.HEALS to stringResource(Res.string.skill_breakdowns_heals),
          PlayerCacheInteractor.SkillBreakdownMetric.CC to stringResource(Res.string.skill_breakdowns_cc)
        ).forEach { (item, label) -> ControlButton(label, metric == item) { metric = item } }
        Spacer(Modifier.weight(1f))
        Column(
          Modifier.width(300.dp).onGloballyPositioned { factionSearchBounds = it.boundsInRoot() }
        ) {
          SearchField(
            value = factionQuery,
            placeholder = stringResource(Res.string.skill_breakdowns_search_spells),
            onValueChange = { factionQuery = it },
            onClear = { factionQuery = "" },
            onFocusChanged = { focused -> searchFocused = focused; if (!focused) dropdownVisible = false }
          )
        }
      } else {
        val allLabel = stringResource(Res.string.skill_breakdowns_filter_all)
        val guildLabel = stringResource(Res.string.skill_breakdowns_filter_guild)
        val factionFilterLabel = stringResource(Res.string.skill_breakdowns_filter_faction)
        val guildOptions = listOf("" to allLabel) + displayedPlayers.map { it.lastKnownGuild.trim() }.filter { it.isNotBlank() }.distinct().sorted().map { it to it }
        Box {
          ControlButton(if (guildFilter.isBlank()) guildLabel else guildFilter, guildFilterExpanded) { guildFilterExpanded = true }
          MaterialTheme(colors = MaterialTheme.colors.copy(surface = RFColors.CardBackground)) {
            DropdownMenu(
              expanded = guildFilterExpanded,
              onDismissRequest = { guildFilterExpanded = false },
              modifier = Modifier.border(1.dp, RFColors.CardBorder, RoundedCornerShape(8.dp))
            ) {
              guildOptions.forEach { (value, label) ->
                DropdownMenuItem(onClick = { guildFilter = value; guildFilterExpanded = false }) {
                  Text(label, color = RFColors.TextPrimary)
                }
              }
            }
          }
        }
        Box {
          val selectedFactionLabel = when (factionFilter) {
            Faction.PIRATE.value -> factionLabel(Faction.PIRATE)
            Faction.NUIA.value -> factionLabel(Faction.NUIA)
            Faction.HARANYA.value -> factionLabel(Faction.HARANYA)
            else -> factionFilterLabel
          }
          ControlButton(selectedFactionLabel, factionFilterExpanded) { factionFilterExpanded = true }
          MaterialTheme(colors = MaterialTheme.colors.copy(surface = RFColors.CardBackground)) {
            DropdownMenu(
              expanded = factionFilterExpanded,
              onDismissRequest = { factionFilterExpanded = false },
              modifier = Modifier.border(1.dp, RFColors.CardBorder, RoundedCornerShape(8.dp))
            ) {
              listOf("" to allLabel, Faction.PIRATE.value to factionLabel(Faction.PIRATE), Faction.NUIA.value to factionLabel(Faction.NUIA), Faction.HARANYA.value to factionLabel(Faction.HARANYA)).forEach { (value, label) ->
                DropdownMenuItem(onClick = { factionFilter = value; factionFilterExpanded = false }) {
                  Text(label, color = RFColors.TextPrimary)
                }
              }
            }
          }
        }
        Spacer(Modifier.weight(1f))
        Column(
          Modifier.widthIn(max = 300.dp).fillMaxWidth().onGloballyPositioned { playerSearchBounds = it.boundsInRoot() }
        ) {
          SearchField(
            value = query,
            placeholder = stringResource(Res.string.skill_breakdowns_search),
            onValueChange = { query = it; selectedIndex = -1; dropdownVisible = it.isNotBlank() && searchFocused; if (!dropdownVisible) playerSuggestionsBounds = null },
            onClear = { query = ""; selectedIndex = -1; dropdownVisible = false; playerSuggestionsBounds = null },
            onFocusChanged = { focused ->
              searchFocused = focused
              if (!focused) {
                dropdownVisible = false
                playerSuggestionsBounds = null
              }
            },
            modifier = Modifier.fillMaxWidth(),
            onKeyEvent = { event ->
              when (event.key) {
                Key.DirectionDown -> {
                  if (suggestions.isNotEmpty()) {
                    dropdownVisible = true
                    selectedIndex = (selectedIndex + 1) % suggestions.size
                  }
                  true
                }
                Key.DirectionUp -> {
                  if (suggestions.isNotEmpty()) {
                    dropdownVisible = true
                    selectedIndex = if (selectedIndex < 0) suggestions.size - 1 else (selectedIndex - 1 + suggestions.size) % suggestions.size
                  }
                  true
                }
                Key.Enter -> {
                  (suggestions.getOrNull(selectedIndex) ?: suggestions.firstOrNull())?.let { selectPlayer(it.name) }
                  true
                }
                Key.Escape -> {
                  dropdownVisible = false
                  selectedIndex = -1
                  focusManager.clearFocus()
                  true
                }
                else -> false
              }
            }
          )
          if (dropdownVisible && searchFocused && suggestions.isNotEmpty()) {
            Column(
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                .background(Color(0xFF1E1E1E)).border(1.dp, RFColors.CardBorder, RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                .padding(vertical = 2.dp)
                .onGloballyPositioned { playerSuggestionsBounds = it.boundsInRoot() }
            ) {
              suggestions.forEachIndexed { index, player ->
                Row(
                  Modifier.fillMaxWidth()
                    .background(if (index == selectedIndex) RFColors.AccentRed.copy(alpha = 0.25f) else Color.Transparent)
                    .onPointerEvent(PointerEventType.Press) { dragLock.value = true }
                    .clickable { selectPlayer(player.name) }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(player.name, color = RFColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                  Text("  [${player.lastKnownFaction}]", color = RFColors.TextTertiary, fontSize = 10.sp)
                }
              }
            }
          }
        }
      }
    }

    if (tab == BreakdownTab.PLAYERS) {
      if (displayedPlayers.isEmpty()) {
        EmptyCover(title = stringResource(Res.string.skill_breakdowns_empty_title), message = stringResource(Res.string.skill_breakdowns_empty))
      } else if (visiblePlayers.isEmpty()) {
        EmptyCover(message = stringResource(Res.string.skill_breakdowns_no_players_match))
      } else {
        val isSearching = query.isNotBlank()
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 8.dp), playerListState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (!isSearching) {
            item(key = "dashboard") {
              BoxWithConstraints(Modifier.fillMaxWidth()) {
              DashboardSection(
                players = visiblePlayers,
                livePlayers = players,
                wideLayout = maxWidth >= 1_100.dp,
                selectedPlayer = visiblePlayers.firstOrNull { it.name == selectedPlayerName } ?: visiblePlayers.firstOrNull(),
                normalizeByActivity = normalizeByActivity,
                rotatingStatIndex = rotatingStatIndex,
                page = dashboardPage,
                onPageChange = { dashboardPage = it },
                sessionStartTimestamp = visiblePlayers.minOfOrNull { it.sessionActivityStartTimestamp.takeIf { timestamp -> timestamp > 0L } ?: Long.MAX_VALUE }?.takeIf { it != Long.MAX_VALUE } ?: 0L,
                currentTimeMillis = currentTimeMillis
                )
                }
              }
            item(key = "detail-heading") { SectionHeading(stringResource(Res.string.skill_breakdowns_players)) }
          }
          item(key = "masonry") {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
              val columnCount = (maxWidth / 310.dp).toInt().coerceAtLeast(1)
              val columns = remember(visiblePlayers, columnCount) {
                val groups = List(columnCount) { mutableListOf<PlayerCard>() }
                val heights = IntArray(columnCount)
                visiblePlayers.forEach { player ->
                  val column = heights.indices.minBy { heights[it] }
                  groups[column] += player
                  heights[column] += player.sessionSpellDamageMap.size + player.sessionSpellHealMap.size + player.sessionSpellCCMap.size + 12
                }
                groups.map { it.toList() }
              }
              Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                columns.forEach { group ->
                  Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    group.forEach { player ->
                      val isExactSearchMatch = isSearching && query.trim().equals(player.name, ignoreCase = true)
                      PlayerSkillCard(
                        player = player,
                        selected = selectedPlayerName == player.name,
                        priorTotals = if (isExactSearchMatch) priorTotals else null,
                        priorLoading = isExactSearchMatch && priorLoading,
                        normalizeByActivity = normalizeByActivity,
                        onClick = { selectPlayer(player.name) }
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    } else {
      val color = when (metric) {
        PlayerCacheInteractor.SkillBreakdownMetric.DAMAGE -> RFColors.dpsOrange
        PlayerCacheInteractor.SkillBreakdownMetric.HEALS -> RFColors.healsGreen
        PlayerCacheInteractor.SkillBreakdownMetric.CC -> RFColors.ccCyan
      }
      if (visibleFactionTotals.isEmpty()) EmptyCover(message = stringResource(Res.string.skill_breakdowns_no_spells))
      else {
        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
          val columnCount = (maxWidth / 280.dp).toInt().coerceAtLeast(1)
          val columns = remember(visibleFactionTotals, columnCount) {
            val groups = List(columnCount) { mutableListOf<PlayerCacheInteractor.SkillFactionTotals>() }
            val heights = IntArray(columnCount)
            visibleFactionTotals.forEach { spell ->
              val column = heights.indices.minBy { heights[it] }
              groups[column] += spell
              heights[column] += 5 + (spell.spell.length / 38)
            }
            groups.map { it.toList() }
          }
          Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            columns.forEach { group ->
              LazyColumn(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(group, key = { it.spell }) { row -> FactionSpellRow(row, color) }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun SearchField(
  value: String,
  placeholder: String,
  onValueChange: (String) -> Unit,
  onClear: () -> Unit,
  onFocusChanged: (Boolean) -> Unit,
  onBoundsChanged: (Rect) -> Unit = {},
  modifier: Modifier = Modifier.widthIn(max = 300.dp).fillMaxWidth(),
  onKeyEvent: ((KeyEvent) -> Boolean)? = null
) {
  Row(
    modifier.height(32.dp).onGloballyPositioned { onBoundsChanged(it.boundsInRoot()) }.clip(RoundedCornerShape(6.dp))
      .background(Color(0xFF1E1E1E)).border(1.dp, RFColors.CardBorder, RoundedCornerShape(6.dp))
      .padding(start = 9.dp, end = 5.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    BasicTextField(
      value = value,
      onValueChange = onValueChange,
      singleLine = true,
      textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
      cursorBrush = SolidColor(RFColors.AccentRed),
      modifier = Modifier.weight(1f).onFocusChanged { onFocusChanged(it.isFocused) }
        .then(if (onKeyEvent != null) Modifier.onKeyEvent(onKeyEvent) else Modifier),
      decorationBox = { inner ->
        Box {
          if (value.isEmpty()) Text(placeholder, color = RFColors.TextTertiary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
          inner()
        }
      }
    )
    if (value.isNotEmpty()) {
      Box(
        Modifier.size(24.dp).clip(RoundedCornerShape(4.dp))
          .onPointerEvent(PointerEventType.Press) { onClear() }
          .clickable(onClick = onClear),
        contentAlignment = Alignment.Center
      ) { Text("×", color = RFColors.TextSecondary, fontSize = 16.sp, textAlign = TextAlign.Center) }
    }
  }
}

@Composable
private fun ControlButton(label: String, selected: Boolean, onClick: () -> Unit) {
  Box(
    Modifier.clip(RoundedCornerShape(6.dp)).background(if (selected) RFColors.AccentRed else Color(0xFF1E1E1E))
      .border(1.dp, RFColors.CardBorder, RoundedCornerShape(6.dp)).clickable(onClick = onClick)
      .padding(horizontal = 9.dp, vertical = 7.dp)
  ) { Text(label, color = Color.White, fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) }
}

@Composable
private fun EmptyCover(title: String? = null, message: String) {
  Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
    Column(
      Modifier.fillMaxWidth().border(1.dp, RFColors.CardBorder, RoundedCornerShape(12.dp))
        .background(Color(0xFF141414), RoundedCornerShape(12.dp)).padding(horizontal = 24.dp, vertical = 28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Text("✦", color = RFColors.AccentRed, fontSize = 24.sp, fontWeight = FontWeight.Bold)
      if (title != null) Text(title, color = RFColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
      Text(message, color = RFColors.TextTertiary, fontSize = 12.sp, textAlign = TextAlign.Center)
      if (title != null) {
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(RFColors.CardBorder))
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().height(288.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
          listOf(Res.drawable.haranyan_standard_large, Res.drawable.nuian_standard_large, Res.drawable.pirate_standard_large).forEach { emblem ->
            Image(
              painter = painterResource(emblem),
              contentDescription = null,
              contentScale = ContentScale.Fit,
              modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = 5.dp)
            )
          }
        }
      }
    }
  }
}

private data class DashboardMetric(val label: String, val sessionValue: Double, val total: Double, val leader: Double, val color: Color)
private data class DashboardStat(val label: StringResource, val color: Color, val value: (PlayerCard) -> Long)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun DashboardSection(
  players: List<PlayerCard>,
  livePlayers: List<PlayerCard>,
  selectedPlayer: PlayerCard?,
  wideLayout: Boolean,
  normalizeByActivity: Boolean,
  rotatingStatIndex: Int,
  page: Int,
  onPageChange: (Int) -> Unit,
  sessionStartTimestamp: Long,
  currentTimeMillis: Long
) {
  val damageLabel = stringResource(Res.string.skill_breakdowns_damage)
  val healsLabel = stringResource(Res.string.skill_breakdowns_heals)
  val ccLabel = stringResource(Res.string.skill_breakdowns_cc)
  val perMinute = stringResource(Res.string.skill_breakdowns_per_minute)
  val allStats = listOf(
    DashboardStat(Res.string.skill_breakdowns_damage, RFColors.dpsOrange) { it.sessionDamageTotal },
    DashboardStat(Res.string.skill_breakdowns_heals, RFColors.healsGreen) { it.sessionHealTotal },
    DashboardStat(Res.string.skill_breakdowns_cc, RFColors.ccCyan) { it.sessionCCTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_buffs, RFColors.buffsBlue) { it.sessionBuffTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_debuffs, RFColors.debuffsPurple) { it.sessionDebuffTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_charms, RFColors.charmPink) { it.sessionCharmTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_distress, RFColors.distressPurple) { it.sessionDistressTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_silence, RFColors.silencePurple) { it.sessionSilenceTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_glider, RFColors.gliderBlue) { it.sessionGliderTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_items, RFColors.itemSkillYellow) { it.sessionItemSkillTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_potions, RFColors.potionTeal) { it.sessionPotionTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_kills, RFColors.killsRed) { it.sessionKillTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_deaths, RFColors.TextTertiary) { it.sessionDeathTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_total_damage_taken, RFColors.damageTowardsKillsMD) { it.sessionDamageTakenTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_total_heals_received, RFColors.techMvpHeals) { it.sessionHealsReceivedTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_kills_most_damage, RFColors.damageTowardsKillsMD) { it.sessionDamageTowardsKillsMD },
    DashboardStat(Res.string.player_card_stat_kills_killing_blow, RFColors.damageTowardsKillsKB) { it.sessionDamageTowardsKillsKB },
    DashboardStat(Res.string.player_card_stat_tiger_strikes, RFColors.throwDaggerAmber) { it.sessionTigerStrikeTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_freezes, RFColors.freezeIceBlue) { it.sessionFreezeTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_trips, RFColors.tripsAmber) { it.sessionTripsTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_bubbles, RFColors.bubblesCyan) { it.sessionBubblesTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_bracings, RFColors.bracingsGreen) { it.sessionBracingsTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_shield_strip, RFColors.shieldStripOrange) { it.sessionShieldStripTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_weapon_disables, RFColors.weaponDisablesRed) { it.sessionWeaponDisablesTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_potion_disables, RFColors.potionDisablesPurple) { it.sessionPotionDisablesTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_bd_glider, RFColors.bdGliderTeal) { it.sessionBdGliderTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_crystal_wings, RFColors.crystalWingsBlue) { it.sessionCrystalWingsTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_glider_disables, RFColors.gliderDisablesPink) { it.sessionGliderDisablesTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_provoked, RFColors.provokesDeepPurple) { it.sessionProvokedTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_stillness_cleanses, RFColors.stillnessCleanses) { it.sessionStillnessCleanses.toLong() },
    DashboardStat(Res.string.player_card_stat_stillness_dispels, RFColors.stillnessDispels) { it.sessionStillnessDispels.toLong() },
    DashboardStat(Res.string.player_card_stat_stillness_charms_cleansed, RFColors.stillnessCharmsCleansed) { it.sessionStillnessCharmsCleansed.toLong() },
    DashboardStat(Res.string.player_card_stat_stillness_most_affected, RFColors.stillnessMostAffected) { it.sessionStillnessMostAffectedEnemies.toLong() },
    DashboardStat(Res.string.player_card_stat_stillness_avg_affected, RFColors.stillnessAvgAffected) { it.sessionStillnessAverageAffectedEnemies.toLong() },
    DashboardStat(Res.string.player_card_stat_stillness_least_affected, RFColors.stillnessLeastAffected) { it.sessionStillnessLeastAffectedEnemies.toLong() },
    DashboardStat(Res.string.player_card_stat_defiance, RFColors.defianceGold) { it.sessionDefianceTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_garden_defiance, RFColors.gardenDefianceBlue) { it.sessionGardenDefianceTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_purges, RFColors.purgeGreen) { it.sessionPurgeTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_sac_dances, RFColors.sacDancePurple) { it.sessionSacDanceTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_deep_tranquility, RFColors.deepTranquilityTeal) { it.sessionDeepTranquilityTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_throw_dagger, RFColors.throwDaggerAmber) { it.sessionThrowDaggerTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_stuns, RFColors.stunDeepRed) { it.sessionStunsTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_staggers, RFColors.staggerBrown) { it.sessionStaggersTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_petrification, RFColors.petrificationGray) { it.sessionPetrificationTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_absorb_lifeforce, RFColors.absorbLifeforceMagenta) { it.sessionAbsorbLifeforceTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_corrosive_barrage, RFColors.corrosiveBarrageLime) { it.sessionCorrosiveBarrageTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_blinded_by_crows, RFColors.blindedByCrowsDark) { it.sessionBlindedByCrowsTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_mist_sunder, RFColors.mistSunderCyan) { it.sessionMistSunderTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_regular_sunder, RFColors.regularSunderOrange) { it.sessionRegularSunderTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_protective_wings, RFColors.protectiveWingsGold) { it.sessionProtectiveWingsTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_courageous_action, RFColors.courageousActionBright) { it.sessionCourageousActionTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_mana_barrier, RFColors.manaBarrierBlue) { it.sessionManaBarrierTotal.toLong() },
    DashboardStat(Res.string.player_card_stat_revive, RFColors.reviveGhostWhite) { it.sessionReviveTotal.toLong() }
  )
  val metricCount = if (wideLayout) 4 else 3
  val pageCount = (allStats.size + metricCount - 1) / metricCount
  val currentPage = page.coerceIn(0, pageCount - 1)
  val pageStats = allStats.drop(currentPage * metricCount).take(metricCount)
  val values = pageStats.map { stat ->
    val label = stringResource(stat.label)
    fun value(player: PlayerCard): Double {
      val amount = stat.value(player).toDouble()
      if (!normalizeByActivity || stat.label != Res.string.skill_breakdowns_damage && stat.label != Res.string.skill_breakdowns_heals) return amount
      val duration = (player.sessionActivityEndTimestamp - player.sessionActivityStartTimestamp).coerceAtLeast(60_000L)
      return amount * 60_000.0 / duration
    }
    val selectedAmount = selectedPlayer?.let(::value) ?: 0.0
    val total = players.sumOf(::value)
    val leader = players.maxOfOrNull(::value) ?: 0.0
    DashboardMetric(if (normalizeByActivity && (stat.label == Res.string.skill_breakdowns_damage || stat.label == Res.string.skill_breakdowns_heals)) "$label $perMinute" else label, selectedAmount, total, leader, stat.color)
  }
  fun normalizedMetric(amount: Double, player: PlayerCard): Double {
    if (!normalizeByActivity) return amount
    val duration = (player.sessionActivityEndTimestamp - player.sessionActivityStartTimestamp).coerceAtLeast(60_000L)
    return amount * 60_000.0 / duration
  }
  val selectedStat = selectedPlayer?.let { player ->
    val sessionLabel = stringResource(Res.string.skill_breakdowns_stat_session)
    val lifetimeLabel = stringResource(Res.string.skill_breakdowns_stat_lifetime)
    val stats = listOf(
      "$sessionLabel · $damageLabel" to normalizedMetric(player.sessionDamageTotal.toDouble(), player),
      "$sessionLabel · $healsLabel" to normalizedMetric(player.sessionHealTotal.toDouble(), player),
      "$sessionLabel · $ccLabel" to player.sessionCCTotal.toDouble(),
      "$lifetimeLabel · $damageLabel" to (player.cache?.lifetimeTotalDamage ?: 0L).toDouble(),
      "$lifetimeLabel · $healsLabel" to (player.cache?.lifetimeTotalHealing ?: 0L).toDouble(),
      "$lifetimeLabel · $ccLabel" to (player.cache?.lifetimeTotalCCDelivered ?: 0L).toDouble()
    )
    val randomizedOrder = remember(player.name) { stats.indices.shuffled() }
    stats[randomizedOrder[rotatingStatIndex % randomizedOrder.size]]
  }
  val liveSelectedPlayer = livePlayers.firstOrNull { it.name == selectedPlayer?.name } ?: selectedPlayer
  val latestCombatEventAt = maxOf(
    liveSelectedPlayer?.recentDamageEvents?.maxOfOrNull { it.timestamp } ?: 0L,
    liveSelectedPlayer?.recentHealEvents?.maxOfOrNull { it.timestamp } ?: 0L,
    liveSelectedPlayer?.recentDebuffAppliedEvents
      ?.filter { event -> (findDebuffById(event.debuffId)?.consideredCC ?: findDebuffByName(event.debuff)?.consideredCC) == true }
      ?.maxOfOrNull { it.timestamp } ?: 0L
  )
  val dashboardFactionColor = selectedPlayer?.let { factionHighlightColor(Faction.fromString(it.lastKnownFaction)) } ?: RFColors.TextPrimary
  val combatPulse = remember(liveSelectedPlayer?.name) { Animatable(0f) }
  LaunchedEffect(liveSelectedPlayer?.name, latestCombatEventAt) {
    if (latestCombatEventAt > 0L) {
      combatPulse.snapTo(0.78f)
      combatPulse.animateTo(0f, animationSpec = tween(durationMillis = 1_100))
    }
  }
  var pointerPosition by remember(liveSelectedPlayer?.name) { mutableStateOf(Offset(-1f, -1f)) }
  var backdropSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
  val activityPoints = remember(selectedPlayer?.name, selectedPlayer?.sessionActivityByMinute, sessionStartTimestamp, currentTimeMillis / 60_000L) {
    selectedPlayer?.takeIf { sessionStartTimestamp > 0L }?.let { player ->
      val startMinute = sessionStartTimestamp / 60_000L
      val endMinute = (currentTimeMillis / 60_000L).coerceAtLeast(startMinute)
      val duration = (endMinute - startMinute + 1).coerceAtLeast(1L)
      val sampleCount = 120
      val samples = FloatArray(sampleCount)
      player.sessionActivityByMinute.forEach { (minute, amount) ->
        if (minute in startMinute..endMinute) {
          val index = (((minute - startMinute) * sampleCount) / duration).toInt().coerceIn(0, sampleCount - 1)
          samples[index] += amount.toFloat()
        }
      }
      samples.toList()
    } ?: emptyList()
  }
  val latestActivityPoints = rememberUpdatedState(activityPoints)
  val activityFrom = remember(selectedPlayer?.name) { mutableStateOf(activityPoints) }
  val activityTarget = remember(selectedPlayer?.name) { mutableStateOf(activityPoints) }
  val activityAnimation = remember(selectedPlayer?.name) { Animatable(1f) }
  LaunchedEffect(selectedPlayer?.name) {
    while (true) {
      delay(1_500)
      val progress = activityAnimation.value
      val previousFrom = activityFrom.value
      val previousTarget = activityTarget.value
      val count = maxOf(previousFrom.size, previousTarget.size, latestActivityPoints.value.size)
      activityFrom.value = List(count) { index ->
        val from = previousFrom.getOrElse(index) { 0f }
        val to = previousTarget.getOrElse(index) { 0f }
        from + (to - from) * progress
      }
      activityTarget.value = latestActivityPoints.value
      activityAnimation.snapTo(0f)
      activityAnimation.animateTo(1f, animationSpec = tween(durationMillis = 1_200))
    }
  }
  val latticeTransition = rememberInfiniteTransition()
  val latticePhase by latticeTransition.animateFloat(
    initialValue = 0f,
    targetValue = ActivityBackdropGeometry.PHASE_CYCLE_RADIANS,
    animationSpec = infiniteRepeatable(
      tween(durationMillis = 30_000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    )
  )
  Box(
    Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp)
      .onSizeChanged { backdropSize = it }
      .onPointerEvent(PointerEventType.Move) { event ->
        val position = event.changes.first().position
        pointerPosition = Offset(
          (position.x / backdropSize.width.coerceAtLeast(1)).coerceIn(0f, 1f),
          (position.y / backdropSize.height.coerceAtLeast(1)).coerceIn(0f, 1f)
        )
      }
      .onPointerEvent(PointerEventType.Exit) { pointerPosition = Offset(-1f, -1f) }
      .clip(RoundedCornerShape(12.dp))
      .background(Color(0xFF141414)).border(1.dp, RFColors.CardBorder, RoundedCornerShape(12.dp))
  ) {
    ActivityBackdrop(
      previous = activityFrom.value.ifEmpty { List(120) { 0f } },
      target = activityTarget.value.ifEmpty { List(120) { 0f } },
      progress = activityAnimation.value,
      phase = latticePhase,
      combatPulse = combatPulse.value,
      factionColor = dashboardFactionColor,
      pointerPosition = pointerPosition,
      modifier = Modifier.matchParentSize()
    )
    Column(
      Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      Column(Modifier.weight(1f)) {
        Text(stringResource(Res.string.skill_breakdowns_dashboard), color = RFColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Text(stringResource(Res.string.skill_breakdowns_selected_share), color = RFColors.TextTertiary, fontSize = 10.sp)
      }
      if (pageCount > 1) {
        val previousLabel = stringResource(Res.string.skill_breakdowns_previous_page)
        Box(Modifier.semantics { contentDescription = previousLabel; role = Role.Button }) {
          ControlButton("‹", false) { onPageChange((currentPage - 1 + pageCount) % pageCount) }
        }
        Spacer(Modifier.width(5.dp))
        Text(stringResource(Res.string.skill_breakdowns_page_format, currentPage + 1, pageCount), color = RFColors.TextSecondary, fontSize = 10.sp)
        Spacer(Modifier.width(5.dp))
        val nextLabel = stringResource(Res.string.skill_breakdowns_next_page)
        Box(Modifier.semantics { contentDescription = nextLabel; role = Role.Button }) {
          ControlButton("›", false) { onPageChange((currentPage + 1) % pageCount) }
        }
      }
    }
    if (selectedPlayer != null) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(selectedPlayer.name, color = factionHighlightColor(Faction.fromString(selectedPlayer.lastKnownFaction)), fontSize = 15.sp, fontWeight = FontWeight.Bold)
        if (selectedPlayer.lastKnownGuild.isNotBlank()) Text("<${selectedPlayer.lastKnownGuild}>", color = RFColors.TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1.8f), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
          values.forEach { metric ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text(metric.label, color = metric.color, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
              val share = if (metric.total > 0.0) (metric.sessionValue / metric.total).coerceIn(0.0, 1.0) else 0.0
              if (metric.total > 0.0) {
                Canvas(Modifier.size(72.dp)) {
                  val diameter = size.minDimension
                  val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                  val chartSize = androidx.compose.ui.geometry.Size(diameter, diameter)
                  drawCircle(Color(0xFF373737), radius = diameter / 2f, center = Offset(size.width / 2f, size.height / 2f))
                  if (share > 0.0) drawArc(metric.color, startAngle = -90f, sweepAngle = (share * 360.0).toFloat(), useCenter = true, topLeft = topLeft, size = chartSize)
                }
              } else {
                Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) { Text("—", color = RFColors.TextTertiary) }
              }
              Text("${(share * 100).toInt()}%", color = metric.color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
          }
        }
        Column(
          Modifier.weight(1.2f).clip(RoundedCornerShape(7.dp)).background(Color(0xB3202020)).padding(9.dp),
          verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
          Text(stringResource(Res.string.skill_breakdowns_comparison), color = RFColors.TextTertiary, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
          values.forEach { metric ->
            val fraction = if (metric.leader > 0.0) (metric.sessionValue / metric.leader).toFloat().coerceIn(0f, 1f) else 0f
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(metric.label, color = metric.color, fontSize = 9.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(metric.sessionValue.toLong().humanReadableAbbreviation(), color = RFColors.TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
              }
              Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.08f))) {
                Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(metric.color))
              }
            }
          }
          selectedStat?.let { (label, amount) ->
            Text("$label · ${amount.toLong().humanReadableAbbreviation()}", color = RFColors.TextSecondary, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }
      if (normalizeByActivity) Text(stringResource(Res.string.skill_breakdowns_activity_normalize_hint), color = RFColors.TextTertiary, fontSize = 9.sp)
    } else {
      Text(stringResource(Res.string.skill_breakdowns_empty), color = RFColors.TextTertiary, fontSize = 11.sp)
    }
    }
  }
}

@Composable
private fun ActivityBackdrop(
  previous: List<Float>,
  target: List<Float>,
  progress: Float,
  phase: Float,
  combatPulse: Float,
  factionColor: Color,
  pointerPosition: Offset,
  modifier: Modifier = Modifier
) {
  val count = maxOf(previous.size, target.size)
  val values = List(count) { index ->
    val from = previous.getOrElse(index) { 0f }
    val to = target.getOrElse(index) { 0f }
    from + (to - from) * progress
  }
  val maxValue = values.maxOrNull()?.coerceAtLeast(1f) ?: 1f
  val activity = ActivityBackdropGeometry.smoothActivity(values.map { (it / maxValue).coerceIn(0f, 1f) })
  Canvas(modifier) {
    if (size.width <= 0f || size.height <= 0f) return@Canvas
    val lineColor = lerp(Color.White, factionColor, combatPulse.coerceIn(0f, 1f) * 0.82f)
    val eventAnchor = ActivityBackdropGeometry.eventAnchor(size.width, size.height, phase)
    val factionGlow = combatPulse.coerceIn(0f, 1f)
    if (factionGlow > 0f) {
      drawCircle(
        Brush.radialGradient(
          colors = listOf(factionColor.copy(alpha = factionGlow * 0.15f), Color.Transparent),
          center = eventAnchor,
          radius = size.height * 1.1f
        ),
        radius = size.height * 1.1f,
        center = eventAnchor
      )
    }

    fun ribbonPoint(t: Float, ribbon: Int): Offset {
      return ActivityBackdropGeometry.point(
        t = t,
        ribbon = ribbon,
        width = size.width,
        height = size.height,
        phase = phase,
        activity = activity,
        pointerPosition = pointerPosition,
        combatPulse = combatPulse
      )
    }

    val ribbonCount = ActivityBackdropGeometry.RIBBON_COUNT
    val nodeColumns = ActivityBackdropGeometry.NODE_COLUMNS
    for (ribbon in 0 until ribbonCount) {
      val path = Path()
      val segments = 96
      for (segment in 0..segments) {
        val t = -ActivityBackdropGeometry.EDGE_OVERSCAN +
          (1f + ActivityBackdropGeometry.EDGE_OVERSCAN * 2f) * segment / segments
        val p = ribbonPoint(t, ribbon)
        if (segment == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
      }
      val ribbonAlpha = 0.035f + (ribbon % 3) * 0.012f
      drawPath(path, lineColor.copy(alpha = ribbonAlpha * 0.42f), style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round))
      drawPath(path, lineColor.copy(alpha = ribbonAlpha), style = Stroke(width = 0.85.dp.toPx(), cap = StrokeCap.Round))
    }

    for (ribbon in 0 until ribbonCount - 1) {
      for (column in 0 until nodeColumns) {
        val t = (column + 0.5f) / nodeColumns
        val upper = ribbonPoint(t, ribbon)
        val lower = ribbonPoint(t + 0.014f, ribbon + 1)
        val nodeColor = lineColor.copy(alpha = 0.055f + factionGlow * 0.06f)
        drawLine(nodeColor, upper, lower, strokeWidth = 0.55.dp.toPx())
      }
    }

    for (ribbon in 0 until ribbonCount) {
      for (column in 0 until nodeColumns) {
        val t = (column + 0.5f + (ribbon % 2) * 0.5f) / nodeColumns
        val node = ribbonPoint(t, ribbon)
        val pulse = 0.5f + 0.5f * kotlin.math.sin(phase * 2f + column * 0.71f + ribbon * 1.9f)
        val alpha = 0.07f + pulse * 0.05f + factionGlow * 0.1f
        drawCircle(lineColor.copy(alpha = alpha * 0.35f), radius = (2.4f + pulse * 1.2f).dp.toPx(), center = node)
        drawCircle(lineColor.copy(alpha = alpha), radius = (0.55f + pulse * 0.35f).dp.toPx(), center = node)
      }
    }
  }
}

@Composable
private fun SectionHeading(title: String) {
  Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(title, color = RFColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.weight(1f))
  }
}

@Composable
private fun PlayerSkillCard(
  player: PlayerCard,
  selected: Boolean,
  priorTotals: com.reoky.raidframer.core.database.PlayerSessionTotalsEntity?,
  priorLoading: Boolean,
  normalizeByActivity: Boolean,
  onClick: () -> Unit
) {
  val faction = Faction.fromString(player.lastKnownFaction)
  val factionColor = factionHighlightColor(faction)
  val factionEmblem = when (faction) {
    Faction.PIRATE -> Res.drawable.pirate_emblem
    Faction.NUIA -> Res.drawable.nuian_emblem
    Faction.HARANYA -> Res.drawable.haranyan_emblem
    Faction.UNKNOWN -> null
  }
  val spec = SpecType.fromName(player.currentBuild)
  val trees = if (spec == null || spec == SpecType.UNKNOWN) emptyList() else spec.trees.sortedByDisplayOrder().take(3)
  val gearFraction = ((player.lastKnownGearScore - 10_000).toFloat() / 12_000f).coerceIn(0f, 1f)
  val gearColor = when {
    player.lastKnownGearScore <= 0 -> RFColors.gearUnknown
    player.lastKnownGearScore < 10_000 -> RFColors.gearRed
    gearFraction < 0.25f -> lerp(RFColors.gearOrange, RFColors.gearYellow, gearFraction / 0.25f)
    gearFraction < 0.5f -> lerp(RFColors.gearYellow, RFColors.gearGreen, (gearFraction - 0.25f) / 0.25f)
    gearFraction < 0.75f -> lerp(RFColors.gearGreen, RFColors.gearBlue, (gearFraction - 0.5f) / 0.25f)
    else -> lerp(RFColors.gearBlue, RFColors.gearCyan, (gearFraction - 0.75f) / 0.25f)
  }
  fun normalized(amount: Long): Long {
    if (!normalizeByActivity) return amount
    val duration = (player.sessionActivityEndTimestamp - player.sessionActivityStartTimestamp).coerceAtLeast(60_000L)
    return (amount.toDouble() * 60_000.0 / duration).toLong()
  }
  Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFF141414))
      .border(1.dp, if (selected) RFColors.AccentRed else RFColors.CardBorder, RoundedCornerShape(8.dp))
      .clickable(onClick = onClick).padding(10.dp)
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(Modifier.width(3.dp).height(58.dp).clip(RoundedCornerShape(2.dp)).background(if (selected) RFColors.AccentRed else factionColor))
      Column(Modifier.weight(1f).padding(start = 9.dp), verticalArrangement = Arrangement.Center) {
        Text(player.name, color = factionColor, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (player.lastKnownGuild.isNotBlank()) Text("<${player.lastKnownGuild}>", color = RFColors.TextSecondary, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(
          Modifier.padding(top = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
          Text("${player.lastKnownGearScore.takeIf { it > 0 } ?: "—"}", color = gearColor, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
          Text("·", color = RFColors.TextTertiary, fontSize = 9.sp)
          Text(spec?.let { stringResource(it.localizedDisplayNameRes) } ?: stringResource(Res.string.skill_breakdowns_unknown_spec), color = RFColors.TextSecondary, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(
          Modifier.padding(top = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(7.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          if (trees.isEmpty()) {
            repeat(3) { Image(skillTreeIconPainterFor(null, large = true), contentDescription = null, modifier = Modifier.size(27.dp)) }
          } else {
            trees.forEach { tree ->
              Image(skillTreeIconPainterFor(tree, large = true), contentDescription = stringResource(tree.localizedDisplayNameRes), modifier = Modifier.size(27.dp))
            }
          }
        }
      }
      Column(
        Modifier.padding(start = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
      ) {
        if (factionEmblem != null) {
          Image(
            painter = painterResource(factionEmblem),
            contentDescription = faction.value,
            modifier = Modifier.size(44.dp)
          )
          Text(factionLabel(faction), color = factionColor, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        } else {
          Text(factionLabel(faction), color = factionColor, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
      }
    }
    Row(
      Modifier.fillMaxWidth().padding(top = 9.dp, bottom = 2.dp),
      horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
      SummaryValue("DMG", normalized(player.sessionDamageTotal).humanReadableAbbreviation(), RFColors.dpsOrange, Modifier.weight(1f))
      SummaryValue("HEAL", normalized(player.sessionHealTotal).humanReadableAbbreviation(), RFColors.healsGreen, Modifier.weight(1f))
      SummaryValue("CC", player.sessionCCTotal.toString(), RFColors.ccCyan, Modifier.weight(1f))
    }
    if (!normalizeByActivity && (priorLoading || priorTotals != null)) {
      Text(
        text = if (priorLoading) "${stringResource(Res.string.skill_breakdowns_prior_sessions)} …" else
          "${stringResource(Res.string.skill_breakdowns_prior_sessions)}: ${priorTotals!!.totalDamage.humanReadableAbbreviation()} DMG · ${priorTotals.totalHealing.humanReadableAbbreviation()} HEAL · ${priorTotals.totalCC} CC",
        color = RFColors.TextTertiary,
        fontSize = 9.sp,
        modifier = Modifier.padding(top = 5.dp)
      )
    }
    Spacer(Modifier.height(4.dp))
    SkillGroup(stringResource(Res.string.skill_breakdowns_damage), player.sessionSpellDamageMap.mapValues { normalized(it.value) }, RFColors.dpsOrange)
    SkillGroup(stringResource(Res.string.skill_breakdowns_heals), player.sessionSpellHealMap.mapValues { normalized(it.value) }, RFColors.healsGreen)
    SkillGroup(stringResource(Res.string.skill_breakdowns_cc), player.sessionSpellCCMap.mapValues { it.value.toLong() }, RFColors.ccCyan)
  }
}

@Composable
private fun SummaryValue(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
  Column(modifier.clip(RoundedCornerShape(5.dp)).background(color.copy(alpha = 0.09f)).padding(horizontal = 6.dp, vertical = 5.dp)) {
    Text(label, color = color, fontSize = 8.sp, fontWeight = FontWeight.Bold)
    Text(value, color = RFColors.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
  }
}

@Composable
private fun SkillGroup(title: String, values: Map<String, Long>, color: Color) {
  if (values.isEmpty()) return
  Row(
    Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp)
  ) {
    Box(Modifier.width(3.dp).height(12.dp).clip(RoundedCornerShape(2.dp)).background(color))
    Text(title, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    Box(Modifier.weight(1f).height(1.dp).background(color.copy(alpha = 0.22f)))
  }
  val sorted = values.entries.sortedByDescending { it.value }
  val max = sorted.firstOrNull()?.value ?: 0L
  sorted.forEachIndexed { index, entry ->
    Row(
      Modifier.fillMaxWidth().padding(vertical = 3.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
      Text("${index + 1}.", color = RFColors.TextTertiary, fontSize = 9.sp, modifier = Modifier.width(18.dp))
      Text(entry.key, color = RFColors.TextPrimary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.38f))
      Box(Modifier.weight(0.62f).widthIn(max = 72.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = 0.08f))) {
        Box(Modifier.fillMaxWidth(if (max > 0) (entry.value.toDouble() / max).toFloat() else 0f).fillMaxHeight().background(color))
      }
      Text(
        entry.value.humanReadableAbbreviation(),
        color = color,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.End,
        modifier = Modifier.width(48.dp)
      )
    }
  }
}

@Composable
private fun FactionSpellRow(row: PlayerCacheInteractor.SkillFactionTotals, metricColor: Color) {
  val max = maxOf(row.haranya, row.nuia, row.pirate)
  Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Color(0xFF141414))
      .border(1.dp, RFColors.CardBorder, RoundedCornerShape(6.dp)).padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(5.dp)
  ) {
    Text(row.spell, color = RFColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    listOf(
      Faction.HARANYA to row.haranya,
      Faction.NUIA to row.nuia,
      Faction.PIRATE to row.pirate
    ).forEach { (faction, value) ->
      val factionColor = factionHighlightColor(faction)
      Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
      ) {
        Text(factionLabel(faction), color = factionColor, fontSize = 10.sp, modifier = Modifier.widthIn(max = 68.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box(Modifier.weight(1f).widthIn(max = 100.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = 0.08f))) {
          Box(Modifier.fillMaxWidth(if (max > 0) (value.toDouble() / max).toFloat() else 0f).fillMaxHeight().background(factionColor.copy(alpha = 0.85f)))
        }
        Text(
          value.humanReadableAbbreviation(), color = metricColor, fontSize = 10.sp,
          textAlign = TextAlign.End, modifier = Modifier.width(48.dp)
        )
      }
    }
  }
}

@Composable
private fun factionLabel(faction: Faction): String = when (faction) {
  Faction.HARANYA -> stringResource(Res.string.skill_breakdowns_haranya)
  Faction.NUIA -> stringResource(Res.string.skill_breakdowns_nuia)
  Faction.PIRATE -> stringResource(Res.string.skill_breakdowns_pirates)
  else -> faction.value
}
