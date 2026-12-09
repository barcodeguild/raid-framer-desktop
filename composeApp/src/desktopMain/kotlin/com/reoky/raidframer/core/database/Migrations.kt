package com.reoky.raidframer.core.database

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection

val MIGRATION_2_3 = object : Migration(2, 3) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN killCounterMode TEXT NOT NULL DEFAULT 'MOST_DAMAGE'").use {
      it.step()
    }
  }
}

// added boolean  val companionPlayCharmSound: Boolean = false, to ConfigEntity
val MIGRATION_3_4 = object : Migration(3, 4) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN companionPlayCharmSound INTEGER NOT NULL DEFAULT 1").use {
      it.step()
    }
  }
}

// added int   val leaderships: Int = 0, to PlayerCacheEntity
val MIGRATION_4_5 = object : Migration(4, 5) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE player_cache ADD COLUMN leaderships INTEGER NOT NULL DEFAULT 0").use {
      it.step()
    }
  }
}

// added   val allowPVEDamage: Boolean = false, flag to ConfigEntity
val MIGRATION_5_6 = object : Migration(5, 6) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN allowPVEDamage INTEGER NOT NULL DEFAULT 0").use {
      it.step()
    }
  }
}

// added   val lifetimeTotalKillsKB: Long = 0L, to PlayerCacheEntity to support computing both kill methods in parallel
val MIGRATION_6_7 = object : Migration(6, 7) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalKillsKB INTEGER NOT NULL DEFAULT 0").use {
      it.step()
    }
  }
}

// added songs to player cache for tracking song applications (ballad, chanty etc)
val MIGRATION_7_8 = object : Migration(7, 8) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalSongs INTEGER NOT NULL DEFAULT 0").use {
      it.step()
    }
  }
}


// added buffs applied to player cache for tracking buff applications (all buffs)
val MIGRATION_8_9 = object : Migration(8, 9) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalBuffsApplied INTEGER NOT NULL DEFAULT 0").use {
      it.step()
    }
  }
}

// migration to add   val lifetimeTotalHealsReceived: Long = 0L, to PlayerCacheEntity for tracking heals received over time
val MIGRATION_9_10 = object : Migration(9, 10) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalHealsReceived INTEGER NOT NULL DEFAULT 0")
      .use {
        it.step()
      }
  }
}

// add val lifetimeTotalPotionUsages: Long = 0L,
val MIGRATION_10_11 = object : Migration(10, 11) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalPotionUsages INTEGER NOT NULL DEFAULT 0").use {
      it.step()
    }
  }
}

// added val lastKrakenShield: Long = 0L,
val MIGRATION_11_12 = object : Migration(11, 12) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastKrakenShield INTEGER NOT NULL DEFAULT 0").use {
      it.step()
    }
  }
}

// added val companionShowDistressedInChat: Boolean = true, to ConfigEntity
val MIGRATION_12_13 = object : Migration(12, 13) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN companionShowDistressedInChat INTEGER NOT NULL DEFAULT 1").use {
      it.step()
    }
  }
}

// added val installationFinalized: Boolean = false,
val MIGRATION_13_14 = object : Migration(13, 14) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN installationFinalized INTEGER NOT NULL DEFAULT 0").use {
      it.step()
    }
  }
}

// added combat overlay visibility flags to ConfigEntity
val MIGRATION_14_15 = object : Migration(14, 15) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN combatShowDamageColumn INTEGER NOT NULL DEFAULT 1")
      .use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN combatShowHealsColumn INTEGER NOT NULL DEFAULT 1")
      .use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN combatShowCCColumn INTEGER NOT NULL DEFAULT 1").use { it.step() }
  }
}

// added combatControlsFadeEnabled to ConfigEntity (06/07/26)
val MIGRATION_15_16 = object : Migration(15, 16) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN combatControlsFadeEnabled INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
  }
}

// added val windowOpacity: Float = 0.43f, added to ConfigEntity (06/13/26)
val MIGRATION_16_17 = object : Migration(16, 17) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN windowOpacity REAL NOT NULL DEFAULT 0.43").use { it.step() }
  }
}

// added val windowColor: Int = 0, added to ConfigEntity
val MIGRATION_17_18 = object : Migration(17, 18) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN windowColor INTEGER NOT NULL DEFAULT 0").use { it.step() }
  }
}

// added session recording fields to ConfigEntity (lastSessionTitle, lastSessionStart, lastSessionType)
val MIGRATION_18_19 = object : Migration(18, 19) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN lastSessionTitle TEXT NOT NULL DEFAULT ''").use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN lastSessionStart INTEGER NOT NULL DEFAULT 0").use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN lastSessionType TEXT NOT NULL DEFAULT ''").use { it.step() }
  }
}

