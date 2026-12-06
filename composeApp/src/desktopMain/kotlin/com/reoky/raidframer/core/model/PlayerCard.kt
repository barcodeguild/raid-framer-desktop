package com.reoky.raidframer.core.model

import androidx.compose.ui.graphics.Color
import com.reoky.raidframer.core.database.*
import com.reoky.raidframer.core.helpers.RFColors
import org.jetbrains.compose.resources.StringResource
import raid_framer_desktop.composeapp.generated.resources.Res
import raid_framer_desktop.composeapp.generated.resources.life_mend_quality_excellent
import raid_framer_desktop.composeapp.generated.resources.life_mend_quality_good
import raid_framer_desktop.composeapp.generated.resources.life_mend_quality_hurting
import raid_framer_desktop.composeapp.generated.resources.life_mend_quality_none
import raid_framer_desktop.composeapp.generated.resources.life_mend_quality_poor

/**
 * Quality metric for Life Mend heal amounts (buff 25875).
 * Based on the raw heal amount shown in the tooltip.
 * Colors match the gear score gradient for visual consistency.
 */
enum class LifeMendQuality(val labelRes: StringResource, val color: Color) {
  NONE(Res.string.life_mend_quality_none, Color.Gray),
  HURTING(Res.string.life_mend_quality_hurting, RFColors.gearRed),        // Red — 0-11k
  POOR(Res.string.life_mend_quality_poor, RFColors.gearOrange),        // Orange — 11-13k
  GOOD(Res.string.life_mend_quality_good, RFColors.gearGreen),                 // Green — 13-15k
  EXCELLENT(Res.string.life_mend_quality_excellent, RFColors.gearBlue);        // Blue — 15k+

  companion object {
    fun fromAverage(avg: Int): LifeMendQuality = when {
      avg <= 0 -> NONE
      avg < 11000 -> HURTING
      avg < 13000 -> POOR
      avg < 15000 -> GOOD
      else -> EXCELLENT
    }
  }
}

/**
 * Represents a real player character with associated cached data and recent events.
 *
 * See: [PlayerCacheEntity] for database storage, and also PlayerCardExtensions for helper methods. eek
 */
