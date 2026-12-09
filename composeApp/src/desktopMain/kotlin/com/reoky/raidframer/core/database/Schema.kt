package com.reoky.raidframer.core.database

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.reoky.raidframer.core.model.Faction
import com.reoky.raidframer.core.model.FactionStatus
import com.reoky.raidframer.core.model.RaidBuffGracePeriod
import com.reoky.raidframer.ui.OverlayWindowType
import org.jetbrains.compose.resources.StringResource
import raid_framer_desktop.composeapp.generated.resources.Res
import raid_framer_desktop.composeapp.generated.resources.leadership_faction_hero
import raid_framer_desktop.composeapp.generated.resources.leadership_gm
import raid_framer_desktop.composeapp.generated.resources.leadership_guild_lead
import raid_framer_desktop.composeapp.generated.resources.leadership_none
import raid_framer_desktop.composeapp.generated.resources.leadership_raid_lead
import raid_framer_desktop.composeapp.generated.resources.leadership_shot_caller

const val SCHEMA_VERSION = 60

const val MAX_EXPORT_BACKGROUND_DIMNESS = 0.70f

/*
 * Used to remember window positions since friends tend to want to position their overlays
 * how they like. ~
 */
@Entity(tableName = "window_states")
data class WindowStateEntity(
  @PrimaryKey val overlayType: String,
  val windowType: OverlayWindowType,
  val lastPositionXDp: Float,
  val lastPositionYDp: Float,
  val lastWidthDp: Float,
  val lastHeightDp: Float,
  val isVisible: Boolean
)

/*
 * Holds the configuration for the app. This is a singleton entity, so it always has id 0.
 * Similarly, the config is held in memory as a singleton object also.
 */