val MIGRATION_19_20 = object : Migration(19, 20) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN lastSessionDurationMs INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN lastSessionExportDir TEXT NOT NULL DEFAULT ''").use { it.step() }
  }
}

// added exportIncludeRawJsonLogs to ConfigEntity (06/20/26)
val MIGRATION_20_21 = object : Migration(20, 21) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN exportIncludeRawJsonLogs INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
  }
}

// added seed table config fields to ConfigEntity
val MIGRATION_21_22 = object : Migration(21, 22) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN seedTableLastAppliedTimestamp INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN seedTableFileName TEXT NOT NULL DEFAULT ''").use { it.step() }
  }
}

// added preferredLanguage to ConfigEntity
val MIGRATION_22_23 = object : Migration(22, 23) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN preferredLanguage TEXT NOT NULL DEFAULT ''").use { it.step() }
  }
}

// added combat custom category columns to ConfigEntity
val MIGRATION_23_24 = object : Migration(23, 24) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN combatCustomCategory1 TEXT NOT NULL DEFAULT ''").use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN combatCustomCategory2 TEXT NOT NULL DEFAULT ''").use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN combatCustomCategory3 TEXT NOT NULL DEFAULT ''").use { it.step() }
  }
}

// added player_session_totals table to persist per-player session snapshots at the end of a recording
// session. The PlayerCardOverlay uses these rows to render historical session totals ("Previous Session",
// "Last N Sessions", "All Sessions"). Composite primary key (playerName, sessionStart) makes the archive
// step idempotent if it runs twice for the same session.
val MIGRATION_24_25 = object : Migration(24, 25) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare(
      """
      CREATE TABLE IF NOT EXISTS player_session_totals (
        playerName TEXT NOT NULL,
        sessionStart INTEGER NOT NULL,
        sessionEnd INTEGER NOT NULL,
        sessionType TEXT NOT NULL DEFAULT '',
        sessionTitle TEXT NOT NULL DEFAULT '',
        totalDamage INTEGER NOT NULL DEFAULT 0,
        totalHealing INTEGER NOT NULL DEFAULT 0,
        totalCC INTEGER NOT NULL DEFAULT 0,
        totalBuffs INTEGER NOT NULL DEFAULT 0,
        totalDebuffs INTEGER NOT NULL DEFAULT 0,
        totalCharms INTEGER NOT NULL DEFAULT 0,
        totalSongs INTEGER NOT NULL DEFAULT 0,
        totalDistresses INTEGER NOT NULL DEFAULT 0,
        totalSilences INTEGER NOT NULL DEFAULT 0,
        totalGliderUses INTEGER NOT NULL DEFAULT 0,
        totalItemSkills INTEGER NOT NULL DEFAULT 0,
        totalPotions INTEGER NOT NULL DEFAULT 0,
        totalKills INTEGER NOT NULL DEFAULT 0,
        totalKillsKB INTEGER NOT NULL DEFAULT 0,
        totalDeaths INTEGER NOT NULL DEFAULT 0,
        totalDamageTaken INTEGER NOT NULL DEFAULT 0,
        totalHealsReceived INTEGER NOT NULL DEFAULT 0,
        totalOdeHeals INTEGER NOT NULL DEFAULT 0,
        PRIMARY KEY (playerName, sessionStart)
      )
      """.trimIndent()
    ).use { it.step() }
  }
}

// added companionShowDebugInfo and companionShowDeathsPerMinute to ConfigEntity
val MIGRATION_25_26 = object : Migration(25, 26) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN companionShowDebugInfo INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN companionShowDeathsPerMinute INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
  }
}

// added autoUpdateEnabled to ConfigEntity
val MIGRATION_26_27 = object : Migration(26, 27) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN autoUpdateEnabled INTEGER NOT NULL DEFAULT 1").use { it.step() }
  }
}

// added allowOdeToRecoveryCountAsHeals to ConfigEntity for filtering Ode heals in rankings
val MIGRATION_27_28 = object : Migration(27, 28) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN allowOdeToRecoveryCountAsHeals INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
  }
}

// added lifetimeTotalTigerStrikes to player_cache and totalTigerStrikes to player_session_totals for Battlerage tiger strike heuristic
val MIGRATION_28_29 = object : Migration(28, 29) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalTigerStrikes INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalTigerStrikes INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
  }
}

