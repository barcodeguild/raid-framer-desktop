package com.reoky.raidframer.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reoky.raidframer.core.database.PlayerCacheEntity
import com.reoky.raidframer.core.database.PlayerSessionTotalsEntity
import com.reoky.raidframer.core.helpers.RFColors
import com.reoky.raidframer.core.helpers.humanReadableAbbreviation
import com.reoky.raidframer.core.interactor.PlayerCacheInteractor
import com.reoky.raidframer.core.model.PlayerCard
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import raid_framer_desktop.composeapp.generated.resources.Res
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_buffs
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_cc
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_charms
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_damage
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_debuffs
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_distress
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_glider
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_healing
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_items
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_kills_killing_blow
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_kills_most_damage
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_potions
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_silence
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_total_damage_taken
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_total_heals_received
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
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_deep_tranquility
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_deepend_debuff
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_throw_dagger
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_stuns
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_staggers
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_petrification
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_absorb_lifeforce
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_corrosive_barrage
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_blinded_by_crows
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_dissonance_quake
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_critical_discord_aoe
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_shackle
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_dissonance_non_aoe
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_critical_discord_non_aoe
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_battle_hymn
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_banishment
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_backdraft
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_mist_retribution_casts
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_mist_retribution_seconds
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_enervated
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_enervated_gale
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_enervated_lightning
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_mist_sunder
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_regular_sunder
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_impales
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_protective_wings
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_courageous_action
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_mana_barrier
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_revive
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_blocks
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_damage_blocked
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_damage_parried
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_parries
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_evades
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_immunes
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_misses
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_absorbs
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_glider_disables
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_provoked
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_defiance
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_garden_defiance
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_purges
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_sac_dances
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_crits
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_max_hit
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_average_hit
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_crit_heals
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_max_heal
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_average_heal
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_stillness_cleanses
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_stillness_dispels
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_stillness_charms_cleansed
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_stillness_most_affected
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_stillness_avg_affected
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_stillness_least_affected
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_damage_towards_kills_md
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_damage_towards_kills_kb
import raid_framer_desktop.composeapp.generated.resources.player_card_stat_sacrifice_dance_saves