@Entity(tableName = "config")
data class ConfigEntity(
  @PrimaryKey val id: Int = 0, // Singleton config, always id 0
  val defaultArcheRageDirectory: String = "", // automatic path detection if empty (location of addons, logs, configs for AR)
  val tabbedDetectionEnabled: Boolean = false,
  val miniGraphEnabled: Boolean = false,
  val splitChatEnabled: Boolean = false,
  val allowPVEDamage: Boolean = false,
  val gameScheduleHotkeyEnabled: Boolean = false,
  val useSadlyDotEyeOhhh: Boolean = false,
  val windowOpacity: Float = 0.43f,
  val windowColor: Int = 0xFF000000.toInt(),
  val dragonBreathOverlayEnabled: Boolean = false,
  val killCounterMode: String = KillCounterMode.MOST_DAMAGE.name,
  val firstLaunch: Boolean = true,
  val installationFinalized: Boolean = false, // user confirmed their game directory
  val playerName: String = "", // player's own name
  val playerFaction: String = "", // player's own faction

  // companion features
  val companionEnabled: Boolean = false,
  val companionShowRaidStatus: Boolean = true,
  val companionShowCharmedInChat: Boolean = true,
  val companionShowSilencedInChat: Boolean = true,
  val companionShowDistressedInChat: Boolean = true,
  val companionPlayCharmSound: Boolean = true,

  // future-proofing for more companion marks
  // currently in lua we can only track the location / mark one target at a time
  // so these are just toggles for potential future api whitelists where maybe we could do that?
  val companionMarkHVTHealers: Boolean = false,
  val companionMarkHVTDPS: Boolean = false,
  val companionMarkHVTCrowdControl: Boolean = false,
  val companionMarkSacDancers: Boolean = true,
  val companionMarkCharmedTargets: Boolean = true,
  val companionMarkSilencedTargets: Boolean = true,
  val companionMarkDistressedTargets: Boolean = true,

  // Companion debug and info display toggles 7/11/26
  val companionShowDebugInfo: Boolean = false,
  val companionShowDeathsPerMinute: Boolean = false,

  // Combat overlay column visibility toggles
  val combatShowDamageColumn: Boolean = true,
  val combatShowHealsColumn: Boolean = true,
  val combatShowCCColumn: Boolean = true,

  // Combat overlay custom category columns (up to 3)
  val combatCustomCategory1: String = "",
  val combatCustomCategory2: String = "",
  val combatCustomCategory3: String = "",

  // Combat overlay UX
  val combatControlsFadeEnabled: Boolean = true, // fade icon controls out when cursor leaves the overlay

  // New session recording
  val lastSessionTitle: String = "",
  val lastSessionStart: Long = 0L,
  val lastSessionType: String = "",
  val lastSessionDurationMs: Long = 0L,
  val lastSessionExportDir: String = "",
  val exportIncludeRawJsonLogs: Boolean = false,
  val previousSessionStart: Long = 0L,

  // Seed table config
  val seedTableLastAppliedTimestamp: Long = 0L,
  val seedTableFileName: String = "",

  // Language preference (empty = use system locale)
  val preferredLanguage: String = "",

  // Skiko rendering backend. Applied on the next launch because it is read during startup.
  val renderingBackend: String = "DEFAULT",

  // Auto-update settings
  val autoUpdateEnabled: Boolean = true,

  // Ode to Recovery heal filtering
  val allowOdeToRecoveryCountAsHeals: Boolean = false,

  // PNG export background settings
  val exportPngEnabled: Boolean = true,
  // Comma-separated AppLocale codes for additional PNG exports. The current app language is always added.
  val exportPngLanguages: String = "",
  val exportBackgroundSelection: String = "REOKY",
  val exportCustomBackgroundPath: String = "",
  val exportBackgroundColor: Int = 0xFF000000.toInt(),
  val exportBackgroundDimness: Float = 0.20f,
  // Hide the pirate columns in PNG exports when no pirates rank in the top 50 damage/heals/CC (10/07/26)
  val exportHidePirateWhenUnranked: Boolean = true,
  val exportSkillBreakdownsEnabled: Boolean = false,
  val exportSkillBreakdownPlayerCount: Int = 50,
  val exportSkillBreakdownSpellCount: Int = 25,

  // Item Use Overlay toggle
  val itemUseOverlayEnabled: Boolean = false,

  // Combat overlay spec icons toggle
  val combatShowSpecIcons: Boolean = true,

  // Performance settings
  val performanceCompanionEnabled: Boolean = true,
  val performanceRaidBuffScanning: Boolean = true,
  val performanceBuffDebuffTracking: Boolean = true,
  val performanceRaidRosterTracking: Boolean = true,
  val performanceDuelTracking: Boolean = true,
  val performanceTargetChangedTracking: Boolean = true,
  val performanceBattleGraphEnabled: Boolean = true,
  val performanceEventHistoryDepth: Int = 500,
  val performanceBattleGraphSpellDepth: Int = 30,

  // Combat overlay as a multi-monitor tool-tip instead of a game overlay
  val combatOverlayAsTooltipEnabled: Boolean = false,

  // Raid Caller / Leader overlay (08/24/26)
  val raidCallerOverlayEnabled: Boolean = false,
  // Default Minimum Loot Buff Requirement (100-600). Unbuffed players start at 100% in-game.
  val raidCallerLootBuffThreshold: Int = 150,
  // Serialized RaidBuffRequirements (selected buff keys + flags). Synced with the RaidOverlay Buffs tab.
  // Defaults to "Light PvP": Goblet, Feast, Statue, and War Drum.
  val raidCallerBuffRequirements: String = "FEAST_RIBS,GOBLET,STATUE_BUFF,WAR_DRUM",
  // RaidBuffGracePeriod name. Synced with the RaidOverlay Buffs tab.
  val raidCallerBuffGracePeriod: String = RaidBuffGracePeriod.FIFTEEN_MINUTES.name,

  // Editable meta specs (08/25/26). Empty string means the built-in "stock" sets are in use.
  // Otherwise a JSON blob encoding the user's overrides for the six categories. See
  // core/definitions/MetaSpecsDefinition.kt for the schema and parsing.
  val customMetaSpecsJson: String = "",

  // Nearby filter state (persisted across sessions)
  val nearbySlidingWindowMinutes: Int = 15,
  val nearbyParticipationStage: Int = 1,
  val nearbyBehaviorSensitivity: Int = 0,
  val nearbyShowInRaidOnly: Boolean = false,

  // Allow Guild Buff (Gallant's Blessing) to count as fully-buffed (09/02/26)
  val raidCallerAllowGuildBuff: Boolean = true,
)