data class PlayerCard(
  val name: String, // player character name
  val recentCids: List<String>, // these change so keeping a list
  val lastEvent: Long, // timestamp of the last event seen for this player
  val lastKnownFaction: String = Faction.UNKNOWN.value, // see Faction definitions
  val lastKnownFactionStatus: String = FactionStatus.UNKNOWN.value, // friendly / hostile / neutral
  val lastKnownGuild: String = "", // string (not used for anything yet, thinking maybe dominion / duels support for future release)
  val lastKnownGearScore: Int = 0, // cached gear score for quick access
  val lastGliderUse: Long = 0L, // this is because of a game bug where the glider debuff is applied twice for every wing closing event (we simply don't allow more than one open in the same second as a safeguard)
  val lastItemUse: Long = 0L, // cooldown to help prevent double counting of item uses
  val currentBuild: String,
  val currentRole: Int = -1, // current spec / role int value
  val leaderships: Int = 0, // 0 = none, 1 = raid lead, 2 = guild lead, 3 = faction hero, 4 = shot-caller, 5 = gm (reserved for admins use if they use this)

  // cache management for player data
  val isLoaded: Boolean = false,
  val isRealPlayer: Boolean = false, // determined after some analysis
  val isShotcaller: Boolean = false, // is the player a shotcaller (frequently issues commands in voice chat, determined externally)
  val realPlayerBehaviorMetric: Long = 0L, // session-only metric incremented by player-only spell casts, item uses, glider uses
  val cache: PlayerCacheEntity?, // saved to the database

  // important buffs/debuffs currently active on the player
  val isBuildingAggression: Boolean = false,
  val isCharmed: Boolean = false,
  val isDistressed: Boolean = false,

  // held in memory only for each player, this prevents having singular exhaustive lists of events like before
  // are cleared between sessions and not persisted to the database
  val recentCastSuccessfulCastEvents: List<SuccessfulCastEvent> = listOf(),
  val recentCastEvents: List<CastingEvent> = listOf(),
  val recentDamageEvents: List<DamageEvent> = listOf(),
  val recentHealEvents: List<HealEvent> = listOf(),
  val recentBuffGainedEvents: List<BuffGainedEvent> = listOf(),
  val recentBuffEndedEvents: List<BuffEndedEvent> = listOf(),
  val recentDebuffGainedEvents: List<DebuffGainedEvent> = listOf(),
  val recentDebuffEndedEvents: List<DebuffEndedEvent> = listOf(),
  val recentKills: Map<Long, String> = mapOf(), // Timestamp -> Victim Name
  val recentKilledBys: Map<Long, String> = mapOf(), // Timestamp -> Killer Name (stored in reverse for ez lookup)
  val recentKillsKB: Map<Long, String> = mapOf(), // Timestamp -> Victim Name (Killing Blow Method)
  val recentKilledByKB: Map<Long, String> = mapOf(), // Timestamp -> Killer Name (Killing Blow Method)
  val recentSkillItemUsages: List<Triple<Long, StringResource, String>> = listOf(), // List of Timestamp, Item Name Resource (because of i18n), and Target Name

  // cost more memory but useful for quick access and uses less CPU than scanning all events on all cards
  // this solution is similar to what facebook did before switching to graph databases; effectively storing some data twice by stashing it all in memcached
  // don't look at me aaaaaaaaaa
  val recentBuffAppliedEvents: List<BuffAppliedEvent> = listOf(),
  val recentDebuffAppliedEvents: List<DebuffAppliedEvent> = listOf(),
  val recentAvoidanceEvents: List<AvoidanceEvent> = listOf(),

  // session edge weights for battle graph: per-player adjacency lists (graph-database style)
  val sessionDamageToPlayer: Map<String, Long> = mapOf(),   // target name -> damage dealt to them
  val sessionDamageFromPlayer: Map<String, Long> = mapOf(), // source name -> damage received from them
  val sessionHealToPlayer: Map<String, Long> = mapOf(),     // target name -> heals done to them
  val sessionHealFromPlayer: Map<String, Long> = mapOf(),   // source name -> heals received from them
  val sessionCCToPlayer: Map<String, Int> = mapOf(),        // target name -> CC applied to them
  val sessionCCFromPlayer: Map<String, Int> = mapOf(),      // source name -> CC received from them

  // per-target spell breakdowns for battle graph edge hover details
  val sessionDamageToPlayerBySpell: Map<String, Map<String, Long>> = mapOf(),  // target -> spell -> damage
  val sessionHealToPlayerBySpell: Map<String, Map<String, Long>> = mapOf(),    // target -> spell -> heal
  val sessionCCToPlayerBySpell: Map<String, Map<String, Int>> = mapOf(),       // target -> debuff -> count

  // Kill adjacency for battle graph
  val sessionKillsToPlayer: Map<String, Int> = mapOf(),                         // victim -> kill count (most-damage method)
  val sessionKillsToPlayerBySpell: Map<String, Map<String, Long>> = mapOf(),    // victim -> spell -> cumulative damage in pre-death windows

  // Debuff adjacency for battle graph (ALL debuffs)
  val sessionDebuffToPlayer: Map<String, Int> = mapOf(),                         // target -> debuff count
  val sessionDebuffToPlayerBySpell: Map<String, Map<String, Int>> = mapOf(),    // target -> debuff name -> count

  // Buff adjacency for battle graph
  val sessionBuffToPlayer: Map<String, Int> = mapOf(),                           // target -> buff count
  val sessionBuffToPlayerBySpell: Map<String, Map<String, Int>> = mapOf(),      // target -> buff name -> count

  // Charm adjacency for battle graph
  val sessionCharmToPlayer: Map<String, Int> = mapOf(),                          // target -> charm count
  val sessionCharmToPlayerBySpell: Map<String, Map<String, Int>> = mapOf(),     // target -> debuff name -> count

  // Distress adjacency for battle graph
  val sessionDistressToPlayer: Map<String, Int> = mapOf(),                       // target -> distress count
  val sessionDistressToPlayerBySpell: Map<String, Map<String, Int>> = mapOf(),  // target -> debuff name -> count

  // Silence adjacency for battle graph
  val sessionSilenceToPlayer: Map<String, Int> = mapOf(),                        // target -> silence count
  val sessionSilenceToPlayerBySpell: Map<String, Map<String, Int>> = mapOf(),   // target -> debuff name -> count

  // Per-spell aggregate maps for dropdown filtering
  val sessionSpellBuffMap: Map<String, Int> = mapOf(),     // buff name -> total count across all targets
  val sessionSpellDebuffMap: Map<String, Int> = mapOf(),   // debuff name -> total count across all targets

  // session counter totals : when a new session starts, these reset to 0 and the totals are written to the database cache
  val sessionSpellDamageMap: Map<String, Long> = mapOf(), // spell name -> total damage dealt this session (never capped, used for accurate spell breakdown)
  val sessionSpellHealMap: Map<String, Long> = mapOf(), // spell name -> total healing done this session
  val sessionSpellCCMap: Map<String, Int> = mapOf(), // debuff name -> count of CC applied this session
  val sessionActivityStartTimestamp: Long = 0L,
  val sessionActivityEndTimestamp: Long = 0L,
  val sessionActivityByMinute: Map<Long, Long> = mapOf(),
  val sessionDamageTotal: Long = 0L,
  val sessionHealTotal: Long = 0L,
  val sessionCCTotal: Int = 0, // only crowd control effects (Snare, Stun, Silence, Trip, etc)
  val sessionBuffTotal: Int = 0, // all buffs (including sac applications of encouragement)
  val sessionDebuffTotal: Int = 0, // all debuffs
  val sessionCharmTotal: Int = 0,
  val sessionSongsTotal: Int = 0,
  val sessionDistressTotal: Int = 0,
  val sessionSilenceTotal: Int = 0,
  val sessionGliderTotal: Int = 0,
  val sessionItemSkillTotal: Int = 0,
  val sessionPotionTotal: Int = 0,
  val sessionKillTotal: Int = 0,
  val sessionKillTotalKB: Int = 0,
  val sessionDeathTotal: Int = 0,
  val sessionDamageTakenTotal: Int = 0,
  val sessionHealsReceivedTotal: Int = 0,
  val sessionOdeHealsTotal: Long = 0,
  val sessionTigerStrikeTotal: Int = 0,
  val sessionFreezeTotal: Int = 0,
  val sessionTripsTotal: Int = 0,
  val sessionBubblesTotal: Int = 0,
  val sessionBracingsTotal: Int = 0,
  val sessionShieldStripTotal: Int = 0,
  val sessionWeaponDisablesTotal: Int = 0,
  val sessionPotionDisablesTotal: Int = 0,
  val sessionBdGliderTotal: Int = 0,
  val sessionCrystalWingsTotal: Int = 0,
  val sessionGliderDisablesTotal: Int = 0,
  val sessionProvokedTotal: Int = 0,
  val sessionDefianceTotal: Int = 0,
  val sessionGardenDefianceTotal: Int = 0,
  val sessionPurgeTotal: Int = 0,
  val sessionSacDanceTotal: Int = 0,
  val sessionDeepTranquilityTotal: Int = 0,
  val sessionThrowDaggerTotal: Int = 0,
  val sessionStunsTotal: Int = 0,
  val sessionStaggersTotal: Int = 0,
  val sessionPetrificationTotal: Int = 0,
  val sessionAbsorbLifeforceTotal: Int = 0,
  val sessionCorrosiveBarrageTotal: Int = 0,
  val sessionBlindedByCrowsTotal: Int = 0,
  val sessionMistSunderTotal: Int = 0,
  val sessionRegularSunderTotal: Int = 0,
  val sessionImpaleImmunityTotal: Int = 0,
  val sessionProtectiveWingsTotal: Int = 0,
  val sessionCourageousActionTotal: Int = 0,
  val sessionManaBarrierTotal: Int = 0,
  val sessionReviveTotal: Int = 0,
  val sessionDeependDebuffTotal: Int = 0,
  // Songcraft triplet tracking (10/18/26)
  // AoE triplet
  val sessionDissonanceQuakeTotal: Int = 0,
  val sessionCriticalDiscordAoETotal: Int = 0,
  val sessionShackleTotal: Int = 0,
  // Non-AoE triplet
  val sessionDissonanceNonAoETotal: Int = 0,
  val sessionCriticalDiscordNonAoETotal: Int = 0,
  val sessionBattleHymnTotal: Int = 0,
  // Banishment / shackle / backdraft (11/28/26)
  val sessionBanishmentTotal: Int = 0,
  val sessionBackdraftDamage: Long = 0L,
  // Mist Retribution buff duration + casts (11/28/26)
  val sessionMistRetributionCasts: Int = 0,
  val sessionMistRetributionMs: Long = 0L,
  val mistRetributionActiveSince: Long = 0L,
  val mistRetributionActiveClaimedMs: Long = 0L,
  // Enervated variants (11/28/26)
  val sessionEnervatedTotal: Int = 0,
  val sessionEnervatedGaleTotal: Int = 0,
  val sessionEnervatedLightningTotal: Int = 0,
  // Stillness tracking (11/03/26) — cleanses, dispels, charms, and affected enemy counts
  val sessionStillnessCleanses: Int = 0,
  val sessionStillnessDispels: Int = 0,
  val sessionStillnessCharmsCleansed: Int = 0,
  val sessionStillnessCastCount: Int = 0, // number of successful Stillness casts (hit ≥1 target)
  val sessionStillnessMostAffectedEnemies: Int = 0,
  val sessionStillnessAverageAffectedEnemies: Int = 0,
  val sessionStillnessLeastAffectedEnemies: Int = 0,
  // Kill damage tracking (11/03/26) — damage credited towards kills
  val sessionDamageTowardsKillsMD: Long = 0L,
  val sessionDamageTowardsKillsKB: Long = 0L,
  // Sacred Dance placeholder (11/03/26) — logic to be implemented later
  val sessionSacDanceLivesSaved: Int = 0,
  val sessionBlockTotal: Int = 0, // times this player avoided via BLOCK (target-side)
  val sessionParryTotal: Int = 0, // times via PARRY (target-side)
  val sessionBlockMitigated: Long = 0L, // HP prevented by blocks (back-calculated from damage taken)
  val sessionParryMitigated: Long = 0L, // HP prevented by parries (back-calculated from damage taken)
  val sessionEvadeTotal: Int = 0, // times via DODGE (target-side)
  val sessionImmuneTotal: Int = 0, // times this player's spells were IMMUNE (source-side)
  val sessionMissTotal: Int = 0, // true MISS count (source-side)
  val sessionAbsorbTotal: Long = 0L, // HP absorbed (damage_absorbed + absorb-shield heals + block/parry mitigation)

  // Coherence: session time (milliseconds) spent with this player within each distance
  // threshold of the recorder (the user). Held in memory for the session only; not persisted.
  val sessionCoherenceRenderMs: Long = 0L, // within 120m render range
  val sessionCoherenceRaidMs: Long = 0L,   // within 60m
  val sessionCoherenceClumpMs: Long = 0L,  // within 15m

  // Loot buff tracking (held in memory for the session; not persisted as lifetime totals).
  // sessionCurrentLootBuffAmount = summed % of all loot buffs on the player right now.
  // sessionPeakLootBuffAmount     = highest summed % seen this session.
  // sessionCurrentBuffCount       = total number of buffs currently on the player (via UnitBuffCount).
  val sessionCurrentLootBuffAmount: Int = 0,
  val sessionPeakLootBuffAmount: Int = 0,
  val sessionCurrentBuffCount: Int = 0,

  // Life Mend tracking (buff 25875) — healer performance metric
  val lifeMendTotal: Int = 0,                              // total Life Mends cast this session
  val lifeMendHealAmounts: List<Int> = listOf(),           // recent heal amounts (capped at 25)
  val lifeMendAverage: Int = 0,                            // computed from amounts
  val lifeMendQuality: LifeMendQuality = LifeMendQuality.NONE,

  // Hit quality stats (10/11/26) — separated into damage (DPS) and healing categories
  val sessionCritDamageCount: Int = 0,       // critical damage hits
  val sessionCritHealCount: Int = 0,         // critical heal hits (excludes self-casts)
  val sessionDamageEventCount: Int = 0,      // total damage events (for crit % calc)
  val sessionHealEventCount: Int = 0,        // total heal events on others (for crit % calc, excludes self-casts)
  // Damage (DPS) hit quality
  val sessionMaxHitDamage: Int = 0,          // max single damage amount
  val sessionMaxHitDamageSpell: String = "", // spell name that produced the max damage hit
  val sessionDamageHitCount: Int = 0,        // total damage events (for average damage)
  // Healing hit quality (excludes self-casts)
  val sessionMaxHitHeal: Int = 0,            // max single heal amount on others
  val sessionMaxHitHealSpell: String = "",   // spell name that produced the max heal on others
  val sessionHealHitCount: Int = 0,          // total heal events on others (for average heal)
)