// View-model-agnostic shape so the totals card can render either the in-memory
// session or an aggregated historical one without branching on the source.
data class SessionTotals(
  val damage: Long,
  val healing: Long,
  val cc: Int,
  val buffs: Int,
  val debuffs: Int,
  val charms: Int,
  val distress: Int,
  val silence: Int,
  val glider: Int,
  val items: Int,
  val potions: Int,
  val kills: Int,
  val killsKB: Int,
  val damageTaken: Int,
  val healsReceived: Int,
  val tigerStrikes: Int,
  val freezes: Int,
  val trips: Int,
  val bubbles: Int,
  val bracings: Int,
  val shieldStrip: Int,
  val weaponDisables: Int,
  val potionDisables: Int,
  val bdGlider: Int,
  val crystalWings: Int,
  val gliderDisables: Int,
  val provoked: Int,
  val defiance: Int,
  val gardenDefiance: Int,
  val purges: Int,
  val sacDances: Int,
  val deepTranquility: Int,
  val deedendDebuff: Int,
  val throwDagger: Int,
  val stuns: Int,
  val staggers: Int,
  val petrification: Int,
  val absorbLifeforce: Int,
  val corrosiveBarrage: Int,
  val blindedByCrows: Int,
  // Songcraft triplet tracking (10/18/26)
  val dissonanceQuake: Int = 0,
  val criticalDiscordAoE: Int = 0,
  val shackle: Int = 0,
  val dissonanceNonAoE: Int = 0,
  val criticalDiscordNonAoE: Int = 0,
  val battleHymn: Int = 0,
  val mistSunder: Int,
  val regularSunder: Int,
  val impaleImmunity: Int,
  val protectiveWings: Int,
  val courageousAction: Int,
  val manaBarrier: Int,
  val revive: Int,
  // avoidance + mitigation counters (persisted since v49)
  val blocks: Int = 0,
  val parries: Int = 0,
  val evades: Int = 0,
  val immunes: Int = 0,
  val misses: Int = 0,
  val absorbs: Long = 0L,
  val blockMitigated: Long = 0L,
  val parryMitigated: Long = 0L,
  // Hit quality stats (10/11/26) — separated into damage and healing
  val crits: Int = 0,
  val maxHit: Int = 0,
  val averageHit: Long = 0,
  val critHeals: Int = 0,
  val maxHeal: Int = 0,
  val averageHeal: Long = 0,
  // Stillness tracking (11/03/26)
  val stillnessCleanses: Int = 0,
  val stillnessDispels: Int = 0,
  val stillnessCharmsCleansed: Int = 0,
  val stillnessMostAffected: Int = 0,
  val stillnessAverageAffected: Int = 0,
  val stillnessLeastAffected: Int = 0,
  // Kill damage tracking (11/03/26)
  val damageTowardsKillsMD: Long = 0L,
  val damageTowardsKillsKB: Long = 0L,
  // Sacred Dance placeholder (11/03/26)
  val sacDanceLivesSaved: Int = 0,
  // Banishment / backdraft (11/28/26)
  val banishment: Int = 0,
  val backdraftDamage: Long = 0L,
  val mistRetributionCasts: Int = 0,
  val mistRetributionSeconds: Long = 0L,
  val enervated: Int = 0,
  val enervatedGale: Int = 0,
  val enervatedLightning: Int = 0
) {
  companion object {
    fun fromPlayerCard(card: PlayerCard) = SessionTotals(
      damage = card.sessionDamageTotal,
      healing = card.sessionHealTotal,
      cc = card.sessionCCTotal,
      buffs = card.sessionBuffTotal,
      debuffs = card.sessionDebuffTotal,
      charms = card.sessionCharmTotal,
      distress = card.sessionDistressTotal,
      silence = card.sessionSilenceTotal,
      glider = card.sessionGliderTotal,
      items = card.sessionItemSkillTotal,
      potions = card.sessionPotionTotal,
      kills = card.sessionKillTotal,
      killsKB = card.sessionKillTotalKB,
      damageTaken = card.sessionDamageTakenTotal,
      healsReceived = card.sessionHealsReceivedTotal,
      tigerStrikes = card.sessionTigerStrikeTotal,
      freezes = card.sessionFreezeTotal,
      trips = card.sessionTripsTotal,
      bubbles = card.sessionBubblesTotal,
      bracings = card.sessionBracingsTotal,
      shieldStrip = card.sessionShieldStripTotal,
      weaponDisables = card.sessionWeaponDisablesTotal,
      potionDisables = card.sessionPotionDisablesTotal,
      bdGlider = card.sessionBdGliderTotal,
      crystalWings = card.sessionCrystalWingsTotal,
      gliderDisables = card.sessionGliderDisablesTotal,
       provoked = card.sessionProvokedTotal,
       defiance = card.sessionDefianceTotal,
       gardenDefiance = card.sessionGardenDefianceTotal,
       purges = card.sessionPurgeTotal,
       sacDances = card.sessionSacDanceTotal,
       deepTranquility = card.sessionDeepTranquilityTotal,
       deedendDebuff = card.sessionDeependDebuffTotal,
       throwDagger = card.sessionThrowDaggerTotal,
       stuns = card.sessionStunsTotal,
       staggers = card.sessionStaggersTotal,
       petrification = card.sessionPetrificationTotal,
       absorbLifeforce = card.sessionAbsorbLifeforceTotal,
       corrosiveBarrage = card.sessionCorrosiveBarrageTotal,
       blindedByCrows = card.sessionBlindedByCrowsTotal,
       dissonanceQuake = card.sessionDissonanceQuakeTotal,
       criticalDiscordAoE = card.sessionCriticalDiscordAoETotal,
       shackle = card.sessionShackleTotal,
       dissonanceNonAoE = card.sessionDissonanceNonAoETotal,
       criticalDiscordNonAoE = card.sessionCriticalDiscordNonAoETotal,
       battleHymn = card.sessionBattleHymnTotal,
       mistSunder = card.sessionMistSunderTotal,
       regularSunder = card.sessionRegularSunderTotal,
       impaleImmunity = card.sessionImpaleImmunityTotal,
       protectiveWings = card.sessionProtectiveWingsTotal,
       courageousAction = card.sessionCourageousActionTotal,
        manaBarrier = card.sessionManaBarrierTotal,
        revive = card.sessionReviveTotal,
        blocks = card.sessionBlockTotal,
        parries = card.sessionParryTotal,
        evades = card.sessionEvadeTotal,
        immunes = card.sessionImmuneTotal,
        misses = card.sessionMissTotal,
        absorbs = card.sessionAbsorbTotal,
        blockMitigated = card.sessionBlockMitigated,
        parryMitigated = card.sessionParryMitigated,
        crits = card.sessionCritDamageCount,
        maxHit = card.sessionMaxHitDamage,
        averageHit = if (card.sessionDamageHitCount > 0) {
          card.sessionDamageTotal / card.sessionDamageHitCount
        } else 0L,
        critHeals = card.sessionCritHealCount,
        maxHeal = card.sessionMaxHitHeal,
        averageHeal = if (card.sessionHealHitCount > 0) {
          card.sessionHealTotal / card.sessionHealHitCount
        } else 0L,
        stillnessCleanses = card.sessionStillnessCleanses,
        stillnessDispels = card.sessionStillnessDispels,
        stillnessCharmsCleansed = card.sessionStillnessCharmsCleansed,
        stillnessMostAffected = card.sessionStillnessMostAffectedEnemies,
        stillnessAverageAffected = card.sessionStillnessAverageAffectedEnemies,
        stillnessLeastAffected = card.sessionStillnessLeastAffectedEnemies,
        damageTowardsKillsMD = card.sessionDamageTowardsKillsMD,
        damageTowardsKillsKB = card.sessionDamageTowardsKillsKB,
        sacDanceLivesSaved = card.sessionSacDanceLivesSaved,
        banishment = card.sessionBanishmentTotal,
        backdraftDamage = card.sessionBackdraftDamage,
        mistRetributionCasts = card.sessionMistRetributionCasts,
        mistRetributionSeconds = card.sessionMistRetributionMs / 1000L,
        enervated = card.sessionEnervatedTotal,
        enervatedGale = card.sessionEnervatedGaleTotal,
        enervatedLightning = card.sessionEnervatedLightningTotal
       )

    fun fromEntity(entity: PlayerSessionTotalsEntity) = SessionTotals(
      damage = entity.totalDamage,
      healing = entity.totalHealing,
      cc = entity.totalCC,
      buffs = entity.totalBuffs,
      debuffs = entity.totalDebuffs,
      charms = entity.totalCharms,
      distress = entity.totalDistresses,
      silence = entity.totalSilences,
      glider = entity.totalGliderUses,
      items = entity.totalItemSkills,
      potions = entity.totalPotions,
      kills = entity.totalKills,
      killsKB = entity.totalKillsKB,
      damageTaken = entity.totalDamageTaken,
      healsReceived = entity.totalHealsReceived,
      tigerStrikes = entity.totalTigerStrikes,
      freezes = entity.totalFreezes,
      trips = entity.totalTrips,
      bubbles = entity.totalBubbles,
      bracings = entity.totalBracings,
      shieldStrip = entity.totalShieldStrip,
      weaponDisables = entity.totalWeaponDisables,
      potionDisables = entity.totalPotionDisables,
      bdGlider = entity.totalBdGlider,
      crystalWings = entity.totalCrystalWings,
      gliderDisables = entity.totalGliderDisables,
       provoked = entity.totalProvoked,
       defiance = entity.totalDefiance,
       gardenDefiance = entity.totalGardenDefiance,
       purges = entity.totalPurges,
       sacDances = entity.totalSacDances,
       deepTranquility = entity.totalDeepTranquility,
       deedendDebuff = entity.totalDeependDebuff,
       throwDagger = entity.totalThrowDagger,
       stuns = entity.totalStuns,
       staggers = entity.totalStaggers,
       petrification = entity.totalPetrification,
       absorbLifeforce = entity.totalAbsorbLifeforce,
       corrosiveBarrage = entity.totalCorrosiveBarrage,
       blindedByCrows = entity.totalBlindedByCrows,
       dissonanceQuake = entity.totalDissonanceQuake,
       criticalDiscordAoE = entity.totalCriticalDiscordAoE,
       shackle = entity.totalShackle,
       dissonanceNonAoE = entity.totalDissonanceNonAoE,
       criticalDiscordNonAoE = entity.totalCriticalDiscordNonAoE,
       battleHymn = entity.totalBattleHymn,
       mistSunder = entity.totalMistSunder,
       regularSunder = entity.totalRegularSunder,
       impaleImmunity = entity.totalImpaleImmunity,
       protectiveWings = entity.totalProtectiveWings,
        courageousAction = entity.totalCourageousAction,
        manaBarrier = entity.totalManaBarrier,
        revive = entity.totalRevive,
        blocks = entity.totalBlocks,
        parries = entity.totalParries,
        evades = entity.totalEvades,
        immunes = entity.totalImmunes,
        misses = entity.totalMisses,
        absorbs = entity.totalAbsorbs,
        blockMitigated = entity.totalBlockMitigated,
        parryMitigated = entity.totalParryMitigated,
        crits = entity.totalCritDamageCount,
        maxHit = entity.totalMaxHitDamage,
        averageHit = if (entity.totalDamageHitCount > 0) {
          entity.totalDamage / entity.totalDamageHitCount
        } else 0L,
        critHeals = entity.totalCritHealCount,
        maxHeal = entity.totalMaxHitHeal,
        averageHeal = if (entity.totalHealHitCount > 0) {
          entity.totalHealing / entity.totalHealHitCount
        } else 0L,
        stillnessCleanses = entity.totalStillnessCleanses,
        stillnessDispels = entity.totalStillnessDispels,
        stillnessCharmsCleansed = entity.totalStillnessCharmsCleansed,
        stillnessMostAffected = entity.totalStillnessMostAffectedEnemies,
        stillnessAverageAffected = entity.totalStillnessAverageAffectedEnemies,
        stillnessLeastAffected = entity.totalStillnessLeastAffectedEnemies,
        damageTowardsKillsMD = entity.totalDamageTowardsKillsMD,
        damageTowardsKillsKB = entity.totalDamageTowardsKillsKB,
        sacDanceLivesSaved = entity.totalSacDanceLivesSaved,
        banishment = entity.totalBanishment,
        backdraftDamage = entity.totalBackdraftDamage,
        mistRetributionCasts = entity.totalMistRetributionCasts,
        mistRetributionSeconds = entity.totalMistRetributionMs / 1000L,
        enervated = entity.totalEnervated,
        enervatedGale = entity.totalEnervatedGale,
        enervatedLightning = entity.totalEnervatedLightning
    )

    fun fromCache(cache: PlayerCacheEntity) = SessionTotals(
      damage = cache.lifetimeCombat.lifetimeTotalDamage,
      healing = cache.lifetimeCombat.lifetimeTotalHealing,
      cc = cache.lifetimeCombat.lifetimeTotalCCDelivered.toInt(),
      buffs = cache.lifetimeCombat.lifetimeTotalBuffsApplied.toInt(),
      debuffs = cache.lifetimeCombat.lifetimeTotalDebuffsApplied.toInt(),
      charms = cache.lifetimeCombat.lifetimeTotalCharms.toInt(),
      distress = cache.lifetimeCombat.lifetimeTotalDistresses.toInt(),
      silence = cache.lifetimeCombat.lifetimeTotalSilences.toInt(),
      glider = cache.lifetimeCombat.lifetimeTotalGliderUses.toInt(),
      items = cache.lifetimeCombat.lifetimeTotalItemSkillsUsed.toInt(),
      potions = cache.lifetimeCombat.lifetimeTotalPotionUsages.toInt(),
      kills = cache.lifetimeCombat.lifetimeTotalKills.toInt(),
      killsKB = cache.lifetimeCombat.lifetimeTotalKillsKB.toInt(),
      damageTaken = cache.lifetimeCombat.lifetimeTotalDamageTaken.toInt(),
      healsReceived = cache.lifetimeCombat.lifetimeTotalHealsReceived.toInt(),
      tigerStrikes = cache.lifetimeCombat.lifetimeTotalTigerStrikes.toInt(),
      freezes = cache.lifetimeCombat.lifetimeTotalFreezes.toInt(),
      trips = cache.lifetimeCombat.lifetimeTotalTrips.toInt(),
      bubbles = cache.lifetimeCombat.lifetimeTotalBubbles.toInt(),
      bracings = cache.lifetimeCombat.lifetimeTotalBracings.toInt(),
      shieldStrip = cache.lifetimeCombat.lifetimeTotalShieldStrip.toInt(),
      weaponDisables = cache.lifetimeCombat.lifetimeTotalWeaponDisables.toInt(),
      potionDisables = cache.lifetimeCombat.lifetimeTotalPotionDisables.toInt(),
      bdGlider = cache.lifetimeCombat.lifetimeTotalBdGlider.toInt(),
      crystalWings = cache.lifetimeCombat.lifetimeTotalCrystalWings.toInt(),
      gliderDisables = cache.lifetimeCombat.lifetimeTotalGliderDisables.toInt(),
      provoked = cache.lifetimeCombat.lifetimeTotalProvoked.toInt(),
      defiance = cache.lifetimeDebuffs.lifetimeTotalDefiance.toInt(),
      gardenDefiance = cache.lifetimeDebuffs.lifetimeTotalGardenDefiance.toInt(),
      purges = cache.lifetimeDebuffs.lifetimeTotalPurges.toInt(),
      sacDances = cache.lifetimeDebuffs.lifetimeTotalSacDances.toInt(),
      deepTranquility = cache.lifetimeDebuffs.lifetimeTotalDeepTranquility.toInt(),
      deedendDebuff = cache.lifetimeDebuffs.lifetimeTotalDeependDebuff.toInt(),
      throwDagger = cache.lifetimeDebuffs.lifetimeTotalThrowDagger.toInt(),
      stuns = cache.lifetimeDebuffs.lifetimeTotalStuns.toInt(),
      staggers = cache.lifetimeDebuffs.lifetimeTotalStaggers.toInt(),
      petrification = cache.lifetimeDebuffs.lifetimeTotalPetrification.toInt(),
      absorbLifeforce = cache.lifetimeDebuffs.lifetimeTotalAbsorbLifeforce.toInt(),
      corrosiveBarrage = cache.lifetimeDebuffs.lifetimeTotalCorrosiveBarrage.toInt(),
      blindedByCrows = cache.lifetimeDebuffs.lifetimeTotalBlindedByCrows.toInt(),
      dissonanceQuake = cache.lifetimeCombat.lifetimeTotalDissonanceQuake.toInt(),
      criticalDiscordAoE = cache.lifetimeCombat.lifetimeTotalCriticalDiscordAoE.toInt(),
      shackle = cache.lifetimeCombat.lifetimeTotalShackle.toInt(),
      dissonanceNonAoE = cache.lifetimeCombat.lifetimeTotalDissonanceNonAoE.toInt(),
      criticalDiscordNonAoE = cache.lifetimeCombat.lifetimeTotalCriticalDiscordNonAoE.toInt(),
      battleHymn = cache.lifetimeCombat.lifetimeTotalBattleHymn.toInt(),
      mistSunder = cache.lifetimeDebuffs.lifetimeTotalMistSunder.toInt(),
      regularSunder = cache.lifetimeDebuffs.lifetimeTotalRegularSunder.toInt(),
      impaleImmunity = cache.lifetimeDebuffs.lifetimeTotalImpaleImmunity.toInt(),
      protectiveWings = cache.lifetimeDebuffs.lifetimeTotalProtectiveWings.toInt(),
      courageousAction = cache.lifetimeDebuffs.lifetimeTotalCourageousAction.toInt(),
      manaBarrier = cache.lifetimeDebuffs.lifetimeTotalManaBarrier.toInt(),
      revive = cache.lifetimeDebuffs.lifetimeTotalRevive.toInt(),
      blocks = cache.lifetimeAvoidance.lifetimeTotalBlocks.toInt(),
      parries = cache.lifetimeAvoidance.lifetimeTotalParries.toInt(),
      evades = cache.lifetimeAvoidance.lifetimeTotalEvades.toInt(),
      immunes = cache.lifetimeAvoidance.lifetimeTotalImmunes.toInt(),
      misses = cache.lifetimeAvoidance.lifetimeTotalMisses.toInt(),
      absorbs = cache.lifetimeAvoidance.lifetimeTotalAbsorbs,
      blockMitigated = cache.lifetimeAvoidance.lifetimeTotalBlockMitigated,
      parryMitigated = cache.lifetimeAvoidance.lifetimeTotalParryMitigated,
      crits = cache.lifetimeHitQuality.lifetimeTotalCritDamageCount.toInt(),
      maxHit = cache.lifetimeHitQuality.lifetimeMaxHitDamage,
      averageHit = if (cache.lifetimeHitQuality.lifetimeDamageHitCount > 0) {
        cache.lifetimeHitQuality.lifetimeDamageTotalForAvg / cache.lifetimeHitQuality.lifetimeDamageHitCount
      } else 0L,
      critHeals = cache.lifetimeHitQuality.lifetimeTotalCritHealCount.toInt(),
      maxHeal = cache.lifetimeHitQuality.lifetimeMaxHitHeal,
      averageHeal = if (cache.lifetimeHitQuality.lifetimeHealHitCount > 0) {
        cache.lifetimeHitQuality.lifetimeHealTotalForAvg / cache.lifetimeHitQuality.lifetimeHealHitCount
      } else 0L,
      stillnessCleanses = cache.lifetimeStillness.lifetimeStillnessCleanses.toInt(),
      stillnessDispels = cache.lifetimeStillness.lifetimeStillnessDispels.toInt(),
      stillnessCharmsCleansed = cache.lifetimeStillness.lifetimeStillnessCharmsCleansed.toInt(),
      stillnessMostAffected = cache.lifetimeStillness.lifetimeStillnessMostAffectedEnemies,
      stillnessAverageAffected = cache.lifetimeStillness.lifetimeStillnessAverageAffectedEnemies,
      stillnessLeastAffected = cache.lifetimeStillness.lifetimeStillnessLeastAffectedEnemies,
      damageTowardsKillsMD = cache.lifetimeCombat.lifetimeDamageTowardsKillsMD,
      damageTowardsKillsKB = cache.lifetimeCombat.lifetimeDamageTowardsKillsKB,
      sacDanceLivesSaved = cache.lifetimeStillness.lifetimeSacDanceLivesSaved,
      banishment = cache.lifetimeCombat.lifetimeTotalBanishment.toInt(),
      backdraftDamage = cache.lifetimeCombat.lifetimeTotalBackdraftDamage,
      mistRetributionCasts = cache.lifetimeCombat.lifetimeTotalMistRetributionCasts.toInt(),
      mistRetributionSeconds = cache.lifetimeCombat.lifetimeTotalMistRetributionMs / 1000L,
      enervated = cache.lifetimeCombat.lifetimeTotalEnervated.toInt(),
      enervatedGale = cache.lifetimeCombat.lifetimeTotalEnervatedGale.toInt(),
      enervatedLightning = cache.lifetimeCombat.lifetimeTotalEnervatedLightning.toInt()
    )
  }
}

