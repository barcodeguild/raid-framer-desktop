package com.reoky.raidframer.core.helpers

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.reoky.raidframer.core.config.RFConfig
import com.reoky.raidframer.core.definitions.SkillTreeType
import com.reoky.raidframer.core.model.Faction
import com.reoky.raidframer.core.model.PlayerRole

/*
 * General colors to be used throughout the app.
 */
object RFColors {
  // Dark theme palette
  val CardBackground = Color(0xFF1A1A1A)
  val PopupBackground = Color(0xFF1A1A2E) // Slightly blue-tinted for popup surfaces
  val CardBorder = Color(0xFF2A2A2A) // Subtle lighter border
  val CardBorderAccent = Color(0xFF4A1A1A) // Very subtle red tint for hover/focus

  // Icon/Badge backgrounds
  val IconBackground = Color(0xFF2A1A1A)
  val IconBorder = Color(0xFF5A2020) // Muted red border
  val BadgeBackground = Color(0xFF2A2A2A)
  val DebuffBadgeBackground = Color(0xFF3A1A1A)

  // Text colors
  val TextPrimary = Color(0xFFE0E0E0)
  val TestCaption = Color(0xFFC0C0C0)
  val TextSecondary = Color(0xFFB0B0B0)
  val TextTertiary = Color(0xFF8B8B8B)
  val TextDisabled = Color(0xFF5A5A5A)

  // Accent colors
  val AccentRed = Color(0xFFDC143C)
  val AccentRedMuted = Color(0xFFD08080)

  // UI indicator colors
  val IndicatorAmber = Color(0xFFE8B868) // Softer amber for in-raid only indicators

  // Update / dialog colors
  val UpdateGreen = Color(0xFF66BB6A)
  val UpdateGold = Color(0xFFFFCA28)
  val LinkBlue = Color(0xFF64B5F6)

  val dpsOrange = Color(249, 191, 59, 255)
  val healsGreen = Color(105, 235, 113, 255)
  val ccCyan = Color.Cyan

  // Battle graph mode colors
  val killsRed = Color(0xFFDC143C)       // Crimson — kills graph mode
  val buffsBlue = Color(0xFFFFCA28)      // Gold — buffs graph mode (same as itemSkillYellow)
  val debuffsPurple = Color(0xFFAB47BC)  // Purple — debuffs graph mode (same as silencePurple)
  // Loot buff accent — purple for royalty. Used in the raid loot breakdown and rankings.
  val lootBuffColor = Color(0xFFAB47BC)

  // Composition skill-tree accents
  val treeArchery = Color(0xFFE6A23C)
  val treeAuramancy = Color(0xFF57D6C2)
  val treeBattlerage = Color(0xFFE85D5D)
  val treeDefense = Color(0xFF8C9AA8)
  val treeGunslinger = Color(0xFFB58CFF)
  val treeMalediction = Color(0xFF8B5CF6)
  val treeOccultism = Color(0xFF6F7BF7)
  val treeShadowplay = Color(0xFF4B8DFF)
  val treeSongcraft = Color(0xFFFFD166)
  val treeSorcery = Color(0xFFFF8A65)
  val treeSpelldance = Color(0xFFFF77B7)
  val treeSwiftblade = Color(0xFF7DD3FC)
  val treeVitalism = Color(0xFF65D68A)
  val treeWitchcraft = Color(0xFFC084FC)

  // Graph node faction colors (perspective-based)
  val graphNodeAllied = Color(0xFF36F1CC)
  val graphNodeEnemy = Color.Red.copy(alpha = 0.75f)
  val graphNodePirate = Color(0xFFE56CAB)
  val graphNodeNeutral = Color(0xFF808080)
  val graphNodeMob = Color(0xFFD4AF37) // solid gold-yellow for mobs (game uses #9b9555)

  // Per-faction kill ranking colors
  val killsHaranyaGreen = Color(0xFF66BB6A)
  val killsNuiaOrange = Color(0xFFFFA726)
  val killsPirateRed = Color(0xFFEF5350)

  // Utility stat colors
  val potionTeal = Color(0xFF26A69A)
  val gliderBlue = Color(0xFF42A5F5)
  val itemSkillYellow = Color(0xFFFFCA28)

