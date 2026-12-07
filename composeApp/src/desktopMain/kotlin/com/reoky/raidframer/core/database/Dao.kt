package com.reoky.raidframer.core.database

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlin.text.orEmpty

@Database(
  entities = [
    WindowStateEntity::class,
    ConfigEntity::class,
    PlayerCacheEntity::class,
    PlayerSessionTotalsEntity::class,
    PocketEntryEntity::class,
    PocketTagEntity::class,
    PocketAttachmentEntity::class
  ],
  version = SCHEMA_VERSION,
  exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun getWindowStateDao(): WindowStateDao
  abstract fun getConfigDao(): ConfigDao
  abstract fun getPlayerCacheDao(): PlayerCacheDao
  abstract fun getPlayerSessionDao(): PlayerSessionDao
  abstract fun getPocketDao(): PocketDao
}

@Dao
interface WindowStateDao {
  @Query("SELECT * FROM window_states")
  suspend fun getAll(): List<WindowStateEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(state: WindowStateEntity)

  @Query("DELETE FROM window_states")
  suspend fun deleteAll()
}

@Dao interface ConfigDao {
  @Query("SELECT * FROM config WHERE id = 0")
  suspend fun getConfig(): ConfigEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(config: ConfigEntity)
}

@Dao
interface PlayerCacheDao {
  @Query("SELECT * FROM player_cache WHERE playerName = :name")
  suspend fun getPlayerCacheFor(name: String): PlayerCacheEntity?

  @Query("SELECT * FROM player_cache ORDER BY lastSeen DESC LIMIT 10000")
  suspend fun getRecentPlayerCacheMetadata(): List<PlayerCacheEntity>

  @Query("SELECT * FROM player_cache WHERE playerName LIKE '%' || :query || '%' OR lastKnownGuild LIKE '%' || :query || '%' ORDER BY lastSeen DESC LIMIT :limit")
  suspend fun searchPlayers(query: String, limit: Int = 50): List<PlayerCacheEntity>

  @Query("SELECT * FROM player_cache ORDER BY lastSeen DESC LIMIT :limit OFFSET :offset")
  suspend fun getPlayersPaged(limit: Int, offset: Int): List<PlayerCacheEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(cache: PlayerCacheEntity)

  @Query("DELETE FROM player_cache WHERE playerName = :name")
  suspend fun deletePlayerCache(name: String)

  @Query("SELECT COUNT(*) FROM player_cache")
  suspend fun getPlayerCount(): Int
}

@Dao
interface PlayerSessionDao {
  // Newest first; used by "Previous Session" / "Last N Sessions" / "All Sessions" UIs.
  @Query("SELECT * FROM player_session_totals WHERE playerName = :playerName ORDER BY sessionEnd DESC")
  suspend fun getSessionsForPlayer(playerName: String): List<PlayerSessionTotalsEntity>

  // Same ordering but bounded for "Last N" lookups so we never aggregate more than the user asked for.
  @Query("SELECT * FROM player_session_totals WHERE playerName = :playerName ORDER BY sessionEnd DESC LIMIT :limit")
  suspend fun getRecentSessionsForPlayer(playerName: String, limit: Int): List<PlayerSessionTotalsEntity>

  // Distinct recent session starts for the dropdown / scope label (e.g. "5 sessions logged").
  @Query("SELECT COUNT(*) FROM player_session_totals WHERE playerName = :playerName")
  suspend fun getSessionCountForPlayer(playerName: String): Int

  // Entire-session mode: distinct sessions across all players with roster size.
  @Query("SELECT sessionStart, MAX(sessionEnd) AS sessionEnd, MAX(sessionType) AS sessionType, MAX(sessionTitle) AS sessionTitle, COUNT(*) AS playerCount FROM player_session_totals GROUP BY sessionStart ORDER BY sessionStart DESC")
  suspend fun getDistinctSessions(): List<SessionSummary>

  @Query("SELECT * FROM player_session_totals WHERE sessionStart IN (:starts) ORDER BY sessionStart DESC, totalDamage DESC")
  suspend fun getRowsForSessions(starts: List<Long>): List<PlayerSessionTotalsEntity>

  @Query("SELECT * FROM player_session_totals WHERE sessionStart = :start ORDER BY totalDamage DESC")
  suspend fun getRowsForSession(start: Long): List<PlayerSessionTotalsEntity>

  // Composite primary key (playerName, sessionStart) makes this an upsert: re-archiving a session
  // is a no-op rather than a duplicate row. Cheaper than a defensive DELETE-then-INSERT.
  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(session: PlayerSessionTotalsEntity)

  // Sessions for a player within a date range (attendance calendar)
  @Query("SELECT * FROM player_session_totals WHERE playerName = :playerName AND sessionStart >= :startMs AND sessionStart < :endMs ORDER BY sessionStart ASC")
  suspend fun getSessionsForPlayerInRange(playerName: String, startMs: Long, endMs: Long): List<PlayerSessionTotalsEntity>

  // All distinct session starts in a date range (total events for a month)
  @Query("SELECT sessionStart, MAX(sessionEnd) AS sessionEnd, MAX(sessionType) AS sessionType, MAX(sessionTitle) AS sessionTitle, COUNT(*) AS playerCount FROM player_session_totals WHERE sessionStart >= :startMs AND sessionStart < :endMs GROUP BY sessionStart ORDER BY sessionStart ASC")
  suspend fun getDistinctSessionsInRange(startMs: Long, endMs: Long): List<SessionSummary>