@Composable
fun SessionStatRows(totals: SessionTotals) {
  sessionStatEntries(totals).forEach { (labelRes, value, color) ->
    StatRow(stringResource(labelRes), value, color)
  }
}

/**
 * Renders stats grouped into logical sections, each with a header and a 3-column grid.
 * This replaces the single-column [SessionStatRows] with a more compact layout.
 */
@Composable
fun SessionStatSectionedGrid(totals: SessionTotals, columns: Int = 3) {
  val sections = getStatSections(totals)
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    sections.forEach { (title, entries) ->
      Text(
        text = title,
        color = RFColors.TextPrimary,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold
      )
      val perCol = (entries.size + columns - 1) / columns
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        for (c in 0 until columns) {
          Column(modifier = Modifier.weight(1f)) {
            entries.drop(c * perCol).take(perCol).forEach { (labelRes, value, color) ->
              StatRow(stringResource(labelRes), value, color)
            }
          }
        }
      }
    }
  }
}

/** Group stat entries into logical sections with headers. */
private fun getStatSections(totals: SessionTotals): List<Pair<String, List<Triple<StringResource, Long, Color>>>> {
  return listOf(
    "Combat" to listOf(
      Triple(Res.string.player_card_stat_damage, totals.damage, RFColors.dpsOrange),
      Triple(Res.string.player_card_stat_healing, totals.healing, RFColors.healsGreen),
      Triple(Res.string.player_card_stat_cc, totals.cc.toLong(), RFColors.ccCyan),
      Triple(Res.string.player_card_stat_kills_most_damage, totals.kills.toLong(), RFColors.killsRed),
      Triple(Res.string.player_card_stat_kills_killing_blow, totals.killsKB.toLong(), RFColors.killsHaranyaGreen),
      Triple(Res.string.player_card_stat_total_damage_taken, totals.damageTaken.toLong(), RFColors.killsRed),
      Triple(Res.string.player_card_stat_total_heals_received, totals.healsReceived.toLong(), RFColors.healsGreen),
      Triple(Res.string.player_card_stat_backdraft, totals.backdraftDamage, RFColors.backdraftOrange),
      Triple(Res.string.player_card_stat_glider, totals.glider.toLong(), RFColors.gliderBlue),
      Triple(Res.string.player_card_stat_items, totals.items.toLong(), RFColors.itemSkillYellow),
      Triple(Res.string.player_card_stat_potions, totals.potions.toLong(), RFColors.potionTeal)
    ),
    "Buffs & Debuffs" to listOf(
      Triple(Res.string.player_card_stat_buffs, totals.buffs.toLong(), RFColors.buffsBlue),
      Triple(Res.string.player_card_stat_debuffs, totals.debuffs.toLong(), RFColors.debuffsPurple),
      Triple(Res.string.player_card_stat_charms, totals.charms.toLong(), RFColors.charmPink),
      Triple(Res.string.player_card_stat_distress, totals.distress.toLong(), RFColors.distressPurple),
      Triple(Res.string.player_card_stat_silence, totals.silence.toLong(), RFColors.silencePurple),
      Triple(Res.string.player_card_stat_tiger_strikes, totals.tigerStrikes.toLong(), RFColors.techNoTigerStrikes),
      Triple(Res.string.player_card_stat_freezes, totals.freezes.toLong(), RFColors.freezeIceBlue),
      Triple(Res.string.player_card_stat_trips, totals.trips.toLong(), RFColors.tripsAmber),
      Triple(Res.string.player_card_stat_bubbles, totals.bubbles.toLong(), RFColors.bubblesCyan),
      Triple(Res.string.player_card_stat_bracings, totals.bracings.toLong(), RFColors.bracingsGreen),
      Triple(Res.string.player_card_stat_shield_strip, totals.shieldStrip.toLong(), RFColors.shieldStripOrange),
      Triple(Res.string.player_card_stat_weapon_disables, totals.weaponDisables.toLong(), RFColors.weaponDisablesRed),
      Triple(Res.string.player_card_stat_potion_disables, totals.potionDisables.toLong(), RFColors.potionDisablesPurple),
      Triple(Res.string.player_card_stat_bd_glider, totals.bdGlider.toLong(), RFColors.bdGliderTeal),
      Triple(Res.string.player_card_stat_crystal_wings, totals.crystalWings.toLong(), RFColors.crystalWingsBlue),
      Triple(Res.string.player_card_stat_glider_disables, totals.gliderDisables.toLong(), RFColors.gliderDisablesPink),
      Triple(Res.string.player_card_stat_provoked, totals.provoked.toLong(), RFColors.provokesDeepPurple)
    ),
    "Special Debuffs" to listOf(
      Triple(Res.string.player_card_stat_defiance, totals.defiance.toLong(), RFColors.defianceGold),
      Triple(Res.string.player_card_stat_garden_defiance, totals.gardenDefiance.toLong(), RFColors.gardenDefianceBlue),
      Triple(Res.string.player_card_stat_purges, totals.purges.toLong(), RFColors.purgeGreen),
      Triple(Res.string.player_card_stat_sac_dances, totals.sacDances.toLong(), RFColors.sacDancePurple),
      Triple(Res.string.player_card_stat_deep_tranquility, totals.deepTranquility.toLong(), RFColors.deepTranquilityTeal),
      Triple(Res.string.player_card_stat_deepend_debuff, totals.deedendDebuff.toLong(), RFColors.deedendDebuffRed),
      Triple(Res.string.player_card_stat_throw_dagger, totals.throwDagger.toLong(), RFColors.throwDaggerAmber),
      Triple(Res.string.player_card_stat_stuns, totals.stuns.toLong(), RFColors.stunDeepRed),
      Triple(Res.string.player_card_stat_staggers, totals.staggers.toLong(), RFColors.staggerBrown),
      Triple(Res.string.player_card_stat_petrification, totals.petrification.toLong(), RFColors.petrificationGray),
      Triple(Res.string.player_card_stat_absorb_lifeforce, totals.absorbLifeforce.toLong(), RFColors.absorbLifeforceMagenta),
      Triple(Res.string.player_card_stat_corrosive_barrage, totals.corrosiveBarrage.toLong(), RFColors.corrosiveBarrageLime),
      Triple(Res.string.player_card_stat_blinded_by_crows, totals.blindedByCrows.toLong(), RFColors.blindedByCrowsDark),
      Triple(Res.string.player_card_stat_banishment, totals.banishment.toLong(), RFColors.banishmentPurple)
    ),
    "Songcraft" to listOf(
      Triple(Res.string.player_card_stat_dissonance_quake, totals.dissonanceQuake.toLong(), RFColors.dissonanceQuakeRed),
      Triple(Res.string.player_card_stat_critical_discord_aoe, totals.criticalDiscordAoE.toLong(), RFColors.criticalDiscordAoEPurple),
      Triple(Res.string.player_card_stat_shackle, totals.shackle.toLong(), RFColors.shackleOrange),
      Triple(Res.string.player_card_stat_dissonance_non_aoe, totals.dissonanceNonAoE.toLong(), RFColors.dissonanceNonAoEYellow),
      Triple(Res.string.player_card_stat_critical_discord_non_aoe, totals.criticalDiscordNonAoE.toLong(), RFColors.criticalDiscordNonAoEPink),
      Triple(Res.string.player_card_stat_battle_hymn, totals.battleHymn.toLong(), RFColors.battleHymnGold),
      Triple(Res.string.player_card_stat_mist_sunder, totals.mistSunder.toLong(), RFColors.mistSunderCyan),
      Triple(Res.string.player_card_stat_regular_sunder, totals.regularSunder.toLong(), RFColors.regularSunderOrange),
      Triple(Res.string.player_card_stat_impales, totals.impaleImmunity.toLong(), RFColors.impaleImmunitySteel)
    ),
    "Special Buffs" to listOf(
      Triple(Res.string.player_card_stat_protective_wings, totals.protectiveWings.toLong(), RFColors.protectiveWingsGold),
      Triple(Res.string.player_card_stat_courageous_action, totals.courageousAction.toLong(), RFColors.courageousActionBright),
      Triple(Res.string.player_card_stat_mana_barrier, totals.manaBarrier.toLong(), RFColors.manaBarrierBlue),
      Triple(Res.string.player_card_stat_revive, totals.revive.toLong(), RFColors.reviveGhostWhite),
      Triple(Res.string.player_card_stat_mist_retribution_casts, totals.mistRetributionCasts.toLong(), RFColors.mistRetributionTeal),
      Triple(Res.string.player_card_stat_mist_retribution_seconds, totals.mistRetributionSeconds, RFColors.mistRetributionTeal)
    ),
    "Enervated" to listOf(
      Triple(Res.string.player_card_stat_enervated, totals.enervated.toLong(), RFColors.enervatedPurple),
      Triple(Res.string.player_card_stat_enervated_gale, totals.enervatedGale.toLong(), RFColors.enervatedGaleBlue),
      Triple(Res.string.player_card_stat_enervated_lightning, totals.enervatedLightning.toLong(), RFColors.enervatedLightningYellow)
    ),
    "Avoidance" to listOf(
      Triple(Res.string.player_card_stat_blocks, totals.blocks.toLong(), RFColors.avoidanceBlockBlue),
      Triple(Res.string.player_card_stat_damage_blocked, totals.blockMitigated, RFColors.avoidanceBlockBlue),
      Triple(Res.string.player_card_stat_parries, totals.parries.toLong(), RFColors.avoidanceParryAmber),
      Triple(Res.string.player_card_stat_damage_parried, totals.parryMitigated, RFColors.avoidanceParryAmber),
      Triple(Res.string.player_card_stat_evades, totals.evades.toLong(), RFColors.avoidanceEvadeGreen),
      Triple(Res.string.player_card_stat_immunes, totals.immunes.toLong(), RFColors.avoidanceImmunePurple),
      Triple(Res.string.player_card_stat_misses, totals.misses.toLong(), RFColors.avoidanceMissGray),
      Triple(Res.string.player_card_stat_absorbs, totals.absorbs, RFColors.avoidanceAbsorbCyan)
    ),
    "Hit Quality (DPS)" to listOf(
      Triple(Res.string.player_card_stat_crits, totals.crits.toLong(), RFColors.critGold),
      Triple(Res.string.player_card_stat_max_hit, totals.maxHit.toLong(), RFColors.maxHitRed),
      Triple(Res.string.player_card_stat_average_hit, totals.averageHit, RFColors.averageHitTeal)
    ),
    "Hit Quality (Healing)" to listOf(
      Triple(Res.string.player_card_stat_crit_heals, totals.critHeals.toLong(), RFColors.critGold),
      Triple(Res.string.player_card_stat_max_heal, totals.maxHeal.toLong(), RFColors.maxHitRed),
      Triple(Res.string.player_card_stat_average_heal, totals.averageHeal, RFColors.averageHitTeal)
    ),
    "Stillness" to listOf(
      Triple(Res.string.player_card_stat_stillness_cleanses, totals.stillnessCleanses.toLong(), RFColors.stillnessCleanses),
      Triple(Res.string.player_card_stat_stillness_dispels, totals.stillnessDispels.toLong(), RFColors.stillnessDispels),
      Triple(Res.string.player_card_stat_stillness_charms_cleansed, totals.stillnessCharmsCleansed.toLong(), RFColors.stillnessCharmsCleansed),
      Triple(Res.string.player_card_stat_stillness_most_affected, totals.stillnessMostAffected.toLong(), RFColors.stillnessMostAffected),
      Triple(Res.string.player_card_stat_stillness_avg_affected, totals.stillnessAverageAffected.toLong(), RFColors.stillnessAvgAffected),
      Triple(Res.string.player_card_stat_stillness_least_affected, totals.stillnessLeastAffected.toLong(), RFColors.stillnessLeastAffected)
    ),
    "Kill Damage" to listOf(
      Triple(Res.string.player_card_stat_damage_towards_kills_md, totals.damageTowardsKillsMD, RFColors.damageTowardsKillsMD),
      Triple(Res.string.player_card_stat_damage_towards_kills_kb, totals.damageTowardsKillsKB, RFColors.damageTowardsKillsKB),
      Triple(Res.string.player_card_stat_sacrifice_dance_saves, totals.sacDanceLivesSaved.toLong(), RFColors.sacDanceLivesSaved)
    )
  )
}