  // Custom category ranking colors
  val charmPink = Color(0xFFEC407A)
  val silencePurple = Color(0xFFAB47BC)
  val distressPurple = Color(0xFF7E57C2)
  val freezeIceBlue = Color(0xFF4FC3F7)
  val tripsAmber = Color(0xFFFFB300)
  val bubblesCyan = Color(0xFF00BCD4)
  val bracingsGreen = Color(0xFF66BB6A)
  val shieldStripOrange = Color(0xFFE64A19)
  val weaponDisablesRed = Color(0xFFE53935)
  val potionDisablesPurple = Color(0xFF7E57C2)
  val bdGliderTeal = Color(0xFF26A69A)
  val crystalWingsBlue = Color(0xFF29B6F6)
  val gliderDisablesPink = Color(0xFFEC407A)
  val provokesDeepPurple = Color(0xFF5C6BC0)
  val defianceGold = Color(0xFFFFD54F)
  val gardenDefianceBlue = Color(0xFF42A5F5)
  val purgeGreen = Color(0xFF66BB6A)
  val sacDancePurple = Color(0xFFBA68C8)
  val deepTranquilityTeal = Color(0xFF00ACC1)
  val deedendDebuffRed = Color(0xFFEF5350)
  val throwDaggerAmber = Color(0xFFFFA726)
  val stunDeepRed = Color(0xFFC62828)
  val staggerBrown = Color(0xFF8D6E63)
  val petrificationGray = Color(0xFF90A4AE)
  val absorbLifeforceMagenta = Color(0xFFE040FB)
  val corrosiveBarrageLime = Color(0xFFCDDC39)
  val blindedByCrowsDark = Color(0xFF455A64)
  val mistSunderCyan = Color(0xFF00BCD4)
  val regularSunderOrange = Color(0xFFFF7043)
  val impaleImmunitySteel = Color(0xFF78909C)
  val protectiveWingsGold = Color(0xFFFFD54F)
  val courageousActionBright = Color(0xFFFFAB40)
  val manaBarrierBlue = Color(0xFF42A5F5)
  val reviveGhostWhite = Color(0xFFE0E0E0)
  val avoidanceBlockBlue = Color(0xFF42A5F5)
  val avoidanceParryAmber = Color(0xFFFFB300)
  val avoidanceEvadeGreen = Color(0xFF66BB6A)
  val avoidanceImmunePurple = Color(0xFFAB47BC)
  val avoidanceMissGray = Color(0xFF90A4AE)
  val avoidanceAbsorbCyan = Color(0xFF4DD0E1)

  // Hit quality stat colors (10/11/26)
  val critGold = Color(0xFFFFD54F)
  val maxHitRed = Color(0xFFFF6E40)
  val averageHitTeal = Color(0xFF26A69A)

  // Songcraft triplet tracking (10/18/26)
  // AoE triplet
  val dissonanceQuakeRed = Color(0xFFD32F2F)
  val criticalDiscordAoEPurple = Color(0xFF8E24AA)
  val shackleOrange = Color(0xFFFF6D00)
  // Non-AoE triplet
  val dissonanceNonAoEYellow = Color(0xFFFFC107)
  val criticalDiscordNonAoEPink = Color(0xFFF06292)
  val battleHymnGold = Color(0xFFFFAB00)

  // Banishment / shackle / backdraft (11/28/26)
  val banishmentPurple = Color(0xFF9C27B0)
  val backdraftOrange = Color(0xFFFF5722)
  val mistRetributionTeal = Color(0xFF26C6DA)
  val enervatedPurple = Color(0xFF8E24AA)
  val enervatedGaleBlue = Color(0xFF42A5F5)
  val enervatedLightningYellow = Color(0xFFFFD54F)

  // Stillness tracking colors (11/03/26)
  val stillnessCleanses = Color(0xFF64B5F6) // Light blue
  val stillnessDispels = Color(0xFFEF5350) // Red
  val stillnessCharmsCleansed = Color(0xFFAB47BC) // Purple
  val stillnessMostAffected = Color(0xFF26A69A) // Teal
  val stillnessAvgAffected = Color(0xFF7E57C2) // Deep purple
  val stillnessLeastAffected = Color(0xFFD4E157) // Lime

  // Kill damage tracking colors (11/03/26)
  val damageTowardsKillsMD = Color(0xFFFF7043) // Deep orange
  val damageTowardsKillsKB = Color(0xFFEC407A) // Pink
  val sacDanceLivesSaved = Color(0xFF29B6F6) // Sky blue

  // Overlay background
  val OverlayBackground = Color(0xFF121212)

  // Tech analysis colors
  val techHealLoop = Color(0xFF00E676)
  val techHealFocus = Color(0xFF69F0AE)
  val techNeedsHeals = Color(0xFFFF5252)
  val techMvpHeals = Color(0xFF00BCD4)
  val techFocusedTarget = Color(0xFFFF6D00)
  val techHighDmgNoKills = Color(0xFFFF1744)
  val techDidntCharm = Color(0xFFE040FB)
  val techSpellDominance = Color(0xFFFF9100)
  val techMvpDps = Color(0xFFFFD740)
  val techMvpCc = Color(0xFF40C4FF)
  val techDistressCombo = Color(0xFFB388FF)
  val techNoTigerStrikes = Color(0xFFFF6E40)