  // All players' session counts for a date range (best attendance ranking)
  @Query("SELECT playerName, COUNT(DISTINCT sessionStart) AS sessionCount, SUM(totalDamage) AS totalDamage, SUM(totalHealing) AS totalHealing, SUM(totalCC) AS totalCC FROM player_session_totals WHERE sessionStart >= :startMs AND sessionStart < :endMs GROUP BY playerName ORDER BY sessionCount DESC")
  suspend fun getPlayerAttendanceStatsInRange(startMs: Long, endMs: Long): List<PlayerAttendanceStats>

  // Lifetime attendance ranking with each player's faction and spec joined in a single
  // round-trip. The faction and spec live on player_cache (which is deliberately NOT loaded
  // wholesale into memory), so the join keeps the ranking list self-sufficient.
  // When :activeOnly, only players whose average per-session contribution reaches at least
  // one of the given thresholds are returned — filters out members who attended but
  // never engaged (no damage, no heals, no CC).
  @Query("SELECT ps.playerName AS playerName, COUNT(DISTINCT ps.sessionStart) AS sessionCount, SUM(ps.totalDamage) AS totalDamage, SUM(ps.totalHealing) AS totalHealing, SUM(ps.totalCC) AS totalCC, COALESCE(MAX(pc.lastKnownFaction), '') AS lastKnownFaction, COALESCE(MAX(pc.lastKnownSpec), '') AS lastKnownSpec FROM player_session_totals ps LEFT JOIN player_cache pc ON pc.playerName = ps.playerName GROUP BY ps.playerName HAVING (:activeOnly = 0 OR SUM(ps.totalDamage) / COUNT(DISTINCT ps.sessionStart) >= :minDamage OR SUM(ps.totalHealing) / COUNT(DISTINCT ps.sessionStart) >= :minHeals OR SUM(ps.totalCC) / COUNT(DISTINCT ps.sessionStart) >= :minCC) ORDER BY sessionCount DESC")
  suspend fun getPlayerLifetimeAttendanceStats(activeOnly: Boolean, minDamage: Long, minHeals: Long, minCC: Int): List<PlayerAttendanceRank>

  // Total distinct sessions ever recorded (denominator for attendance rankings)
  @Query("SELECT COUNT(DISTINCT sessionStart) FROM player_session_totals")
  suspend fun getDistinctSessionCount(): Int
}

data class PlayerAttendanceStats(
  val playerName: String,
  val sessionCount: Int,
  val totalDamage: Long = 0L,
  val totalHealing: Long = 0L,
  val totalCC: Int = 0
)

// PlayerAttendanceStats + the faction and spec from player_cache, for ranked displays
data class PlayerAttendanceRank(
  val playerName: String,
  val sessionCount: Int,
  val totalDamage: Long = 0L,
  val totalHealing: Long = 0L,
  val totalCC: Int = 0,
  val lastKnownFaction: String = "",
  val lastKnownSpec: String = ""
)

data class SessionSummary(
  val sessionStart: Long,
  val sessionEnd: Long,
  val sessionType: String = "",
  val sessionTitle: String = "",
  val playerCount: Int = 0
)

@Dao
interface PocketDao {
  @Query("SELECT * FROM pocket_entries ORDER BY createdAt DESC LIMIT :limit OFFSET :offset")
  suspend fun getEntries(limit: Int, offset: Int): List<PocketEntryEntity>

  @Query("SELECT * FROM pocket_entries WHERE id = :id")
  suspend fun getEntry(id: String): PocketEntryEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertEntry(entry: PocketEntryEntity)

  @Query("DELETE FROM pocket_entries WHERE id = :id")
  suspend fun deleteEntry(id: String)

  @Query("SELECT * FROM pocket_tags WHERE entryId = :entryId ORDER BY tag COLLATE NOCASE")
  suspend fun getTags(entryId: String): List<PocketTagEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTags(tags: List<PocketTagEntity>)

  @Query("DELETE FROM pocket_tags WHERE entryId = :entryId")
  suspend fun deleteTags(entryId: String)

  @Query("SELECT * FROM pocket_tags WHERE normalizedTag LIKE :query ORDER BY tag COLLATE NOCASE")
  suspend fun findTags(query: String): List<PocketTagEntity>

  @Query("SELECT * FROM pocket_attachments WHERE entryId = :entryId ORDER BY createdAt ASC")
  suspend fun getAttachments(entryId: String): List<PocketAttachmentEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAttachment(attachment: PocketAttachmentEntity)

  @Query("DELETE FROM pocket_attachments WHERE id = :id")
  suspend fun deleteAttachment(id: String)

  @Query("DELETE FROM pocket_attachments WHERE entryId = :entryId")
  suspend fun deleteAttachments(entryId: String)

  @Query("""
    SELECT e.* FROM pocket_entries e
    INNER JOIN pocket_tags t ON e.id = t.entryId
    WHERE t.normalizedTag = :normalizedTag
    ORDER BY e.createdAt DESC
    LIMIT :limit
  """)
  suspend fun getEntriesByTag(normalizedTag: String, limit: Int): List<PocketEntryEntity>
}