/** Three-column layout of the same stats to reclaim vertical space. */
@Composable
fun SessionStatGrid(totals: SessionTotals, columns: Int = 3) {
  val entries = sessionStatEntries(totals)
  val perCol = (entries.size + columns - 1) / columns
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    for (c in 0 until columns) {
      Column(modifier = Modifier.weight(1f)) {
        entries.drop(c * perCol).take(perCol).forEach { (labelRes, value, color) ->
          StatRow(stringResource(labelRes), value, color)
        }
      }
    }
  }
}

@Composable
private fun sessionStatEntries(totals: SessionTotals): List<Triple<org.jetbrains.compose.resources.StringResource, Long, Color>> = listOf(
  Triple(Res.string.player_card_stat_damage, totals.damage, RFColors.dpsOrange),
  Triple(Res.string.player_card_stat_healing, totals.healing, RFColors.healsGreen),
  Triple(Res.string.player_card_stat_cc, totals.cc.toLong(), RFColors.ccCyan),
  Triple(Res.string.player_card_stat_buffs, totals.buffs.toLong(), RFColors.buffsBlue),
  Triple(Res.string.player_card_stat_debuffs, totals.debuffs.toLong(), RFColors.debuffsPurple),
  Triple(Res.string.player_card_stat_charms, totals.charms.toLong(), RFColors.charmPink),
  Triple(Res.string.player_card_stat_distress, totals.distress.toLong(), RFColors.distressPurple),
  Triple(Res.string.player_card_stat_silence, totals.silence.toLong(), RFColors.silencePurple),
  Triple(Res.string.player_card_stat_tiger_strikes, totals.tigerStrikes.toLong(), RFColors.techNoTigerStrikes),
  Triple(Res.string.player_card_stat_freezes, totals.freezes.toLong(), RFColors.freezeIceBlue),
  Triple(Res.string.player_card_stat_trips, totals.trips.toLong(), RFColors.tripsAmber),
  Triple(Res.string.player_card_stat_bubbles, totals.bubbles.toLong(), RFColors.bubblesCyan),
  Triple(Res.string.player_card_stat_bracings, totals.bracings.toLong(), RFColors.bracingsGreen),
  Triple(Res.string.player_card_stat_shield_strip, totals.shieldStrip.toLong(), RFColors.shieldStripOrange),
  Triple(Res.string.player_card_stat_weapon_disables, totals.weaponDisables.toLong(), RFColors.weaponDisablesRed),
  Triple(Res.string.player_card_stat_potion_disables, totals.potionDisables.toLong(), RFColors.potionDisablesPurple),
  Triple(Res.string.player_card_stat_bd_glider, totals.bdGlider.toLong(), RFColors.bdGliderTeal),
  Triple(Res.string.player_card_stat_crystal_wings, totals.crystalWings.toLong(), RFColors.crystalWingsBlue),
  Triple(Res.string.player_card_stat_glider_disables, totals.gliderDisables.toLong(), RFColors.gliderDisablesPink),
  Triple(Res.string.player_card_stat_provoked, totals.provoked.toLong(), RFColors.provokesDeepPurple),
  Triple(Res.string.player_card_stat_defiance, totals.defiance.toLong(), RFColors.defianceGold),
  Triple(Res.string.player_card_stat_garden_defiance, totals.gardenDefiance.toLong(), RFColors.gardenDefianceBlue),
  Triple(Res.string.player_card_stat_purges, totals.purges.toLong(), RFColors.purgeGreen),
  Triple(Res.string.player_card_stat_sac_dances, totals.sacDances.toLong(), RFColors.sacDancePurple),
  Triple(Res.string.player_card_stat_deep_tranquility, totals.deepTranquility.toLong(), RFColors.deepTranquilityTeal),
  Triple(Res.string.player_card_stat_deepend_debuff, totals.deedendDebuff.toLong(), RFColors.deedendDebuffRed),
  Triple(Res.string.player_card_stat_throw_dagger, totals.throwDagger.toLong(), RFColors.throwDaggerAmber),
  Triple(Res.string.player_card_stat_stuns, totals.stuns.toLong(), RFColors.stunDeepRed),
  Triple(Res.string.player_card_stat_staggers, totals.staggers.toLong(), RFColors.staggerBrown),
  Triple(Res.string.player_card_stat_petrification, totals.petrification.toLong(), RFColors.petrificationGray),
  Triple(Res.string.player_card_stat_absorb_lifeforce, totals.absorbLifeforce.toLong(), RFColors.absorbLifeforceMagenta),
  Triple(Res.string.player_card_stat_corrosive_barrage, totals.corrosiveBarrage.toLong(), RFColors.corrosiveBarrageLime),
  Triple(Res.string.player_card_stat_blinded_by_crows, totals.blindedByCrows.toLong(), RFColors.blindedByCrowsDark),
  Triple(Res.string.player_card_stat_banishment, totals.banishment.toLong(), RFColors.banishmentPurple),
  Triple(Res.string.player_card_stat_backdraft, totals.backdraftDamage, RFColors.backdraftOrange),
  Triple(Res.string.player_card_stat_dissonance_quake, totals.dissonanceQuake.toLong(), RFColors.dissonanceQuakeRed),
  Triple(Res.string.player_card_stat_critical_discord_aoe, totals.criticalDiscordAoE.toLong(), RFColors.criticalDiscordAoEPurple),
  Triple(Res.string.player_card_stat_shackle, totals.shackle.toLong(), RFColors.shackleOrange),
  Triple(Res.string.player_card_stat_dissonance_non_aoe, totals.dissonanceNonAoE.toLong(), RFColors.dissonanceNonAoEYellow),
  Triple(Res.string.player_card_stat_critical_discord_non_aoe, totals.criticalDiscordNonAoE.toLong(), RFColors.criticalDiscordNonAoEPink),
  Triple(Res.string.player_card_stat_battle_hymn, totals.battleHymn.toLong(), RFColors.battleHymnGold),
  Triple(Res.string.player_card_stat_mist_sunder, totals.mistSunder.toLong(), RFColors.mistSunderCyan),
  Triple(Res.string.player_card_stat_regular_sunder, totals.regularSunder.toLong(), RFColors.regularSunderOrange),
  Triple(Res.string.player_card_stat_impales, totals.impaleImmunity.toLong(), RFColors.impaleImmunitySteel),
  Triple(Res.string.player_card_stat_protective_wings, totals.protectiveWings.toLong(), RFColors.protectiveWingsGold),
  Triple(Res.string.player_card_stat_courageous_action, totals.courageousAction.toLong(), RFColors.courageousActionBright),
  Triple(Res.string.player_card_stat_mana_barrier, totals.manaBarrier.toLong(), RFColors.manaBarrierBlue),
  Triple(Res.string.player_card_stat_revive, totals.revive.toLong(), RFColors.reviveGhostWhite),
  Triple(Res.string.player_card_stat_mist_retribution_casts, totals.mistRetributionCasts.toLong(), RFColors.mistRetributionTeal),
  Triple(Res.string.player_card_stat_mist_retribution_seconds, totals.mistRetributionSeconds, RFColors.mistRetributionTeal),
  Triple(Res.string.player_card_stat_enervated, totals.enervated.toLong(), RFColors.enervatedPurple),
  Triple(Res.string.player_card_stat_enervated_gale, totals.enervatedGale.toLong(), RFColors.enervatedGaleBlue),
  Triple(Res.string.player_card_stat_enervated_lightning, totals.enervatedLightning.toLong(), RFColors.enervatedLightningYellow),
  Triple(Res.string.player_card_stat_blocks, totals.blocks.toLong(), RFColors.avoidanceBlockBlue),
  Triple(Res.string.player_card_stat_damage_blocked, totals.blockMitigated, RFColors.avoidanceBlockBlue),
  Triple(Res.string.player_card_stat_parries, totals.parries.toLong(), RFColors.avoidanceParryAmber),
  Triple(Res.string.player_card_stat_damage_parried, totals.parryMitigated, RFColors.avoidanceParryAmber),
  Triple(Res.string.player_card_stat_evades, totals.evades.toLong(), RFColors.avoidanceEvadeGreen),
  Triple(Res.string.player_card_stat_immunes, totals.immunes.toLong(), RFColors.avoidanceImmunePurple),
  Triple(Res.string.player_card_stat_misses, totals.misses.toLong(), RFColors.avoidanceMissGray),
  Triple(Res.string.player_card_stat_absorbs, totals.absorbs, RFColors.avoidanceAbsorbCyan),
  Triple(Res.string.player_card_stat_crits, totals.crits.toLong(), RFColors.critGold),
  Triple(Res.string.player_card_stat_max_hit, totals.maxHit.toLong(), RFColors.maxHitRed),
  Triple(Res.string.player_card_stat_average_hit, totals.averageHit, RFColors.averageHitTeal),
  Triple(Res.string.player_card_stat_crit_heals, totals.critHeals.toLong(), RFColors.critGold),
  Triple(Res.string.player_card_stat_max_heal, totals.maxHeal.toLong(), RFColors.maxHitRed),
  Triple(Res.string.player_card_stat_average_heal, totals.averageHeal, RFColors.averageHitTeal),
  Triple(Res.string.player_card_stat_glider, totals.glider.toLong(), RFColors.gliderBlue),
  Triple(Res.string.player_card_stat_items, totals.items.toLong(), RFColors.itemSkillYellow),
  Triple(Res.string.player_card_stat_potions, totals.potions.toLong(), RFColors.potionTeal),
  Triple(Res.string.player_card_stat_kills_most_damage, totals.kills.toLong(), RFColors.killsRed),
  Triple(Res.string.player_card_stat_kills_killing_blow, totals.killsKB.toLong(), RFColors.killsHaranyaGreen),
  Triple(Res.string.player_card_stat_total_damage_taken, totals.damageTaken.toLong(), RFColors.killsRed),
  Triple(Res.string.player_card_stat_total_heals_received, totals.healsReceived.toLong(), RFColors.healsGreen),
  // Stillness tracking
  Triple(Res.string.player_card_stat_stillness_cleanses, totals.stillnessCleanses.toLong(), RFColors.stillnessCleanses),
  Triple(Res.string.player_card_stat_stillness_dispels, totals.stillnessDispels.toLong(), RFColors.stillnessDispels),
  Triple(Res.string.player_card_stat_stillness_charms_cleansed, totals.stillnessCharmsCleansed.toLong(), RFColors.stillnessCharmsCleansed),
  Triple(Res.string.player_card_stat_stillness_most_affected, totals.stillnessMostAffected.toLong(), RFColors.stillnessMostAffected),
  Triple(Res.string.player_card_stat_stillness_avg_affected, totals.stillnessAverageAffected.toLong(), RFColors.stillnessAvgAffected),
  Triple(Res.string.player_card_stat_stillness_least_affected, totals.stillnessLeastAffected.toLong(), RFColors.stillnessLeastAffected),
  // Kill damage tracking
  Triple(Res.string.player_card_stat_damage_towards_kills_md, totals.damageTowardsKillsMD, RFColors.damageTowardsKillsMD),
  Triple(Res.string.player_card_stat_damage_towards_kills_kb, totals.damageTowardsKillsKB, RFColors.damageTowardsKillsKB),
  // Sacred Dance placeholder
  Triple(Res.string.player_card_stat_sacrifice_dance_saves, totals.sacDanceLivesSaved.toLong(), RFColors.sacDanceLivesSaved)
)