  // Gear score histogram gradient colors (low to high gear)
  val gearRed = Color(0xFFFF1744)
  val gearOrange = Color(0xFFFF9800)
  val gearYellow = Color(0xFFFFEB3B)
  val gearGreen = Color(0xFF8BC34A)
  val gearBlue = Color(0xFF03A9F4)
  val gearCyan = Color(0xFF00E5FF)
  val gearUnknown = Color(0xFF666666)

  // Raid Caller / Leader overlay colors
  val callerCoherenceRender = Color(0xFF29B6F6) // blue — Render (<120m)
  val callerCoherenceRaid = Color(0xFF66BB6A)   // green — Raid (<60m)
  val callerCoherenceClump = Color(0xFFFFCA28)  // gold — Clump (<15m)
  val callerAvgGs = Color(0xFF7CFF8A)           // bright green — pops against the gear text
  val callerLowestGs = Color(0xFFFFA726)        // orange
  val callerHighestGs = Color(0xFF42A5F5)       // blue
  val callerMainRaid = Color(0xFF36F1CC)        // teal
  val callerCoRaid = Color(0xFFE56CAB)          // pink
  val callerMetaMelee = Color(0xFFE85D5D)       // red
  val callerMetaMage = Color(0xFFFF8A65)        // orange
  val callerMetaDancer = Color(0xFFFF77B7)      // pink
  val callerMetaRanged = Color(0xFF4B8DFF)      // blue
  val callerMetaNonMeta = Color(0xFF9E9E9E)     // gray
  // Rebirth Trauma pie chart bucket colors (gear-score breakdown gradient)
  val traumaNone = Color(0xFF03A9F4)            // blue — Minimal/None
  val traumaShort = Color(0xFF8BC34A)           // green — 15-45s
  val traumaMedium = Color(0xFFFF9800)          // orange — 45s-1m30s
  val traumaHigh = Color(0xFFFF6D00)            // orange-red — 1m30s-2m
  val traumaCritical = Color(0xFFFF1744)        // red — 2m+

  // Editable Meta Specs editor (08/25/26)
  val metaSpecCustom = Color.White                      // custom (non-stock) specs render white + bold
  val metaSpecTagBg = Color(0xFF2A2A2A)                 // tag/chip background
  val metaSpecTagBgCustom = Color(0xFF3A2A2A)           // slightly red-tinted bg for custom tags
  val metaSpecTagBorder = Color(0xFF5A2020)             // muted red border
  val metaSpecPlus = Color(0xFF66BB6A)                  // add (+) green
  val metaSpecRemove = Color(0xFFE53935)                // remove (x) red
  val metaSpecPickerAccent = Color(0xFFDC143C)          // picker highlight (matches AccentRed)

  // "Well" background used for inset content surfaces (e.g. PlayerCard wells).
  val WellColor = CardBackground.copy(alpha = 0.72f)

  // Buff History graph colors
  val buffHistoryBuffed = Color(0xFF36F1CC)        // Same-faction cyan — buffed players
  val buffHistoryNotScannable = Color(0xFF8B8B8B)  // Grey — not scannable players
  val buffHistoryLootBuff = Color(0xFFAB47BC)      // Purple — loot percentage (same as lootBuffColor)
  val buffHistoryUnbuffed = Color(0xFFFF7777)      // Light red — unbuffed players (total - buffed - not scannable)
  val buffHistoryUptime = Color(0xFF7CFF8A)        // Green — buffed share badge and ✓ marks (same as callerAvgGs)

  // Buff History surfaces, layered panel > card > header tint > inset plot well
  val buffHistoryPanel = Color(0xFF0A0F11).copy(alpha = 0.45f)
  val buffHistoryCard = Color(0xFF0E1315).copy(alpha = 0.72f)
  val buffHistoryHeaderTint = Color.White.copy(alpha = 0.04f)
  val buffHistoryRowTint = Color.White.copy(alpha = 0.025f)
  val buffHistoryHairline = Color.White.copy(alpha = 0.07f)
  val buffHistoryMenu = Color(0xFF14181A)
  val buffHistoryPlotWell = Color(0xFF05090B).copy(alpha = 0.35f)
}