/*
 * Holds a list of players that have been seen out in the field. This cache is used to guess
 * player specs, and establish a collection of real players that have been seen in the game to
 * differentiate between real players and NPCs/mobs. When cleared, the app will have to discover
 * players again.
 *
 * NOTE (10/05/26): the table grew past the JVM's 255-slot method-descriptor limit for the
 * generated data-class constructor/copy, so the entity is split into @Embedded groups.
 * Room flattens embedded fields with identical column names, so the SQLite layout is unchanged
 * and no migration is required. Each group stays under the limit.
 */
data class PlayerCacheIdentity(
  val lastSeen: Long = System.currentTimeMillis(),
  val lastKnownSpec: String = "",
  val lastKnownLevel: Int = 0,
  val leaderships: Int = LeadershipRole.NONE.value,
  // future proofing
  val lastKnownGearScore: Int = 0,
  val lastKnownFaction: String = Faction.UNKNOWN.value,
  val lastKnownFactionStatus: String = FactionStatus.UNKNOWN.value,
  val lastKnownGuild: String = "",
  val lastKnownRegion: String = "" // unused for now
)

data class PlayerCacheGliders(
  // glider usages
  val lastBDGlider: Long = 0L,
  val lastSkyEmpGlider: Long = 0L,
  val lastKrakenGlider: Long = 0L,
  val lastCrystalWings: Long = 0L,
  val lastRocketGlider: Long = 0L,
  val lastRavenspineWings: Long = 0L,
  val lastTWTGlider: Long = 0L,
  val lastMoonshadowGlider: Long = 0L
)

data class PlayerCacheUtilityItems(
  // utility item usages
  val lastKrakenScepter: Long = 0L,
  val lastKrakenSpear: Long = 0L,
  val lastKrakenShield: Long = 0L,
  val lastLibShieldPull: Long = 0L,
  val lastGreatclub: Long = 0L,
  val lastHalcyNecklace: Long = 0L,
  val lastSoulNecklace: Long = 0L,
  val lastHonorNodachi: Long = 0L,
  val lastJolaShield: Long = 0L
)

data class PlayerCacheSnakeItems(
  // snake weapons and shield usages
  val lastSnakeGreatsword: Long = 0L,
  val lastSnakeShield: Long = 0L,
  val lastSnakeSword: Long = 0L,
  val lastSnakeAxe: Long = 0L,
  val lastSnakeScepter: Long = 0L,
  val lastSnakeGun: Long = 0L
)

data class PlayerCacheBlackDragonItems(
  // black dragon items usages
  val lastBdShield: Long = 0L,
  val lastBdClub: Long = 0L,
  val lastBdBow: Long = 0L,
  val lastBdRifle: Long = 0L,
  val lastBdStaff: Long = 0L,
  val lastBdSword: Long = 0L,
  val lastBd2hSword: Long = 0L
)

data class PlayerCacheDungeonItems(
  // anthalon items usages
  val lastAnthSetPull: Long = 0L,
  val lastGardenAnthSetPull: Long = 0L,
  // library dungeon items usages
  val lastLibBow: Long = 0L,
  val lastLibDagger: Long = 0L,
  val lastLibShortspear: Long = 0L,
  val lastLibStaff: Long = 0L,
  // serpentis dungeon items usages
  val lastSerpStaff: Long = 0L,
  val lastSerpShield: Long = 0L,
  // mistsong dungeon items usages
  val lastMistNodachi: Long = 0L,
  val lastMistDagger: Long = 0L,
  val lastMistShield: Long = 0L
)