// added lifetime freeze/trip/bubble/bracing/shieldstrip/weapondisable/potiondisable/bdglider/crystalwings/gliderdisable/provoke totals to player_cache and session totals
val MIGRATION_29_30 = object : Migration(29, 30) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalFreezes INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalTrips INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalBubbles INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalBracings INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalShieldStrip INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalWeaponDisables INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalPotionDisables INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalBdGlider INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalCrystalWings INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalGliderDisables INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalProvoked INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalFreezes INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalTrips INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalBubbles INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalBracings INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalShieldStrip INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalWeaponDisables INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalPotionDisables INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalBdGlider INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalCrystalWings INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalGliderDisables INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalProvoked INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
  }
}

// added lastRavenspineWings, lastTWTGlider, lastMoonshadowGlider to player_cache for glider buff tracking
val MIGRATION_30_31 = object : Migration(30, 31) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastRavenspineWings INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastTWTGlider INTEGER NOT NULL DEFAULT 0").use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastMoonshadowGlider INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
  }
}

// added packed usage fields for all utility items (snake, BD, anthalon, library, serpentis, mistsong)
val MIGRATION_31_32 = object : Migration(31, 32) {
  override fun migrate(connection: SQLiteConnection) {
    // snake weapons and shield
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastSnakeGreatsword INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastSnakeShield INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastSnakeSword INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastSnakeAxe INTEGER NOT NULL DEFAULT 0").use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastSnakeScepter INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastSnakeGun INTEGER NOT NULL DEFAULT 0").use { it.step() }
    // black dragon items
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastBdShield INTEGER NOT NULL DEFAULT 0").use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastBdClub INTEGER NOT NULL DEFAULT 0").use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastBdBow INTEGER NOT NULL DEFAULT 0").use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastBdRifle INTEGER NOT NULL DEFAULT 0").use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastBdStaff INTEGER NOT NULL DEFAULT 0").use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastBdSword INTEGER NOT NULL DEFAULT 0").use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastBd2hSword INTEGER NOT NULL DEFAULT 0").use { it.step() }
    // anthalon items
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastAnthSetPull INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastGardenAnthSetPull INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    // library dungeon items
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastLibBow INTEGER NOT NULL DEFAULT 0").use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastLibDagger INTEGER NOT NULL DEFAULT 0").use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastLibShortspear INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastLibStaff INTEGER NOT NULL DEFAULT 0").use { it.step() }
    // serpentis dungeon items
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastSerpStaff INTEGER NOT NULL DEFAULT 0").use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastSerpShield INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    // mistsong dungeon items
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastMistNodachi INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastMistDagger INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lastMistShield INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
  }
}

// added previousSessionStart to config for item highlight persistence across sessions
val MIGRATION_32_33 = object : Migration(32, 33) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN previousSessionStart INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
  }
}

// added defiance, garden defiance, purge, and sacrifice dance totals (08/04/26)
val MIGRATION_33_34 = object : Migration(33, 34) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalDefiance INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalGardenDefiance INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalPurges INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalSacDances INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalDefiance INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalGardenDefiance INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalPurges INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalSacDances INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
  }
}

// Added PNG export background selection, solid color, custom path, and dimness.
val MIGRATION_34_35 = object : Migration(34, 35) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN exportBackgroundSelection TEXT NOT NULL DEFAULT 'REOKY'")
      .use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN exportCustomBackgroundPath TEXT NOT NULL DEFAULT ''")
      .use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN exportBackgroundColor INTEGER NOT NULL DEFAULT -16777216")
      .use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN exportBackgroundDimness REAL NOT NULL DEFAULT 0.20")
      .use { it.step() }
  }
}

// Added item use overlay toggle and combat overlay spec icons toggle.
val MIGRATION_35_36 = object : Migration(35, 36) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN itemUseOverlayEnabled INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN combatShowSpecIcons INTEGER NOT NULL DEFAULT 1").use { it.step() }
  }
}

// added Deep Tranquility buff tracking (buff id 29951)
val MIGRATION_36_37 = object : Migration(36, 37) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalDeepTranquility INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalDeepTranquility INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
  }
}