/** Per-skill-tree accent color, shared by the spec-type picker and composition rendering. */
fun SkillTreeType.accentColor(): Color = when (this) {
  SkillTreeType.ARCHERY -> RFColors.treeArchery
  SkillTreeType.AURAMANCY -> RFColors.treeAuramancy
  SkillTreeType.BATTLERAGE -> RFColors.treeBattlerage
  SkillTreeType.DEFENSE -> RFColors.treeDefense
  SkillTreeType.GUNSLINGER -> RFColors.treeGunslinger
  SkillTreeType.MALEDICTION -> RFColors.treeMalediction
  SkillTreeType.OCCULTISM -> RFColors.treeOccultism
  SkillTreeType.SHADOWPLAY -> RFColors.treeShadowplay
  SkillTreeType.SONGCRAFT -> RFColors.treeSongcraft
  SkillTreeType.SORCERY -> RFColors.treeSorcery
  SkillTreeType.SPELLDANCE -> RFColors.treeSpelldance
  SkillTreeType.SWIFTBLADE -> RFColors.treeSwiftblade
  SkillTreeType.VITALISM -> RFColors.treeVitalism
  SkillTreeType.WITCHCRAFT -> RFColors.treeWitchcraft
}

enum class RFGraphColor(val color: Color) {
  RED(Color.Red),
  GREEN(Color.Green),
  BLUE(Color.Blue),
  YELLOW(Color.Yellow),
  CYAN(Color.Cyan),
  MAGENTA(Color.Magenta),
  ORANGE(Color(249, 191, 59, 255))
}


/*
 * For portraying raid frames designed to match the look and feel of the game.
 */
object RaidColors {
  val Green = Color(0xFF91A660)
  val Pink = Color(0xFFD493D3)
  val Red = Color(0xFFA54851)
  val Purple = Color(0xFF8369CD)
  val Blue = Color(0xFF4F93C0)
  val FrameBorder = Color(0xFF3E3E3E)
  val ManaBarBlue = Color(0xFF204ABF)
}

/*
 * Get the highlight color associated with a player faction based on a given faction's perspective
 * of another player's faction.
 */
fun Faction.getFactionHighlightColor(faction: Faction): Color {
  return when (this) {
    Faction.HARANYA -> when (faction) {
      Faction.HARANYA -> Color(0xFF36F1CC)
      Faction.NUIA -> Color.Red.copy(alpha = 0.75f)
      Faction.PIRATE -> Color(0xFFE56CAB)
      Faction.UNKNOWN -> Color.Transparent
    }
    Faction.NUIA -> when (faction) {
      Faction.HARANYA -> Color.Red.copy(alpha = 0.75f)
      Faction.NUIA -> Color(0xFF36F1CC)
      Faction.PIRATE -> Color(0xFFE56CAB)
      Faction.UNKNOWN -> Color.Transparent
    }
    Faction.PIRATE -> when (faction) {
      Faction.HARANYA -> Color(0xFFE56CAB)
      Faction.NUIA -> Color.Red.copy(alpha = 0.75f)
      Faction.PIRATE -> Color.Yellow.copy(alpha = 0.75f)
      Faction.UNKNOWN -> Color.Transparent
    }
    Faction.UNKNOWN -> Color.Transparent
  }
}

/**
 * Returns the highlight color for [target] from the perspective of the current player's faction
 * (as configured in RFConfig). Falls back to a per-faction accent when the perspective is unknown
 * so faction-colored legends/charts keep their visual variety instead of all turning grey.
 */
fun factionHighlightColor(target: Faction): Color {
  val perspective = Faction.fromString(RFConfig.state.value.playerFaction)
  return perspective.getFactionHighlightColor(target)
    .takeUnless { it == Color.Transparent }
    ?: when (target) {
      Faction.HARANYA -> Color(0xFFAB47BC)
      Faction.NUIA -> Color(0xFFEC407A)
      Faction.PIRATE -> Color(0xFF7E57C2)
      Faction.UNKNOWN -> RFColors.TextPrimary
    }
}

/**
 * Returns black or white depending on which provides better contrast against the given background color.
 * Uses the WCAG 2.0 relative luminance formula.
 */
fun Color.contrastTextColor(): Color {
  val r = (red * 255).toInt()
  val g = (green * 255).toInt()
  val b = (blue * 255).toInt()
  // Compute perceived luminance (ITU-R BT.601)
  val luminance = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
  return if (luminance > 0.5) Color.Black else Color.White
}

/**
 * Vertical gradient that lives only within a chart band's own span of the drawing surface: bright
 * under the band's top edge, fading out toward its baseline. The gradient spans the full drawing
 * area it is applied to, so [topFraction]/[bottomFraction] (0..1 of that surface) map exactly onto
 * it. Stacked bands stay visually disjoint because each fill samples only its own fraction range
 * and never overlaps a neighbouring fill.
 */