data class PlayerCachePotions(
  // potion/buff item usages
  val lastMinorHealingPotion: Long = 0L,
  val lastMajorHealingPotion: Long = 0L,
  val lastMinorManaPotion: Long = 0L,
  val lastMajorManaPotion: Long = 0L,
  val lastWildGinseng: Long = 0L,
  val lastJinhuiWish: Long = 0L,
  val lastBlueGoblet: Long = 0L, // melee attack
  val lastYellowGoblet: Long = 0L, // ranged
  val lastPurpleGoblet: Long = 0L, // magic
  val lastPinkGoblet: Long = 0L, // heals
  val lastGrayGoblet: Long = 0L, // focus
  val lastOrangeGoblet: Long = 0L, // received damage
  val lastAncientsPotion: Long = 0L,
  val lastDahutasBubble: Long = 0L,
  val lastWhisperPotion: Long = 0L,
  val lastRedBerryFruit: Long = 0L,
  val lastBlueBerryFruit: Long = 0L,
  val lastSecretGift: Long = 0L,
  val lastHonorElixir: Long = 0L,
  val lastWonderlandPVEBook: Long = 0L
)

data class PlayerCacheLifetimeCombat(
  // lifetime stats (could be fun to track over time)
  val lifetimeTotalDamage: Long = 0L,
  val lifetimeTotalHealing: Long = 0L,
  val lifetimeTotalCCDelivered: Long = 0L,
  val lifetimeTotalBuffsApplied: Long = 0L,
  val lifetimeTotalDebuffsApplied: Long = 0L,
  val lifetimeTotalCharms: Long = 0L,
  val lifetimeTotalSongs: Long = 0L,
  val lifetimeTotalDistresses: Long = 0L,
  val lifetimeTotalSilences: Long = 0L,
  val lifetimeTotalGliderUses: Long = 0L,
  val lifetimeTotalItemSkillsUsed: Long = 0L,
  val lifetimeTotalPotionUsages: Long = 0L,
  val lifetimeTotalKills: Long = 0L,
  val lifetimeTotalKillsKB: Long = 0L,
  val lifetimeTotalDeaths: Long = 0L,
  val lifetimeTotalDamageTaken: Long = 0L,
  val lifetimeTotalHealsReceived: Long = 0L,
  val lifetimeTotalTigerStrikes: Long = 0L,
  val lifetimeTotalFreezes: Long = 0L,
  val lifetimeTotalTrips: Long = 0L,
  val lifetimeTotalBubbles: Long = 0L,
  val lifetimeTotalBracings: Long = 0L,
  val lifetimeTotalShieldStrip: Long = 0L,
  val lifetimeTotalWeaponDisables: Long = 0L,
  val lifetimeTotalPotionDisables: Long = 0L,
  val lifetimeTotalBdGlider: Long = 0L,
  val lifetimeTotalCrystalWings: Long = 0L,
  val lifetimeTotalGliderDisables: Long = 0L,
  val lifetimeTotalProvoked: Long = 0L,
  val lifetimeTotalDissonanceQuake: Long = 0L,
  val lifetimeTotalCriticalDiscordAoE: Long = 0L,
  val lifetimeTotalShackle: Long = 0L,
  val lifetimeTotalDissonanceNonAoE: Long = 0L,
  val lifetimeTotalCriticalDiscordNonAoE: Long = 0L,
  val lifetimeTotalBattleHymn: Long = 0L,
  // Banishment / backdraft (11/28/26)
  val lifetimeTotalBanishment: Long = 0L,
  val lifetimeTotalBackdraftDamage: Long = 0L,
  val lifetimeTotalMistRetributionCasts: Long = 0L,
  val lifetimeTotalMistRetributionMs: Long = 0L,
  val lifetimeTotalEnervated: Long = 0L,
  val lifetimeTotalEnervatedGale: Long = 0L,
  val lifetimeTotalEnervatedLightning: Long = 0L,
  // Kill damage tracking (11/03/26)
  val lifetimeDamageTowardsKillsMD: Long = 0L,
  val lifetimeDamageTowardsKillsKB: Long = 0L
)