// added new debuff/buff/spell tracking columns (08/13/26)
val MIGRATION_37_38 = object : Migration(37, 38) {
  override fun migrate(connection: SQLiteConnection) {
    // Debuffs
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalDeependDebuff INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalThrowDagger INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalStuns INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalStaggers INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalPetrification INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalAbsorbLifeforce INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalCorrosiveBarrage INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalBlindedByCrows INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalMistSunder INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    // Buffs
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalRegularSunder INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalImpaleImmunity INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalProtectiveWings INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalCourageousAction INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalManaBarrier INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    // Spells
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalRevive INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    // Session totals
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalDeependDebuff INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalThrowDagger INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalStuns INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalStaggers INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalPetrification INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalAbsorbLifeforce INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalCorrosiveBarrage INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalBlindedByCrows INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalMistSunder INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalRegularSunder INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalImpaleImmunity INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalProtectiveWings INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalCourageousAction INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalManaBarrier INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalRevive INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
  }
}

// Added PNG export toggle and additional export language selections.
val MIGRATION_38_39 = object : Migration(38, 39) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN exportPngEnabled INTEGER NOT NULL DEFAULT 1").use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN exportPngLanguages TEXT NOT NULL DEFAULT ''").use { it.step() }
  }
}

// Added performance settings for granular control over event tracking and resource usage.
val MIGRATION_39_40 = object : Migration(39, 40) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN performanceCompanionEnabled INTEGER NOT NULL DEFAULT 1")
      .use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN performanceRaidBuffScanning INTEGER NOT NULL DEFAULT 1")
      .use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN performanceBuffDebuffTracking INTEGER NOT NULL DEFAULT 1")
      .use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN performanceRaidRosterTracking INTEGER NOT NULL DEFAULT 1")
      .use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN performanceDuelTracking INTEGER NOT NULL DEFAULT 1")
      .use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN performanceTargetChangedTracking INTEGER NOT NULL DEFAULT 1")
      .use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN performanceBattleGraphEnabled INTEGER NOT NULL DEFAULT 1")
      .use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN performanceEventHistoryDepth INTEGER NOT NULL DEFAULT 500")
      .use { it.step() }
  }
}

// Added battle graph spell depth setting to cap per-target spell breakdowns for memory optimization.
val MIGRATION_40_41 = object : Migration(40, 41) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN performanceBattleGraphSpellDepth INTEGER NOT NULL DEFAULT 30")
      .use { it.step() }
  }
}

// Added combatOverlayAsTooltipEnabled to ConfigEntity (08/23/26)
val MIGRATION_41_42 = object : Migration(41, 42) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN combatOverlayAsTooltipEnabled INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
  }
}

// Added Raid Caller / Leader overlay config to ConfigEntity (08/24/26)
val MIGRATION_42_43 = object : Migration(42, 43) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN raidCallerOverlayEnabled INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN raidCallerLootBuffThreshold INTEGER NOT NULL DEFAULT 150")
      .use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN raidCallerBuffRequirements TEXT NOT NULL DEFAULT 'FEAST_RIBS,GOBLET,STATUE_BUFF,WAR_DRUM'")
      .use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN raidCallerBuffGracePeriod TEXT NOT NULL DEFAULT 'FIFTEEN_MINUTES'")
      .use { it.step() }
  }
}

// Added editable meta specs to ConfigEntity (08/25/26). Empty string = stock sets.
val MIGRATION_43_44 = object : Migration(43, 44) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN customMetaSpecsJson TEXT NOT NULL DEFAULT ''").use { it.step() }
  }
}

// Added Pocket journal metadata, tags, and attachment tracking (08/31/26).
val MIGRATION_44_45 = object : Migration(44, 45) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare(
      """
      CREATE TABLE IF NOT EXISTS pocket_entries (
        id TEXT NOT NULL PRIMARY KEY,
        createdAt INTEGER NOT NULL,
        updatedAt INTEGER NOT NULL,
        title TEXT NOT NULL DEFAULT '',
        markdownPath TEXT NOT NULL
      )
      """.trimIndent()
    ).use { it.step() }

    connection.prepare("CREATE INDEX IF NOT EXISTS index_pocket_entries_createdAt ON pocket_entries(createdAt)")
      .use { it.step() }
    connection.prepare("CREATE INDEX IF NOT EXISTS index_pocket_entries_updatedAt ON pocket_entries(updatedAt)")
      .use { it.step() }

    connection.prepare(
      """
      CREATE TABLE IF NOT EXISTS pocket_tags (
        entryId TEXT NOT NULL,
        tag TEXT NOT NULL,
        normalizedTag TEXT NOT NULL,
        PRIMARY KEY(entryId, normalizedTag)
      )
      """.trimIndent()
    ).use { it.step() }

    connection.prepare("CREATE INDEX IF NOT EXISTS index_pocket_tags_normalizedTag ON pocket_tags(normalizedTag)")
      .use { it.step() }

    connection.prepare(
      """
      CREATE TABLE IF NOT EXISTS pocket_attachments (
        id TEXT NOT NULL PRIMARY KEY,
        entryId TEXT NOT NULL,
        relativePath TEXT NOT NULL,
        mimeType TEXT NOT NULL,
        createdAt INTEGER NOT NULL
      )
      """.trimIndent()
    ).use { it.step() }

    connection.prepare("CREATE INDEX IF NOT EXISTS index_pocket_attachments_entryId ON pocket_attachments(entryId)")
      .use { it.step() }
  }
}