fun Color.verticalBandBrush(
  topFraction: Float,
  bottomFraction: Float,
  topAlpha: Float,
  bottomAlpha: Float
): Brush {
  val top = topFraction.coerceIn(0f, 1f)
  val bottom = bottomFraction.coerceIn(top, 1f)
  return Brush.verticalGradient(
    colorStops = arrayOf(
      top to copy(alpha = topAlpha),
      bottom to copy(alpha = bottomAlpha)
    )
  )
}

/*
 * Get the graph node color for a target faction from the viewer's faction perspective.
 * Uses RFColors constants for consistency across the battle graph.
 */
fun Faction.getGraphNodeColor(targetFaction: Faction): Color {
  return when (this) {
    Faction.HARANYA -> when (targetFaction) {
      Faction.HARANYA -> RFColors.graphNodeAllied
      Faction.NUIA -> RFColors.graphNodeEnemy
      Faction.PIRATE -> RFColors.graphNodePirate
      Faction.UNKNOWN -> RFColors.graphNodeNeutral
    }
    Faction.NUIA -> when (targetFaction) {
      Faction.HARANYA -> RFColors.graphNodeEnemy
      Faction.NUIA -> RFColors.graphNodeAllied
      Faction.PIRATE -> RFColors.graphNodePirate
      Faction.UNKNOWN -> RFColors.graphNodeNeutral
    }
    Faction.PIRATE -> when (targetFaction) {
      Faction.HARANYA -> RFColors.graphNodePirate
      Faction.NUIA -> RFColors.graphNodeEnemy
      Faction.PIRATE -> Color.Yellow.copy(alpha = 0.75f)
      Faction.UNKNOWN -> RFColors.graphNodeNeutral
    }
    Faction.UNKNOWN -> RFColors.graphNodeNeutral
  }
}

/*
 * Get the raid frame color associated with a player role.
 */
fun PlayerRole.getRaidColor(): Color {
  return when (this) {
    PlayerRole.BLUE -> RaidColors.Blue
    PlayerRole.GREEN -> RaidColors.Green
    PlayerRole.PINK -> RaidColors.Pink
    PlayerRole.RED -> RaidColors.Red
    PlayerRole.PURPLE -> RaidColors.Purple
    PlayerRole.UNKNOWN -> RaidColors.FrameBorder
  }
}


/*
 * Pick the next color that is not already used from a predefined list randomly.
 */
fun pickNextColor(usedColors: Set<RFGraphColor>): RFGraphColor {
  val availableColors = RFGraphColor.entries
  val unusedColors = availableColors.filter { it !in usedColors }
  if (unusedColors.isNotEmpty()) {
    return unusedColors.random()
  }
  return RFGraphColor.ORANGE // default if all colors are used
}

/**
 * Maps a 0.0-1.0 value to a color spectrum: Black -> Hue Cycle -> White. This takes a slider float from 0f to 1f
 * and gibs a color from that.
 */
fun sliderValueToColor(value: Float): Int {
  return when {
    value <= 0f -> Color.Black.toArgb()
    value >= 1f -> Color.White.toArgb()
    value < 0.1f -> {
      // Smooth transition from Black to full saturation
      val v = value * 10f
      Color.hsv(0f, 1f, v).toArgb()
    }
    value > 0.9f -> {
      // Smooth transition from full saturation to White
      val v = (value - 0.9f) * 10f
      Color.hsv(0f, 1f - v, 1f).toArgb()
    }
    else -> {
      // Hue cycle
      val hue = ((value - 0.1f) / 0.8f) * 360f
      Color.hsv(hue, 1f, 1f).toArgb()
    }
  }
}

/**
 * Maps an ARGB color back to a 0.0-1.0 slider value.
 */
fun colorToSliderValue(colorInt: Int): Float {
  val c = Color(colorInt)
  val r = c.red
  val g = c.green
  val b = c.blue
  val max = maxOf(r, maxOf(g, b))
  val min = minOf(r, minOf(g, b))
  val delta = max - min
  val saturation = if (max == 0f) 0f else delta / max
  val value = max

  return when {
    max == 0f -> 0f
    max == 1f && saturation == 0f -> 1f
    saturation > 0.1f -> {
      val hue = if (delta == 0f) 0f else {
        val h = when {
          max == r -> (g - b) / delta
          max == g -> 2f + (b - r) / delta
          else -> 4f + (r - g) / delta
        }
        (h * 60f).let { if (it < 0) it + 360f else it }
      }
      (hue / 360f * 0.8f) + 0.1f
    }
    else -> value
  }
}