data class PlayerCacheLifetimeDebuffs(
  val lifetimeTotalDefiance: Long = 0L,
  val lifetimeTotalGardenDefiance: Long = 0L,
  val lifetimeTotalPurges: Long = 0L,
  val lifetimeTotalSacDances: Long = 0L,
  val lifetimeTotalDeepTranquility: Long = 0L,
  val lifetimeTotalDeependDebuff: Long = 0L,
  val lifetimeTotalThrowDagger: Long = 0L,
  val lifetimeTotalStuns: Long = 0L,
  val lifetimeTotalStaggers: Long = 0L,
  val lifetimeTotalPetrification: Long = 0L,
  val lifetimeTotalAbsorbLifeforce: Long = 0L,
  val lifetimeTotalCorrosiveBarrage: Long = 0L,
  val lifetimeTotalBlindedByCrows: Long = 0L,
  val lifetimeTotalMistSunder: Long = 0L,
  val lifetimeTotalRegularSunder: Long = 0L,
  val lifetimeTotalImpaleImmunity: Long = 0L,
  val lifetimeTotalProtectiveWings: Long = 0L,
  val lifetimeTotalCourageousAction: Long = 0L,
  val lifetimeTotalManaBarrier: Long = 0L,
  val lifetimeTotalRevive: Long = 0L
)

data class PlayerCacheLifetimeAvoidance(
  // avoidance + mitigation lifetime stats (10/05/26)
  val lifetimeTotalBlocks: Long = 0L,
  val lifetimeTotalParries: Long = 0L,
  val lifetimeTotalEvades: Long = 0L,
  val lifetimeTotalImmunes: Long = 0L,
  val lifetimeTotalMisses: Long = 0L,
  val lifetimeTotalAbsorbs: Long = 0L, // HP prevented (absorb shields + damage_absorbed + block/parry mitigated)
  val lifetimeTotalBlockMitigated: Long = 0L, // HP prevented specifically by blocks
  val lifetimeTotalParryMitigated: Long = 0L, // HP prevented specifically by parries
  val lifetimeTotalOdeHeals: Long = 0L // Ode to Recovery heals cast (session-only semantics, persisted for filtering)
)

data class PlayerCacheLifetimeHitQuality(
  // hit quality lifetime stats (10/11/26) — separated into damage and healing
  val lifetimeTotalCritDamageCount: Long = 0L,
  val lifetimeTotalCritHealCount: Long = 0L,
  val lifetimeTotalDamageEventCount: Long = 0L,
  val lifetimeTotalHealEventCount: Long = 0L,
  // Damage (DPS) hit quality
  val lifetimeMaxHitDamage: Int = 0,
  val lifetimeMaxHitDamageSpell: String = "",
  val lifetimeDamageHitCount: Long = 0L,
  val lifetimeDamageTotalForAvg: Long = 0L,
  // Healing hit quality (excludes self-casts)
  val lifetimeMaxHitHeal: Int = 0,
  val lifetimeMaxHitHealSpell: String = "",
  val lifetimeHealHitCount: Long = 0L,
  val lifetimeHealTotalForAvg: Long = 0L,
)

data class PlayerCacheLifetimeStillness(
  // Stillness tracking lifetime stats (11/03/26)
  val lifetimeStillnessCleanses: Long = 0L,
  val lifetimeStillnessDispels: Long = 0L,
  val lifetimeStillnessCharmsCleansed: Long = 0L,
  val lifetimeStillnessMostAffectedEnemies: Int = 0,
  val lifetimeStillnessAverageAffectedEnemies: Int = 0,
  val lifetimeStillnessLeastAffectedEnemies: Int = 0,
  val lifetimeSacDanceLivesSaved: Int = 0,
)

@Entity(tableName = "player_cache")
data class PlayerCacheEntity(
  @PrimaryKey val playerName: String,
  @Embedded val identity: PlayerCacheIdentity = PlayerCacheIdentity(),
  @Embedded val gliders: PlayerCacheGliders = PlayerCacheGliders(),
  @Embedded val utilityItems: PlayerCacheUtilityItems = PlayerCacheUtilityItems(),
  @Embedded val snakeItems: PlayerCacheSnakeItems = PlayerCacheSnakeItems(),
  @Embedded val blackDragonItems: PlayerCacheBlackDragonItems = PlayerCacheBlackDragonItems(),
  @Embedded val dungeonItems: PlayerCacheDungeonItems = PlayerCacheDungeonItems(),
  @Embedded val potions: PlayerCachePotions = PlayerCachePotions(),
  @Embedded val lifetimeCombat: PlayerCacheLifetimeCombat = PlayerCacheLifetimeCombat(),
  @Embedded val lifetimeDebuffs: PlayerCacheLifetimeDebuffs = PlayerCacheLifetimeDebuffs(),
  @Embedded val lifetimeAvoidance: PlayerCacheLifetimeAvoidance = PlayerCacheLifetimeAvoidance(),
  @Embedded val lifetimeHitQuality: PlayerCacheLifetimeHitQuality = PlayerCacheLifetimeHitQuality(),
  @Embedded val lifetimeStillness: PlayerCacheLifetimeStillness = PlayerCacheLifetimeStillness()
)