val MIGRATION_45_46 = object : Migration(45, 46) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN nearbySlidingWindowMinutes INTEGER NOT NULL DEFAULT 15")
      .use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN nearbyParticipationStage INTEGER NOT NULL DEFAULT 1")
      .use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN nearbyBehaviorSensitivity INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
  }
}

val MIGRATION_46_47 = object : Migration(46, 47) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN raidCallerAllowGuildBuff INTEGER NOT NULL DEFAULT 1")
      .use { it.step() }
  }
}

val MIGRATION_47_48 = object : Migration(47, 48) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN renderingBackend TEXT NOT NULL DEFAULT 'DEFAULT'")
      .use { it.step() }
  }
}

// added avoidance + mitigation lifetime totals to player_cache and session totals to
// player_session_totals so the session card's avoidance rows persist historically and
// match the lifetime card (10/05/26)
val MIGRATION_48_49 = object : Migration(48, 49) {
  override fun migrate(connection: SQLiteConnection) {
    // lifetime avoidance totals
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalBlocks INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalParries INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalEvades INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalImmunes INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalMisses INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalAbsorbs INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalBlockMitigated INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalParryMitigated INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalOdeHeals INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    // session avoidance totals
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalBlocks INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalParries INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalEvades INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalImmunes INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalMisses INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalAbsorbs INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalBlockMitigated INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalParryMitigated INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
  }
}

// Added exportHidePirateWhenUnranked to ConfigEntity (10/07/26)
val MIGRATION_49_50 = object : Migration(49, 50) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN exportHidePirateWhenUnranked INTEGER NOT NULL DEFAULT 1")
      .use { it.step() }
  }
}

// Added hit quality session totals to player_session_totals (10/11/26)
// Critical hit counts, max hit with spell name, and total hit count for average calculation
val MIGRATION_50_51 = object : Migration(50, 51) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalCritDamageCount INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalCritHealCount INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalDamageEventCount INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalHealEventCount INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalMaxHit INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalMaxHitSpell TEXT NOT NULL DEFAULT ''")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalHitCount INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
  }
}

// Added hit quality lifetime totals to player_cache (10/11/26)
val MIGRATION_51_52 = object : Migration(51, 52) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalCritDamageCount INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalCritHealCount INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalDamageEventCount INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalHealEventCount INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalMaxHit INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalMaxHitSpell TEXT NOT NULL DEFAULT ''")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalHitCount INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalDamageForAvg INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
  }
}

// Separated hit quality stats into damage (DPS) and healing categories (10/13/26)
// Healing stats exclude self-casts (potions, self-heals) by only counting spells on other targets
val MIGRATION_52_53 = object : Migration(52, 53) {
  override fun migrate(connection: SQLiteConnection) {
    // player_cache: replace combined lifetime fields with separate damage/healing fields
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeMaxHitDamage INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeMaxHitDamageSpell TEXT NOT NULL DEFAULT ''")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeDamageHitCount INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeDamageTotalForAvg INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeMaxHitHeal INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeMaxHitHealSpell TEXT NOT NULL DEFAULT ''")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeHealHitCount INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeHealTotalForAvg INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    // Drop old combined columns from MIGRATION_51_52 that are no longer in the Kotlin model
    connection.prepare("ALTER TABLE player_cache DROP COLUMN lifetimeTotalHitCount")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache DROP COLUMN lifetimeTotalMaxHit")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache DROP COLUMN lifetimeTotalMaxHitSpell")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache DROP COLUMN lifetimeTotalDamageForAvg")
      .use { it.step() }
    // player_session_totals: replace combined fields with separate damage/healing fields
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalMaxHitDamage INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalMaxHitDamageSpell TEXT NOT NULL DEFAULT ''")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalDamageHitCount INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalMaxHitHeal INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalMaxHitHealSpell TEXT NOT NULL DEFAULT ''")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalHealHitCount INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    // Drop old combined columns from MIGRATION_50_51 that are no longer in the Kotlin model
    connection.prepare("ALTER TABLE player_session_totals DROP COLUMN totalMaxHit")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals DROP COLUMN totalMaxHitSpell")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals DROP COLUMN totalHitCount")
      .use { it.step() }
  }
}