@Composable
fun StatRow(label: String, value: Long, valueColor: Color = RFColors.TextPrimary) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Text(text = label, color = RFColors.TextSecondary, fontSize = 13.sp)
    Text(text = value.humanReadableAbbreviation(), color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
  }
}

@Composable
fun CompactSessionTotals(
  playerName: String,
  modifier: Modifier = Modifier,
  columns: Int = 3
) {
  val card by PlayerCacheInteractor.observeCard(playerName).collectAsState()

  val sessionTotals = card?.let { SessionTotals.fromPlayerCard(it) } ?: return

  Column(
    modifier = modifier
      .clip(RoundedCornerShape(8.dp))
      .background(RFColors.CardBackground.copy(alpha = 0.85f))
      .padding(horizontal = 10.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp)
  ) {
    Text(
      text = playerName,
      color = RFColors.TextPrimary,
      fontSize = 11.sp,
      fontWeight = FontWeight.Bold,
      maxLines = 1
    )

    val entries = sessionStatEntries(sessionTotals)
    val perCol = (entries.size + columns - 1) / columns
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      for (c in 0 until columns) {
        Column(modifier = Modifier.weight(1f)) {
          entries.drop(c * perCol).take(perCol).forEach { (labelRes, value, color) ->
            CompactStatRow(stringResource(labelRes), value, color)
          }
        }
      }
    }
  }
}

@Composable
private fun CompactStatRow(label: String, value: Long, valueColor: Color) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(text = label, color = RFColors.TextSecondary, fontSize = 9.sp)
    Text(text = value.humanReadableAbbreviation(), color = valueColor, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
  }
}