/*
 * Stores a per-player snapshot of session totals captured at the end of a recording session.
 * One row is written per (playerName, sessionStart) the moment a new session begins (and when
 * a session is stopped without a follow-up start), so the player card overlay can show historical
 * session totals ("Previous Session", "Last 2 Sessions", "All Sessions", etc.) in addition to
 * the in-memory current session. The composite primary key makes the archive step idempotent.
 */
@Entity(
  tableName = "player_session_totals",
  primaryKeys = ["playerName", "sessionStart"]
)
data class PlayerSessionTotalsEntity(
  val playerName: String,
  val sessionStart: Long, // UTC ms; from RFConfig.lastSessionStart when archive happens
  val sessionEnd: Long,   // UTC ms; System.currentTimeMillis() at archive time
  val sessionType: String = "", // e.g. "Kraken", "Halcy", "Custom", "manual_stop"
  val sessionTitle: String = "", // session file/title at the time of archive

  val totalDamage: Long = 0L,
  val totalHealing: Long = 0L,
  val totalCC: Int = 0,
  val totalBuffs: Int = 0,
  val totalDebuffs: Int = 0,
  val totalCharms: Int = 0,
  val totalSongs: Int = 0,
  val totalDistresses: Int = 0,
  val totalSilences: Int = 0,
  val totalGliderUses: Int = 0,
  val totalItemSkills: Int = 0,
  val totalPotions: Int = 0,
  val totalKills: Int = 0,
  val totalKillsKB: Int = 0,
  val totalDeaths: Int = 0,
  val totalDamageTaken: Int = 0,
  val totalHealsReceived: Int = 0,
  val totalOdeHeals: Long = 0L,
  val totalTigerStrikes: Int = 0,
  val totalFreezes: Int = 0,
  val totalTrips: Int = 0,
  val totalBubbles: Int = 0,
  val totalBracings: Int = 0,
  val totalShieldStrip: Int = 0,
  val totalWeaponDisables: Int = 0,
  val totalPotionDisables: Int = 0,
  val totalBdGlider: Int = 0,
  val totalCrystalWings: Int = 0,
  val totalGliderDisables: Int = 0,
  val totalProvoked: Int = 0,
  val totalDefiance: Int = 0,
  val totalGardenDefiance: Int = 0,
  val totalPurges: Int = 0,
  val totalSacDances: Int = 0,
  val totalDeepTranquility: Int = 0,
  val totalDeependDebuff: Int = 0,
  val totalThrowDagger: Int = 0,
  val totalStuns: Int = 0,
  val totalStaggers: Int = 0,
  val totalPetrification: Int = 0,
  val totalAbsorbLifeforce: Int = 0,
  val totalCorrosiveBarrage: Int = 0,
  val totalBlindedByCrows: Int = 0,
  val totalMistSunder: Int = 0,
  val totalRegularSunder: Int = 0,
  val totalImpaleImmunity: Int = 0,
  val totalProtectiveWings: Int = 0,
  val totalCourageousAction: Int = 0,
  val totalManaBarrier: Int = 0,
  val totalRevive: Int = 0,
  val totalDissonanceQuake: Int = 0,
  val totalCriticalDiscordAoE: Int = 0,
  val totalShackle: Int = 0,
  val totalDissonanceNonAoE: Int = 0,
  val totalCriticalDiscordNonAoE: Int = 0,
  val totalBattleHymn: Int = 0,
  // Banishment / backdraft (11/28/26)
  val totalBanishment: Int = 0,
  val totalBackdraftDamage: Long = 0L,
  val totalMistRetributionCasts: Int = 0,
  val totalMistRetributionMs: Long = 0L,
  val totalEnervated: Int = 0,
  val totalEnervatedGale: Int = 0,
  val totalEnervatedLightning: Int = 0,
  // Stillness session totals (11/03/26)
  val totalStillnessCleanses: Int = 0,
  val totalStillnessDispels: Int = 0,
  val totalStillnessCharmsCleansed: Int = 0,
  val totalStillnessMostAffectedEnemies: Int = 0,
  val totalStillnessAverageAffectedEnemies: Int = 0,
  val totalStillnessLeastAffectedEnemies: Int = 0,
  // Kill damage session totals (11/03/26)
  val totalDamageTowardsKillsMD: Long = 0L,
  val totalDamageTowardsKillsKB: Long = 0L,
  // Sacred Dance placeholder (11/03/26)
  val totalSacDanceLivesSaved: Int = 0,

  // avoidance + mitigation session totals (10/05/26)
  val totalBlocks: Int = 0,
  val totalParries: Int = 0,
  val totalEvades: Int = 0,
  val totalImmunes: Int = 0,
  val totalMisses: Int = 0,
  val totalAbsorbs: Long = 0L, // HP prevented (absorb shields + damage_absorbed + block/parry mitigated)
  val totalBlockMitigated: Long = 0L, // HP prevented specifically by blocks
  val totalParryMitigated: Long = 0L, // HP prevented specifically by parries,

  // Hit quality session totals (10/11/26) — separated into damage and healing
  val totalCritDamageCount: Int = 0,
  val totalCritHealCount: Int = 0,
  val totalDamageEventCount: Int = 0,
  val totalHealEventCount: Int = 0,
  // Damage (DPS) hit quality
  val totalMaxHitDamage: Int = 0,
  val totalMaxHitDamageSpell: String = "",
  val totalDamageHitCount: Int = 0,
  // Healing hit quality (excludes self-casts)
  val totalMaxHitHeal: Int = 0,
  val totalMaxHitHealSpell: String = "",
  val totalHealHitCount: Int = 0,
)