// Added Songcraft triplet stats (10/18/26)
// AoE triplet: Dissonance Quake, Critical Discord AoE, Shackle
// Non-AoE triplet: Dissonance (non-AoE), Critical Discord (non-AoE), Battle Hymn
val MIGRATION_53_54 = object : Migration(53, 54) {
  override fun migrate(connection: SQLiteConnection) {
    // player_cache lifetime totals
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalDissonanceQuake INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalCriticalDiscordAoE INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalShackle INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalDissonanceNonAoE INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalCriticalDiscordNonAoE INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalBattleHymn INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    // player_session_totals
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalDissonanceQuake INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalCriticalDiscordAoE INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalShackle INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalDissonanceNonAoE INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalCriticalDiscordNonAoE INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalBattleHymn INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
  }
}

// Added nearbyShowInRaidOnly to filter nearby sections to in-raid same-faction players only (10/28/26)
val MIGRATION_54_55 = object : Migration(54, 55) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN nearbyShowInRaidOnly INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
  }
}

// Added Stillness tracking, kill damage tracking, and Sacred Dance placeholder (11/03/26)
val MIGRATION_55_56 = object : Migration(55, 56) {
  override fun migrate(connection: SQLiteConnection) {
    // player_cache: Stillness lifetime stats (new embedded group PlayerCacheLifetimeStillness)
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeStillnessCleanses INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeStillnessDispels INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeStillnessCharmsCleansed INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeStillnessMostAffectedEnemies INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeStillnessAverageAffectedEnemies INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeStillnessLeastAffectedEnemies INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeSacDanceLivesSaved INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    // player_cache: Kill damage lifetime stats (added to PlayerCacheLifetimeCombat)
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeDamageTowardsKillsMD INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeDamageTowardsKillsKB INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    // player_session_totals: Stillness session totals
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalStillnessCleanses INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalStillnessDispels INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalStillnessCharmsCleansed INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalStillnessMostAffectedEnemies INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalStillnessAverageAffectedEnemies INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalStillnessLeastAffectedEnemies INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    // player_session_totals: Kill damage session totals
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalDamageTowardsKillsMD INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalDamageTowardsKillsKB INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    // player_session_totals: Sacred Dance placeholder
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalSacDanceLivesSaved INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
  }
}

// Added Banishment and Backdraft tracking (11/28/26)
val MIGRATION_56_57 = object : Migration(56, 57) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalBanishment INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalBackdraftDamage INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalBanishment INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalBackdraftDamage INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
  }
}

// Added Mist Retribution duration/casts and Enervated variants (11/28/26)
val MIGRATION_57_58 = object : Migration(57, 58) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalMistRetributionCasts INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalMistRetributionMs INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalEnervated INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalEnervatedGale INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_cache ADD COLUMN lifetimeTotalEnervatedLightning INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalMistRetributionCasts INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalMistRetributionMs INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalEnervated INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalEnervatedGale INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE player_session_totals ADD COLUMN totalEnervatedLightning INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
  }
}

// Added skill breakdown PNG export preferences
val MIGRATION_58_59 = object : Migration(58, 59) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("ALTER TABLE config ADD COLUMN exportSkillBreakdownsEnabled INTEGER NOT NULL DEFAULT 0")
      .use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN exportSkillBreakdownPlayerCount INTEGER NOT NULL DEFAULT 50")
      .use { it.step() }
    connection.prepare("ALTER TABLE config ADD COLUMN exportSkillBreakdownSpellCount INTEGER NOT NULL DEFAULT 7")
      .use { it.step() }
  }
}

// Updated available skill breakdown spell-count preferences
val MIGRATION_59_60 = object : Migration(59, 60) {
  override fun migrate(connection: SQLiteConnection) {
    connection.prepare("UPDATE config SET exportSkillBreakdownSpellCount = 25 WHERE exportSkillBreakdownSpellCount NOT IN (25, 50)")
      .use { it.step() }
  }
}