/** Metadata for a locally persisted Pocket journal entry. */
@Entity(
  tableName = "pocket_entries",
  indices = [
    Index(value = ["createdAt"]),
    Index(value = ["updatedAt"])
  ]
)
data class PocketEntryEntity(
  @PrimaryKey val id: String,
  val createdAt: Long,
  val updatedAt: Long,
  val title: String = "",
  val markdownPath: String,
)

/** A normalized tag associated with a Pocket entry. */
@Entity(
  tableName = "pocket_tags",
  primaryKeys = ["entryId", "normalizedTag"],
  indices = [Index(value = ["normalizedTag"])]
)
data class PocketTagEntity(
  val entryId: String,
  val tag: String,
  val normalizedTag: String,
)

/** A local image or other file copied into a Pocket entry directory. */
@Entity(
  tableName = "pocket_attachments",
  indices = [Index(value = ["entryId"])]
)
data class PocketAttachmentEntity(
  @PrimaryKey val id: String,
  val entryId: String,
  val relativePath: String,
  val mimeType: String,
  val createdAt: Long,
)

// global enums below for consolidation
enum class KillCounterMode {
  KILLING_BLOW,
  MOST_DAMAGE;

  companion object {
    fun fromString(value: String): KillCounterMode {
      return entries.find { it.name == value } ?: KILLING_BLOW
    }
  }
}

// Leadership roles enum
enum class LeadershipRole(val value: Int) {
  NONE(0),
  RAID_LEAD(1),
  GUILD_LEAD(2),
  FACTION_HERO(3),
  SHOT_CALLER(4),
  GM(5);

  val friendlyNameRes: StringResource
    get() = when (this) {
      NONE -> Res.string.leadership_none
      RAID_LEAD -> Res.string.leadership_raid_lead
      GUILD_LEAD -> Res.string.leadership_guild_lead
      FACTION_HERO -> Res.string.leadership_faction_hero
      SHOT_CALLER -> Res.string.leadership_shot_caller
      GM -> Res.string.leadership_gm
    }

  companion object {
    fun fromInt(value: Int): LeadershipRole {
      return entries.firstOrNull { it.value == value } ?: NONE
    }
  }
}
