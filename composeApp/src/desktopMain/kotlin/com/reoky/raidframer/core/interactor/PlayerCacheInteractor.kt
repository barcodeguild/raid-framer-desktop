@file:OptIn(kotlinx.coroutines.FlowPreview::class)

package com.reoky.raidframer.core.interactor

import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshotFlow
import com.reoky.raidframer.AppState
import com.reoky.raidframer.core.calc.ArrangementMode
import com.reoky.raidframer.core.calc.RaidOrganizer
import com.reoky.raidframer.core.config.RFConfig
import com.reoky.raidframer.core.database.*
import com.reoky.raidframer.core.definitions.SkillTreeType
import com.reoky.raidframer.core.definitions.isBlacklistedPlayerName
import com.reoky.raidframer.core.definitions.SpecType
import com.reoky.raidframer.core.definitions.findSkillTreeForSpell
import com.reoky.raidframer.core.definitions.petSkillWhitelist
import com.reoky.raidframer.core.helpers.createCacheObject
import com.reoky.raidframer.core.helpers.guessPlayerRole
import com.reoky.raidframer.core.model.*
import com.reoky.raidframer.core.seedtable.SeedTableEntry
import com.reoky.raidframer.core.seedtable.SeedTableInteractor
import com.reoky.raidframer.core.serialization.Party
import com.reoky.raidframer.core.serialization.RaidFramePayload
import com.reoky.raidframer.core.serialization.TargetUpdatedPayload
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jetbrains.compose.resources.StringResource

/**
 * True when a roster frame carries a buff scan we can actually trust.
 *
 * The Lua addon only transmits buffs whose ID is on `INTERESTING_BUFF_IDS`, so a player it *did*
 * inspect arrives with an empty `buffs` list whenever none of their buffs are whitelisted. A
 * positive [RaidFramePayload.buffCount] is the addon's signal that `UnitBuffCount` answered, i.e.
 * the scan returned data for that unit (the same signal the loot-buff tracking uses). An empty
 * list with no buff count is an out-of-range / failed read and must stay "not scannable".
 */
internal fun RaidFramePayload.hasConfirmedBuffScan(): Boolean =
  buffs.isNotEmpty() || buffCount > 0

/**
 * Keeps a cache of players and NPCs seen in the log. When a player is first detected their player card is loaded
 * from the database (if it exists) or created new (if it doesn't). Cards are held in memory, and continually written
 * back to the database for persistence. This allows the app to remember that a player is real vs an NPC across sessions,
 * instead of having to re-discover players every time the app is launched. (Which reduces accuracy of PvP vs PvE damage stats.)
 * We have to do this to accurately keep track of damage totals and raid status over time.
 */
object PlayerCacheInteractor : Interactor() {

  const val TAG = "PlayerCacheInteractor"

  // Rider spell IDs for breath/rocket counters
  private val DRAGON_BREATH_RIDER_SPELL_IDS = setOf(38418, 38699, 38701) // Red, Green, Black
  private const val DRAKE_BREATH_RIDER_SPELL_ID = 35787 // Thunderbreath (Rider)
  private const val GUIDED_MISSILES_RIDER_SPELL_ID = 46058

  // Damage spell IDs that result from dragon breath (used for damage attribution)
  private val DRAGON_BREATH_DAMAGE_SPELL_IDS = setOf(22608, 22609, 22618) // Clinging Flame x2, Clinging Flame Explosion

  // Damage spell IDs that result from drake breath
  private val DRAKE_BREATH_DAMAGE_SPELL_IDS = setOf(35786, 21015) // Thunderbreath, Thunderbreath Aftershock

  // Damage spell IDs that result from guided missiles
  private val GUIDED_MISSILES_DAMAGE_SPELL_IDS = setOf(46055) // Guided Missiles (non-rider damage)

  // Statue buff IDs used to detect player faction from raid roster buff scans.
  // These are the allied statue buffs that indicate a player's true faction, even in cross-faction instances.
  private val HARANYA_STATUE_BUFF_IDS = setOf(30767, 30764, 9002338, 9002337, 30773, 30772)
  private val NUIA_STATUE_BUFF_IDS = setOf(30766, 9002340, 30760, 9002339, 30770, 30771)
  private val PIRATE_STATUE_BUFF_IDS = setOf(30768, 30765, 9002342, 9002341)

  private val raids = mutableStateMapOf<Int, List<Party>>()
  private val raidAttendance = mutableStateMapOf<Int, MutableSet<String>>()
  private val raidDepartures = mutableStateMapOf<Int, MutableSet<String>>()
  private val raidBuffHistory = mutableMapOf<String, RaidBuffSnapshot>()

  /** Full timeline of buff snapshots per player for the Buff History graph. */
  private val raidBuffTimeline = mutableMapOf<String, MutableList<RaidBuffSnapshot>>()
  private const val RAID_BUFF_HISTORY_RETENTION_MS = 6L * 60L * 60L * 1000L
  private var lastRaidBuffHistoryCleanupAt = 0L

  /** Roster snapshots per raid id, only appended when membership actually changes. */
  private val raidRosterTimeline = mutableMapOf<Int, MutableList<RaidRosterFrame>>()
  private var lastNonEmptyRosterAt = System.currentTimeMillis()

  /** How long both raids must stay empty before recorded buff history is dropped. */
  private const val EMPTY_ROSTER_CLEAR_DELAY_MS = 60_000L

  /** Minimum roster size for a frame to count as a real raid when detecting raid replacement. */
  private const val RAID_REPLACEMENT_MIN_MEMBERS = 5

  /** A new roster carrying under 1/denominator of the previous raid's players is a new raid. */
  private const val RAID_REPLACEMENT_CARRYOVER_DENOM = 2

  /**
   * Returns a snapshot of all recorded buff history entries for use by the Buff History tab.
   * Each entry is a single [RaidBuffSnapshot] per player (the most recent one).
   * For the history graph, we need all historical snapshots, so we expose the full map.
   */
  fun getRaidBuffHistory(): Map<String, RaidBuffSnapshot> = raidBuffHistory.toMap()

  /**
   * Returns the full timeline of buff snapshots per player for the Buff History graph.
   * Each player maps to a list of [RaidBuffSnapshot] ordered by [RaidBuffSnapshot.observedAt].
   */
  fun getRaidBuffTimeline(): Map<String, List<RaidBuffSnapshot>> =
    raidBuffTimeline.mapValues { it.value.toList() }.toMap()

  /**
   * Roster frames per raid id, newest last. The Buff History graph and snapshot cards resolve each
   * bucket's roster from this log so totals follow the raid as players join and leave instead of
   * applying the current roster to all of history.
   */
  fun getRaidRosterTimeline(): Map<Int, List<RaidRosterFrame>> =
    raidRosterTimeline.mapValues { it.value.toList() }.toMap()

  /**
   * Records the raid roster over time (only appended when membership actually changes) and drops
   * all recorded buff history once the player has been out of any raid for a sustained stretch, so
   * leaving and rejoining a raid starts from a clean slate instead of showing stale snapshots.
   * A wholesale roster swap (left one raid, joined another between scans) resets history too.
   * Must be called with the mutex held.
   */
  private fun trackRaidRoster(raidId: Int, members: List<RaidFramePayload>) {
    val now = System.currentTimeMillis()
    val names = members.mapNotNullTo(LinkedHashSet()) { it.playerName.takeIf { n -> n.isNotBlank() } }
    val log = raidRosterTimeline.getOrPut(raidId) { mutableListOf() }
    if (log.isEmpty() || log.last().playerNames != names) {
      if (names.isNotEmpty() && raidWasReplaced(log, names)) {
        if (raidId == 0) {
          // The main raid was replaced; keep the co-raid's current roster so its ongoing
          // history still resolves while the main raid starts fresh.
          val coRaidFrame = raidRosterTimeline[1]?.lastOrNull()
          clearBuffHistoryData()
          coRaidFrame?.let { raidRosterTimeline.getOrPut(1) { mutableListOf() }.add(it) }
        } else {
          // A replaced co-raid only invalidates its own recorded roster.
          raidRosterTimeline.remove(raidId)
        }
      }
      // clearBuffHistoryData detaches the log instance, so re-resolve before appending.
      raidRosterTimeline.getOrPut(raidId) { mutableListOf() }.add(RaidRosterFrame(now, names))
    }
    val anyRealPlayers = (raids[0].orEmpty() + raids[1].orEmpty()).flatten().any { it.playerName.isNotBlank() }
    if (anyRealPlayers) {
      lastNonEmptyRosterAt = now
    } else if (now - lastNonEmptyRosterAt >= EMPTY_ROSTER_CLEAR_DELAY_MS &&
      (raidBuffHistory.isNotEmpty() || raidBuffTimeline.isNotEmpty() || raidRosterTimeline.values.any { it.isNotEmpty() })
    ) {
      Log.info(TAG, "Raid roster empty for ${EMPTY_ROSTER_CLEAR_DELAY_MS / 1000}s, clearing buff history")
      clearBuffHistoryData()
    }
  }

  /**
   * True when [names] takes over a slot whose most recent real raid shares fewer than half of
   * its players — the signature of leaving one raid and joining a different one. Gradual
   * membership churn never comes close to this, and shrinking raids only ever overlap fully.
   */
  private fun raidWasReplaced(log: List<RaidRosterFrame>, names: Set<String>): Boolean {
    val previousRaid = log.lastOrNull { it.playerNames.size >= RAID_REPLACEMENT_MIN_MEMBERS }?.playerNames
      ?: return false
    val carriedOver = names.count { it in previousRaid }
    return carriedOver * RAID_REPLACEMENT_CARRYOVER_DENOM < previousRaid.size
  }

  /** Drops all recorded buff history, the buff timeline and the roster log. */
  private fun clearBuffHistoryData() {
    raidBuffHistory.clear()
    raidBuffTimeline.clear()
    raidRosterTimeline.clear()
    lastRaidBuffHistoryCleanupAt = System.currentTimeMillis()
  }

  // --- Coherence tracking (time-in-range metric) ---
  // Distances (meters) for the coherence thresholds. Distances are delivered from the recorder's
  // (user's) perspective via X2Unit:UnitDistance, so these measure how tightly the raid clusters
  // around the recorder.
  private const val COHERENCE_RENDER_DISTANCE = 120
  private const val COHERENCE_RAID_DISTANCE = 60
  private const val COHERENCE_CLUMP_DISTANCE = 15

  // A real raid (for the recording-time denominator) is 5+ players regardless of co-raid.
  private const val COHERENCE_MIN_RAID_SIZE = 5

  // Guard against the IPC delivering batched/gapped frames: only count elapsed time slices that
  // look like live updates (1–60s). Larger gaps are treated as dead air, not recording time.
  private const val COHERENCE_MAX_FRAME_DELTA_MS = 60_000L

  // Raid-adjusted recording time (ms) — the global denominator for coherence percentages.
  private val coherenceRecordingMs = mutableLongStateOf(0L)

  // Time (ms) the recorder was within render range (120m) of at least half of the raid.
  private val coherenceRecorderMs = mutableLongStateOf(0L)
  private var lastCoherenceFrameAtMs = 0L

  val coherenceRecordingMsMs: Long get() = coherenceRecordingMs.longValue
  val coherenceRecorderMsMs: Long get() = coherenceRecorderMs.longValue
  private val _raidDeparturesFlow = MutableStateFlow<Map<Int, Set<String>>>(emptyMap())
  val raidDeparturesFlow: StateFlow<Map<Int, Set<String>>> = _raidDeparturesFlow.asStateFlow()
  private val cards = mutableStateMapOf<String, PlayerCard>()
  val trackedPlayerCount: Int get() = cards.size
  private val petCards = mutableStateMapOf<String, PetCard>()

  // Life Mend caster tracking: target → caster (updated on SPELL_AURA_APPLIED/REMOVED for buff 25875)
  private val lifeMendCasterMap = mutableMapOf<String, String>()

  // Leech steal detection: source → timestamp of last Leech cast (spellId 10104)
  // Used to filter out buffs stolen via Leech that would otherwise be misattributed as Life Mend casts.
  private const val LEECH_SPELL_ID = 10104
  private const val LEECH_WINDOW_MS = 2000L
  private val recentLeechCasts = mutableMapOf<String, Long>()
  private val mutex = Mutex() // to protect critical sections during player card updates from other threads
  private var archiveJob: Job? = null
  private var preSessionCacheSnapshot: MutableMap<String, PlayerCacheEntity?> = mutableMapOf()
  private var lastMemoryCensusAt = 0L

  // Keep one sampled card-list snapshot for all derived UI pumps. This preserves
  // eager availability while avoiding one Compose snapshot collector per pump.
  private val cardSnapshots = snapshotFlow { cards.values.toList() }
    .sample(250L)
    .shareIn(scope, SharingStarted.Eagerly, replay = 1)
    .sample(250L)
    .shareIn(scope, SharingStarted.Eagerly, replay = 1)

  init {
    scope.launch { refreshOwnSessionCount() }
  }

  // The main interactor event loop
  // Takes a snapshot of values to iterate. Iterating the map directly while updates happen
  // (even with ConcurrentHashMap/MutableStateMap) can be risky with heavy logic,
  // and we want to perform calculations without holding a lock. Ok friends!?
  override suspend fun interact() {
    flushActiveBuffDurations(System.currentTimeMillis())
    val snapshot = cards.values.toList()
    val now = System.currentTimeMillis()
    if (snapshot.isNotEmpty() && now - lastMemoryCensusAt >= 300_000L) {
      val recentEvents = snapshot.sumOf {
        it.recentCastSuccessfulCastEvents.size + it.recentCastEvents.size +
            it.recentDamageEvents.size + it.recentHealEvents.size +
            it.recentBuffGainedEvents.size + it.recentBuffEndedEvents.size +
            it.recentDebuffGainedEvents.size + it.recentDebuffEndedEvents.size +
            it.recentBuffAppliedEvents.size + it.recentDebuffAppliedEvents.size
      }
      // Flat per-target adjacency maps + nested per-target/per-spell maps + dropdown spell maps.
      val adjacencyEntries = snapshot.sumOf {
        it.sessionDamageToPlayer.size + it.sessionDamageFromPlayer.size +
            it.sessionHealToPlayer.size + it.sessionHealFromPlayer.size +
            it.sessionCCToPlayer.size + it.sessionCCFromPlayer.size +
            it.sessionDebuffToPlayer.size + it.sessionBuffToPlayer.size +
            it.sessionCharmToPlayer.size + it.sessionDistressToPlayer.size +
            it.sessionSilenceToPlayer.size + it.sessionKillsToPlayer.size +
            it.sessionDamageToPlayerBySpell.values.sumOf { map -> map.size } +
            it.sessionHealToPlayerBySpell.values.sumOf { map -> map.size } +
            it.sessionCCToPlayerBySpell.values.sumOf { map -> map.size } +
            it.sessionDebuffToPlayerBySpell.values.sumOf { map -> map.size } +
            it.sessionBuffToPlayerBySpell.values.sumOf { map -> map.size } +
            it.sessionCharmToPlayerBySpell.values.sumOf { map -> map.size } +
            it.sessionDistressToPlayerBySpell.values.sumOf { map -> map.size } +
            it.sessionSilenceToPlayerBySpell.values.sumOf { map -> map.size } +
            it.sessionKillsToPlayerBySpell.values.sumOf { map -> map.size } +
            it.sessionSpellBuffMap.size + it.sessionSpellDebuffMap.size
      }
      // Per-player spell damage/heal/CC breakdown maps (never capped) + recent kill/item maps.
      val spellMapEntries = snapshot.sumOf {
        it.sessionSpellDamageMap.size + it.sessionSpellHealMap.size + it.sessionSpellCCMap.size
      }
      val killMapEntries = snapshot.sumOf {
        it.recentKills.size + it.recentKilledBys.size +
            it.recentKillsKB.size + it.recentKilledByKB.size + it.recentSkillItemUsages.size
      }
      // Pet cards also retain recent events; count them separately.
      val petEvents = petCards.values.sumOf {
        it.recentDamageEvents.size + it.recentDebuffAppliedEvents.size
      }
      // Raid buff history: per-player buff-id snapshot sets retained for the grace/retention window.
      val raidHistoryPlayers = raidBuffHistory.size
      val raidHistoryBuffIds = raidBuffHistory.values.sumOf { it.buffIds.size }
      Log.info(
        TAG,
        "Session retention status: cards=${snapshot.size} pets=${petCards.size} petEvents=$petEvents recentEvents=$recentEvents adjacencyEntries=$adjacencyEntries spellMaps=$spellMapEntries killMaps=$killMapEntries raidHistory=$raidHistoryPlayers raidHistoryBuffIds=$raidHistoryBuffIds graphPlayers=${GraphDataInteractor.getPlayerNames().size}"
      )
      lastMemoryCensusAt = now
    }
    snapshot.forEach { card ->
      val name = card.name
      if (!card.isRealPlayer && card.shouldUpgradeToPlayer()) {
        scope.launch {
          mutex.withLock {
            // Re-fetch inside lock to ensure we don't overwrite concurrent changes
            cards[name]?.let { current ->
              // Verify condition still holds
              if (!current.isRealPlayer && current.shouldUpgradeToPlayer()) {
                val upgradedCard = current.copy(
                  isRealPlayer = true,
                  cache = card.createCacheObject()
                )
                cards[name] = upgradedCard

                // Persist the fact this is a player immediately
                upgradedCard.cache?.let { cacheEntity ->
                  RFDao.playerCacheDao.insert(cacheEntity)
                  Log.debug(TAG, "Persisted player cache on auto-upgrade for ${cacheEntity.playerName}")
                }
              }
            }
          }
        }
      }

      // Early exit if still not a real player (calculations below are for specs)
      if (!card.isRealPlayer) return@forEach

      // Heavy Calculation: Spec Determination
      // Performed on the snapshot data, outside the lock.
      val threeMostRecentTrees = sequenceOf(
        card.recentCastEvents.take(128).map { it.timestamp to it.spell },
        card.recentDamageEvents.take(128).map { it.timestamp to it.spell }
      )
        .flatten()
        .mapNotNull { (ts, spell) -> findSkillTreeForSpell(spell)?.let { tree -> tree to ts } }
        .sortedByDescending { (_, ts) -> ts }
        .distinctBy { (tree, _) -> tree }
        .take(3)
        .map { (tree, _) -> tree }
        .toSet()

      if (threeMostRecentTrees.count() < 3) return@forEach

      val determinedSpec = SpecType.fromTrees(threeMostRecentTrees)

      // Update the card with the calculated spec
      scope.launch {
        mutex.withLock {
          cards[name]?.let { currentCard ->
            val updatedCard = currentCard.copy(
              currentBuild = determinedSpec.name,
              currentRole = (SpecType.fromName(determinedSpec.name)?.guessPlayerRole()?.value ?: PlayerRole.BLUE.value),
              cache = currentCard.createCacheObject(specOverride = determinedSpec.name)
            )
            cards[name] = updatedCard

            // Persist to DB
            updatedCard.cache?.let {
              //Log.debug(TAG, "Persisting updated cache for player ${it.playerName} with new spec ${it.lastKnownSpec}")
              RFDao.playerCacheDao.insert(it)
            }
          }
        }
      }
    }
    updateRaidAttendance()
    inferAndPersistFactionForRaidMembers()
  }

  /*
   * Builds parties of five from the ordered list of raid members and stores them under the raid ID.
   * Also opportunistically updates player metadata from raid roster data:
   * - Faction from statue buffs detected in buff scans (works in cross-faction instances)
   * - Class/role from raid roster characterBuild/role fields
   * - Gear score from raid roster data
   */
  suspend fun updatePlayersForRaidById(raidId: Int, members: List<RaidFramePayload>) {
    mutex.withLock {
      // An all-blank main raid is the addon's explicit "left the raid" signal: it resets its
      // roster and sends one final empty frame before going quiet, so no later frame would
      // arrive to complete the 60s empty-roster countdown. Clear everything right away.
      if (raidId == 0 && members.all { it.playerName.isBlank() }) {
        raids.clear()
        clearBuffHistoryData()
        return@withLock
      }
      raids[raidId] = members.chunked(5).take(20)
      trackRaidRoster(raidId, members)
      members.forEach { member ->
        if (member.playerName.isNotBlank()) {
          recordRaidBuffSnapshot(member)
          createCardIfNoneExists(playerName = member.playerName)
          // update Life Mend stats from buff data — route to the caster, not the target
          member.buffs.forEach { buff ->
            if (buff.buff_id == LIFE_MEND_BUFF_ID && buff.tooltip.healAmount > 0) {
              val caster = lifeMendCasterMap[member.playerName]
              if (caster != null) {
                createCardIfNoneExists(playerName = caster)
                cards[caster]?.let { casterCard ->
                  val lastAmount = casterCard.lifeMendHealAmounts.lastOrNull()
                  if (lastAmount != buff.tooltip.healAmount) {
                    cards[caster] = casterCard.updateLifeMendStats(buff.tooltip.healAmount)
                  }
                }
              }
            }
          }

          // Opportunistically update player metadata from raid roster data
          cards[member.playerName]?.let { card ->
            var updatedCard = card

            // Detect faction from statue buffs in the buff scan
            if (member.buffs.isNotEmpty()) {
              val buffIds = member.buffs.map { it.buff_id }.toSet()
              val detectedFaction = detectFactionFromStatueBuffs(buffIds)
              if (detectedFaction != null) {
                val currentFaction = Faction.fromString(card.lastKnownFaction)
                // Always update faction from statue buffs - this is the most reliable source
                // and works even in cross-faction instances
                if (currentFaction != detectedFaction) {
                  updatedCard = updatedCard.setFaction(detectedFaction, FactionStatus.FRIENDLY)
                  Log.info(TAG, "Updated faction for ${member.playerName} to $detectedFaction from statue buff scan.")
                }
              }
            }

            // Update class/role from raid roster data if available
            // Always update from fresh IPC data — players can switch classes mid-session
            if (member.characterBuild.isNotBlank() && member.characterBuild != SpecType.UNKNOWN.name) {
              val role = SpecType.fromName(member.characterBuild)?.guessPlayerRole()
              updatedCard = updatedCard.copy(
                currentBuild = member.characterBuild,
                currentRole = role?.value ?: updatedCard.currentRole
              )
            }

            // Update gear score from raid roster if available and non-zero
            if (member.gearScore > 0 && updatedCard.lastKnownGearScore == 0) {
              updatedCard = updatedCard.copy(lastKnownGearScore = member.gearScore)
            }

            // Only persist if something changed
            if (updatedCard !== card) {
              cards[member.playerName] = updatedCard
              updatedCard.cache?.let { cacheEntity ->
                RFDao.playerCacheDao.insert(cacheEntity)
              }
            }

            // Sum the loot buffs a player currently has and track the session peak. An empty
            // (out-of-range / failed) scan is intentionally ignored so we don't overwrite the
            // last known loot buff total with nothing. The total active buff count is tracked
            // separately whenever a fresh scan actually reports one.
            if (member.buffs.isNotEmpty()) {
              cards[member.playerName]?.let { c ->
                cards[member.playerName] = c.updateLootBuffStats(
                  member.buffs.map { it.buff_id }.toSet(),
                  member.buffCount
                )
              }
            } else if (member.buffCount > 0) {
              cards[member.playerName]?.let { c ->
                cards[member.playerName] = c.copy(sessionCurrentBuffCount = member.buffCount)
              }
            }
          }
        }
      }
    }
    updateRaidAttendance()
    inferAndPersistFactionForRaidMembers()
  }

  /**
   * Accumulates coherence time from a full roster snapshot (all 100 slots from a FRAMES_UPDATE).
   * Called by CompanionInteractor for each delivered roster frame.
   *
   * The elapsed wall-clock time since the last frame is treated as one time slice (approximate,
   * since IPC timing is not guaranteed). Only slices within a live-update window (1–60s) are
   * counted; larger gaps mean the watchdog/session was paused, so they are ignored. Recording
   * time (the global denominator) only accrues while a real raid (5+ players) is present.
   */
  suspend fun accumulateCoherence(payload: List<RaidFramePayload>) {
    val now = System.currentTimeMillis()
    val prev = lastCoherenceFrameAtMs
    lastCoherenceFrameAtMs = now
    if (prev <= 0L) return
    val delta = now - prev
    if (delta <= 0L || delta > COHERENCE_MAX_FRAME_DELTA_MS) return

    val members = payload.filter { it.playerName.isNotBlank() }
    val raidSize = members.map { it.playerName }.distinct().size
    if (raidSize < COHERENCE_MIN_RAID_SIZE) return

    mutex.withLock {
      coherenceRecordingMs.longValue += delta
      val inRender = members.count { it.distance >= 0 && it.distance <= COHERENCE_RENDER_DISTANCE }
      if (inRender * 2 >= raidSize) {
        coherenceRecorderMs.longValue += delta
      }
      for (member in members) {
        val d = member.distance
        if (d < 0) continue
        val card = cards[member.playerName] ?: continue
        val render = if (d <= COHERENCE_RENDER_DISTANCE) delta else 0L
        val raid = if (d <= COHERENCE_RAID_DISTANCE) delta else 0L
        val clump = if (d <= COHERENCE_CLUMP_DISTANCE) delta else 0L
        if (render > 0L || raid > 0L || clump > 0L) {
          cards[member.playerName] = card.accumulateCoherence(render, raid, clump)
        }
      }
    }
  }

  private fun recordRaidBuffSnapshot(member: RaidFramePayload) {
    val now = System.currentTimeMillis()
    val buffIds = member.buffs.map { it.buff_id }.toSet()
    // The addon filters the transmitted list down to INTERESTING_BUFF_IDS, so a player it scanned
    // can arrive with an empty list. Record that as a confirmed read with zero matching buffs
    // (see hasConfirmedBuffScan) — otherwise every player without a raid buff is skipped here and
    // stays permanently "not scannable" in the Buff History graph even though the scan succeeded.
    // A frame with no buff data at all is still an out-of-range/failed read and is not recorded:
    // an empty read is not evidence that buffs are missing.
    if (member.hasConfirmedBuffScan()) {
      val snapshot = RaidBuffSnapshot(now, buffIds, member.distance)
      raidBuffHistory[member.playerName] = snapshot
      // Also append to the timeline for the Buff History graph
      raidBuffTimeline.getOrPut(member.playerName) { mutableListOf() }.add(snapshot)
    }
    if (now - lastRaidBuffHistoryCleanupAt >= 60_000L) {
      val cutoff = now - RAID_BUFF_HISTORY_RETENTION_MS
      raidBuffHistory.entries.removeIf { it.value.observedAt < cutoff }
      raidBuffTimeline.values.forEach { list ->
        list.removeAll { it.observedAt < cutoff }
      }
      raidBuffTimeline.entries.removeAll { it.value.isEmpty() }
      raidRosterTimeline.values.forEach { frames ->
        frames.removeAll { it.observedAt < cutoff }
      }
      raidRosterTimeline.entries.removeAll { it.value.isEmpty() }
      lastRaidBuffHistoryCleanupAt = now
    }
  }

  /**
   * Detects a player's faction from their active statue buffs.
   * Returns the detected Faction or null if no statue buff is found.
   * This is used opportunistically from raid roster buff scans to learn faction
   * even in cross-faction instances where raid membership doesn't imply faction.
   */
  private fun detectFactionFromStatueBuffs(buffIds: Set<Int>): Faction? {
    if (buffIds.intersect(HARANYA_STATUE_BUFF_IDS).isNotEmpty()) return Faction.HARANYA
    if (buffIds.intersect(NUIA_STATUE_BUFF_IDS).isNotEmpty()) return Faction.NUIA
    if (buffIds.intersect(PIRATE_STATUE_BUFF_IDS).isNotEmpty()) return Faction.PIRATE
    return null
  }

  fun resolveRaidBuffObservation(member: RaidFramePayload, gracePeriod: RaidBuffGracePeriod): RaidBuffObservation {
    val now = System.currentTimeMillis()
    val currentIds = member.buffs.map { it.buff_id }.toSet()
    val currentTimestamp = member.buffScanTimestamp.takeIf { it > 0L }?.times(1000L)
    // Only a non-empty live scan confirms the player's buff state. Empty scans are not scannable.
    if (currentIds.isNotEmpty() && currentTimestamp != null && now - currentTimestamp <= gracePeriod.millis) {
      return RaidBuffObservation(member, RaidBuffSnapshot(currentTimestamp, currentIds, member.distance), true)
    }
    val snapshot = raidBuffHistory[member.playerName]
      ?.takeIf { now - it.observedAt <= gracePeriod.millis }
    return RaidBuffObservation(member, snapshot, false)
  }

  /*
   * Create card for a player if none exists... Upgrade from NPC to Player occurs inside the PlayerCardExtensions helpers.
   * NOTE: This method must be called within a mutex.withLock block as it is not thread-safe on its own.
   */
  private fun createCardIfNoneExists(cid: String? = null, playerName: String) {
    if (isBlacklistedPlayerName(playerName)) return
    if (!cards.containsKey(playerName)) {
      var cached = runBlocking {
        RFDao.playerCacheDao.getPlayerCacheFor(playerName)
      }

      val seedEntry = SeedTableInteractor.lookupPlayer(playerName)
      if (seedEntry != null && cached != null) {
        if (SeedTableInteractor.shouldUpdateFromSeedTable(cached.lastSeen, seedEntry)) {
          cached = mergeFromSeedTable(cached, seedEntry)
          Log.info(TAG, "Updated cache for $playerName from seed table (newer data)")
        } else {
          cached = mergeMissingFromSeedTable(cached, seedEntry)
          Log.info(TAG, "Merged missing fields for $playerName from seed table")
        }
      } else if (seedEntry != null && cached == null) {
        cached = PlayerCacheEntity(
          playerName = playerName,
          identity = PlayerCacheIdentity(
            lastSeen = seedEntry.lastSeen,
            lastKnownSpec = seedEntry.lastKnownSpec,
            lastKnownFaction = seedEntry.lastKnownFaction,
            lastKnownGearScore = seedEntry.gearScore,
            lastKnownGuild = seedEntry.lastKnownGuild
          )
        )
        Log.info(TAG, "Pre-populated cache for $playerName from seed table")
      }

      val previousSpec = cached?.lastKnownSpec ?: SpecType.UNKNOWN.name
      val card = PlayerCard(
        name = playerName,
        recentCids = cid?.let { listOf(it) } ?: listOf(),
        lastEvent = System.currentTimeMillis(),
        lastKnownFaction = Faction.fromString(
          cached?.lastKnownFaction ?: Faction.UNKNOWN.value
        ).value,
        lastKnownFactionStatus = FactionStatus.fromString(
          cached?.lastKnownFactionStatus ?: Faction.UNKNOWN.value
        ).value,
        lastKnownGuild = cached?.lastKnownGuild ?: "",
        lastKnownGearScore = cached?.lastKnownGearScore ?: 0,
        leaderships = cached?.leaderships ?: 0,
        isLoaded = true,
        // A cached DB row / seed-table entry only makes someone a player if their name
        // can actually be a player name. Mobs (e.g. "Crimson Army Soldier") can end up
        // with a cache row, and trusting it here would drop them straight into every
        // ranking flow, all of which filter on isRealPlayer.
        isRealPlayer = cached != null && isPlayerName(playerName),
        cache = cached,
        currentBuild = previousSpec,
        currentRole = SpecType.fromName(previousSpec)?.guessPlayerRole()?.value ?: PlayerRole.BLUE.value
      )
      cards[playerName] = card
      // Snapshot the cache at load time for abort support — captures the DB value before any session increments
      if (CombatLogInteractor.isRecording.value) {
        preSessionCacheSnapshot[playerName] = card.cache
      }
    }
  }

  /**
   * Load a player from the local database if they exist there but aren't yet
   * in the in-memory cache. This is used by the battle graph to populate
   * faction / gear-score / spec info for edge targets that haven't produced
   * any tracked event themselves.
   *
   * @return true if a card was loaded from the database, false if the player
   *         was already cached or has no database row.
   */
  suspend fun loadPlayerFromDbIfExists(playerName: String): Boolean {
    if (isBlacklistedPlayerName(playerName)) return false
    if (cards.containsKey(playerName)) return false
    val cached = RFDao.playerCacheDao.getPlayerCacheFor(playerName) ?: return false
    val previousSpec = cached.lastKnownSpec.ifBlank { SpecType.UNKNOWN.name }
    val card = PlayerCard(
      name = playerName,
      recentCids = listOf(),
      lastEvent = System.currentTimeMillis(),
      lastKnownFaction = Faction.fromString(cached.lastKnownFaction).value,
      lastKnownFactionStatus = FactionStatus.fromString(cached.lastKnownFactionStatus).value,
      lastKnownGuild = cached.lastKnownGuild,
      lastKnownGearScore = cached.lastKnownGearScore,
      leaderships = cached.leaderships,
      isLoaded = true,
      // Same guard as createCardIfNoneExists: a DB row for a mob name must not
      // promote it to a real player (it would then appear in rankings).
      isRealPlayer = isPlayerName(playerName),
      cache = cached,
      currentBuild = previousSpec,
      currentRole = SpecType.fromName(previousSpec)?.guessPlayerRole()?.value ?: PlayerRole.BLUE.value
    )
    cards[playerName] = card
    return true
  }

  private fun mergeFromSeedTable(cache: PlayerCacheEntity, seed: SeedTableEntry): PlayerCacheEntity {
    return cache.copy(
      identity = cache.identity.copy(
        lastSeen = seed.lastSeen,
        lastKnownSpec = seed.lastKnownSpec,
        lastKnownFaction = seed.lastKnownFaction,
        lastKnownGearScore = seed.gearScore,
        lastKnownGuild = seed.lastKnownGuild
      )
    )
  }

  private fun mergeMissingFromSeedTable(cache: PlayerCacheEntity, seed: SeedTableEntry): PlayerCacheEntity {
    return cache.copy(
      identity = cache.identity.copy(
        lastKnownSpec = if (cache.lastKnownSpec.isBlank()) seed.lastKnownSpec else cache.lastKnownSpec,
        lastKnownFaction = if (Faction.fromString(cache.lastKnownFaction) == Faction.UNKNOWN) seed.lastKnownFaction else cache.lastKnownFaction,
        lastKnownGearScore = if (cache.lastKnownGearScore == 0) seed.gearScore else cache.lastKnownGearScore,
        lastKnownGuild = if (cache.lastKnownGuild.isBlank()) seed.lastKnownGuild else cache.lastKnownGuild
      )
    )
  }

  /*
   * Using this to standardize pet ID keys everywhere. The owner is concatenated with the pet name because pet names can
   * be the same across different owners. This isn't a perfect solution unless the game api were to expose the NPC ID of the source
   * in addition to the target across combat events. That's ok though friends we can filter by spells to count important things like breaths
   * without needing to know. ~
   */
  fun buildPetNameKey(owner: String, petName: String, petType: String): String {
    // build 4 character hex has of pet type to append to the key to avoid collisions (some pets have really long names hence the hash)
    val petTypeHash = petType.hashCode().and(0xFFFF).toString(16).padStart(4, '0')
    return "pet_id_${owner.lowercase().replace(" ", "_")}_${petName.lowercase().replace(" ", "_")}_$petTypeHash"
  }

  /*
   * The same thing except for pets and callable from outside the interactor because pets are a special case.
   */
  fun createOrUpdatePetCard(cid: String? = null, petName: String, owner: String, petType: String) {
    val key = "$owner:$petName"
    // Registration must be visible before the next combat event is drained. The old
    // fire-and-forget update raced the accumulator and lost short pet attacks.
    runBlocking {
      mutex.withLock {
        if (!petCards.containsKey(key)) {
          petCards[key] = PetCard(
            // id is owner + pet name to ensure uniqueness
            petId = buildPetNameKey(owner, petName, petType),
            name = petName,
            owner = owner,
            recentCids = cid?.let { listOf(it) } ?: listOf(),
            lastEvent = System.currentTimeMillis(),
            petTypes = setOf(petType)
          )
        } else {
          petCards[key]?.let { card ->
            petCards[key] = card.copy(
              recentCids = cid?.let { (listOf(it) + card.recentCids).distinct().take(50) } ?: card.recentCids,
              lastEvent = System.currentTimeMillis(),
              petTypes = card.petTypes + petType
            )
            //debug print all cids for pet id
            Log.debug(TAG, "Pet ${card.petId} (${card.name}) CIDs: ${petCards[key]?.recentCids}")
          }
        }
      }
    }
    PetAccumulatorInteractor.onPetRegistered()
  }

  fun createPetCardFromWhitelistedSpell(owner: String, petName: String, petType: String = "Unknown Pet") {
    if (owner.isBlank() || petName.isBlank()) return
    createOrUpdatePetCard(petName = petName, owner = owner, petType = petType)
  }

  /**
   * Claims elapsed time for active timed buffs (currently Mist Retribution) so rankings update
   * during the buff, not only when an end event happens to arrive.
   */
  private suspend fun flushActiveBuffDurations(now: Long) {
    mutex.withLock {
      cards.keys.toList().forEach { name ->
        val card = cards[name] ?: return@forEach
        if (card.mistRetributionActiveSince > 0L) {
          cards[name] = card.accumulateMistRetributionDuration(now)
        }
      }
    }
  }

  private fun flushActiveBuffDurationsSync() {
    runBlocking { flushActiveBuffDurations(System.currentTimeMillis()) }
  }

  fun startNewSession(sessionType: String, allowPvE: Boolean) {
    // Capture snapshot synchronously so the archive step sees the in-memory session totals
    // that exist *before* we clear `cards` below. Reading `RFConfig.state.value` is a direct
    // StateFlow read (no suspend), and `cards.values.toList()` is a snapshot copy.
    val previousConfig = RFConfig.state.value
    val previousSessionStart = previousConfig.lastSessionStart
    if (previousSessionStart > 0L) flushActiveBuffDurationsSync()
    val snapshot = if (previousSessionStart > 0L) cards.values.toList() else emptyList()

    scope.launch {
      // Archive the previous session's per-player totals first so they're persisted before
      // the new session's totals overwrite the in-memory state. Skipped on first-ever launch
      // (lastSessionStart == 0) and when there's nothing in the snapshot to archive.
      if (snapshot.isNotEmpty()) {
        archiveSessionSnapshot(
          snapshot = snapshot,
          sessionStart = previousSessionStart,
          sessionType = previousConfig.lastSessionType,
          sessionTitle = previousConfig.lastSessionTitle
        )
      }

      // Snapshot all existing card caches before clearing, so abort can revert lifetime totals
      preSessionCacheSnapshot = cards.values
        .filter { it.cache != null }
        .associate { it.name to it.cache!! }
        .toMutableMap()

      RFConfig.update {
        it.copy(
          allowPVEDamage = allowPvE,
          lastSessionStart = System.currentTimeMillis(),
          lastSessionType = sessionType,
          previousSessionStart = 0L
        )
      }
      // go big or go home: better solution that resetting, just clear on start instead
      mutex.withLock {
        cards.clear()
        petCards.clear()
        raids.clear()
        lifeMendCasterMap.clear()
        recentLeechCasts.clear()
        lastCoherenceFrameAtMs = 0L
        coherenceRecordingMs.longValue = 0L
        coherenceRecorderMs.longValue = 0L
        // Buff history belongs to the session that recorded it; a new session starts clean.
        clearBuffHistoryData()
      }
      GraphDataInteractor.clearForSession()
      logSessionMemoryCensus("new session")
      CombatLogInteractor.startRecording()
      Log.info(TAG, "Started new recording session: type=$sessionType, allowPvE=$allowPvE")
    }
  }

  fun stopSession() {
    // Snapshot the in-memory session totals so they survive a hard close of the app later.
    val currentConfig = RFConfig.state.value
    val previousSessionStart = currentConfig.lastSessionStart
    CombatLogInteractor.stopRecording()
    if (previousSessionStart > 0L) flushActiveBuffDurationsSync()
    val snapshot = if (previousSessionStart > 0L) cards.values.toList() else emptyList()

    if (snapshot.isNotEmpty()) {
      archiveJob = archiveSessionSnapshot(
        snapshot = snapshot,
        sessionStart = previousSessionStart,
        sessionType = currentConfig.lastSessionType.ifBlank { "manual_stop" },
        sessionTitle = currentConfig.lastSessionTitle
      )
    }
    // Reset start marker so a subsequent startNewSession knows there's nothing in memory to archive.
    val currentSessionStart = RFConfig.state.value.lastSessionStart
    RFConfig.update { it.copy(lastSessionStart = 0L, previousSessionStart = currentSessionStart) }
    Log.info(TAG, "Recording session stopped")
  }

  /**
   * Aborts the current recording session without archiving any data.
   * Restores pre-session lifetime totals from the cache snapshot and reverts the database
   * for any card whose cache may have been persisted mid-session (auto-upgrade, spec determination, etc).
   * Cards created during the session (not in the snapshot) are simply discarded.
   */
  fun abortSession() {
    val currentConfig = RFConfig.state.value
    if (currentConfig.lastSessionStart <= 0L) return

    CombatLogInteractor.stopRecording(abort = true)

    scope.launch {
      mutex.withLock {
        cards.forEach { (name, card) ->
          preSessionCacheSnapshot[name]?.let { preSessionCache ->
            cards[name] = card.copy(cache = preSessionCache)
            RFDao.playerCacheDao.insert(preSessionCache)
          }
        }
        cards.clear()
        petCards.clear()
        raids.clear()
        lastCoherenceFrameAtMs = 0L
        coherenceRecordingMs.longValue = 0L
        coherenceRecorderMs.longValue = 0L
        // Aborted sessions are reverted wholesale, so their buff history goes with them.
        clearBuffHistoryData()
      }
      GraphDataInteractor.clearForSession()
      logSessionMemoryCensus("aborted session")
      preSessionCacheSnapshot = mutableMapOf()
    }

    RFConfig.update {
      it.copy(
        lastSessionStart = 0L,
        lastSessionTitle = "",
        lastSessionType = "",
        lastSessionDurationMs = 0L,
        previousSessionStart = 0L
      )
    }
    Log.info(TAG, "Recording session aborted — no data archived, lifetime totals reverted")
  }

  suspend fun awaitArchive() {
    archiveJob?.join()
  }

  private fun logSessionMemoryCensus(reason: String) {
    val snapshot = cards.values.toList()
    val recentEvents = snapshot.sumOf {
      it.recentCastSuccessfulCastEvents.size + it.recentCastEvents.size +
          it.recentDamageEvents.size + it.recentHealEvents.size +
          it.recentBuffGainedEvents.size + it.recentBuffEndedEvents.size +
          it.recentDebuffGainedEvents.size + it.recentDebuffEndedEvents.size +
          it.recentBuffAppliedEvents.size + it.recentDebuffAppliedEvents.size
    }
    val adjacencyEntries = snapshot.sumOf {
      it.sessionDamageToPlayer.size + it.sessionDamageFromPlayer.size +
          it.sessionHealToPlayer.size + it.sessionHealFromPlayer.size +
          it.sessionCCToPlayer.size + it.sessionCCFromPlayer.size +
          it.sessionDamageToPlayerBySpell.values.sumOf { map -> map.size } +
          it.sessionHealToPlayerBySpell.values.sumOf { map -> map.size } +
          it.sessionCCToPlayerBySpell.values.sumOf { map -> map.size } +
          it.sessionKillsToPlayer.size + it.sessionKillsToPlayerBySpell.values.sumOf { map -> map.size }
    }
    Log.info(
      TAG,
      "Session reset completed ($reason): cards=${snapshot.size} pets=${petCards.size} recentEvents=$recentEvents adjacencyEntries=$adjacencyEntries graphPlayers=${GraphDataInteractor.getPlayerNames().size}"
    )
  }

  /**
   * Writes one [PlayerSessionTotalsEntity] per player in [snapshot], capturing every
   * `session*` field of the in-memory [PlayerCard]. No-op when [sessionStart] is unset
   * or when the wall clock has moved backwards. Composite primary key on the entity makes
   * the insert idempotent (REPLACE on conflict).
   */
  private fun archiveSessionSnapshot(
    snapshot: List<PlayerCard>,
    sessionStart: Long,
    sessionType: String,
    sessionTitle: String
  ): Job? {
    if (sessionStart <= 0L) return null
    val sessionEnd = System.currentTimeMillis()
    if (sessionEnd <= sessionStart) return null

    return scope.launch {
      var written = 0
      snapshot.forEach { card ->
        // Only archive real players. NPC cards (e.g. raid mobs, world bosses) get
        // auto-upgraded to real players in `interact()` and would normally have a
        // session*, but skipping them here keeps the historical table scoped to the
        // entities the user actually cares about and cuts the row count meaningfully.
        if (!card.isRealPlayer) return@forEach
        if (!hasAnySessionActivity(card)) return@forEach
        val entity = PlayerSessionTotalsEntity(
          playerName = card.name,
          sessionStart = sessionStart,
          sessionEnd = sessionEnd,
          sessionType = sessionType,
          sessionTitle = sessionTitle,
          totalDamage = card.sessionDamageTotal,
          totalHealing = card.sessionHealTotal,
          totalCC = card.sessionCCTotal,
          totalBuffs = card.sessionBuffTotal,
          totalDebuffs = card.sessionDebuffTotal,
          totalCharms = card.sessionCharmTotal,
          totalSongs = card.sessionSongsTotal,
          totalDistresses = card.sessionDistressTotal,
          totalSilences = card.sessionSilenceTotal,
          totalGliderUses = card.sessionGliderTotal,
          totalItemSkills = card.sessionItemSkillTotal,
          totalPotions = card.sessionPotionTotal,
          totalKills = card.sessionKillTotal,
          totalKillsKB = card.sessionKillTotalKB,
          totalDeaths = card.sessionDeathTotal,
          totalDamageTaken = card.sessionDamageTakenTotal,
          totalHealsReceived = card.sessionHealsReceivedTotal,
          totalOdeHeals = card.sessionOdeHealsTotal,
          totalTigerStrikes = card.sessionTigerStrikeTotal,
          totalFreezes = card.sessionFreezeTotal,
          totalTrips = card.sessionTripsTotal,
          totalBubbles = card.sessionBubblesTotal,
          totalBracings = card.sessionBracingsTotal,
          totalShieldStrip = card.sessionShieldStripTotal,
          totalWeaponDisables = card.sessionWeaponDisablesTotal,
          totalPotionDisables = card.sessionPotionDisablesTotal,
          totalBdGlider = card.sessionBdGliderTotal,
          totalCrystalWings = card.sessionCrystalWingsTotal,
          totalGliderDisables = card.sessionGliderDisablesTotal,
          totalProvoked = card.sessionProvokedTotal,
          totalDefiance = card.sessionDefianceTotal,
          totalGardenDefiance = card.sessionGardenDefianceTotal,
          totalPurges = card.sessionPurgeTotal,
          totalSacDances = card.sessionSacDanceTotal,
          totalDeepTranquility = card.sessionDeepTranquilityTotal,
          totalDeependDebuff = card.sessionDeependDebuffTotal,
          totalDissonanceQuake = card.sessionDissonanceQuakeTotal,
          totalCriticalDiscordAoE = card.sessionCriticalDiscordAoETotal,
          totalShackle = card.sessionShackleTotal,
          totalDissonanceNonAoE = card.sessionDissonanceNonAoETotal,
          totalCriticalDiscordNonAoE = card.sessionCriticalDiscordNonAoETotal,
          totalBattleHymn = card.sessionBattleHymnTotal,
          totalBanishment = card.sessionBanishmentTotal,
          totalBackdraftDamage = card.sessionBackdraftDamage,
          totalMistRetributionCasts = card.sessionMistRetributionCasts,
          totalMistRetributionMs = card.sessionMistRetributionMs,
          totalEnervated = card.sessionEnervatedTotal,
          totalEnervatedGale = card.sessionEnervatedGaleTotal,
          totalEnervatedLightning = card.sessionEnervatedLightningTotal,
          totalStillnessCleanses = card.sessionStillnessCleanses,
          totalStillnessDispels = card.sessionStillnessDispels,
          totalStillnessCharmsCleansed = card.sessionStillnessCharmsCleansed,
          totalStillnessMostAffectedEnemies = card.sessionStillnessMostAffectedEnemies,
          totalStillnessAverageAffectedEnemies = card.sessionStillnessAverageAffectedEnemies,
          totalStillnessLeastAffectedEnemies = card.sessionStillnessLeastAffectedEnemies,
          totalDamageTowardsKillsMD = card.sessionDamageTowardsKillsMD,
          totalDamageTowardsKillsKB = card.sessionDamageTowardsKillsKB,
          totalSacDanceLivesSaved = card.sessionSacDanceLivesSaved,
          totalThrowDagger = card.sessionThrowDaggerTotal,
          totalStuns = card.sessionStunsTotal,
          totalStaggers = card.sessionStaggersTotal,
          totalPetrification = card.sessionPetrificationTotal,
          totalAbsorbLifeforce = card.sessionAbsorbLifeforceTotal,
          totalCorrosiveBarrage = card.sessionCorrosiveBarrageTotal,
          totalBlindedByCrows = card.sessionBlindedByCrowsTotal,
          totalMistSunder = card.sessionMistSunderTotal,
          totalRegularSunder = card.sessionRegularSunderTotal,
          totalImpaleImmunity = card.sessionImpaleImmunityTotal,
          totalProtectiveWings = card.sessionProtectiveWingsTotal,
          totalCourageousAction = card.sessionCourageousActionTotal,
          totalManaBarrier = card.sessionManaBarrierTotal,
          totalRevive = card.sessionReviveTotal,
          totalBlocks = card.sessionBlockTotal,
          totalParries = card.sessionParryTotal,
          totalEvades = card.sessionEvadeTotal,
          totalImmunes = card.sessionImmuneTotal,
          totalMisses = card.sessionMissTotal,
          totalAbsorbs = card.sessionAbsorbTotal,
          totalBlockMitigated = card.sessionBlockMitigated,
          totalParryMitigated = card.sessionParryMitigated,
          totalCritDamageCount = card.sessionCritDamageCount,
          totalCritHealCount = card.sessionCritHealCount,
          totalDamageEventCount = card.sessionDamageEventCount,
          totalHealEventCount = card.sessionHealEventCount,
          totalMaxHitDamage = card.sessionMaxHitDamage,
          totalMaxHitDamageSpell = card.sessionMaxHitDamageSpell,
          totalDamageHitCount = card.sessionDamageHitCount,
          totalMaxHitHeal = card.sessionMaxHitHeal,
          totalMaxHitHealSpell = card.sessionMaxHitHealSpell,
          totalHealHitCount = card.sessionHealHitCount
        )
        RFDao.playerSessionDao.insert(entity)
        written++
      }
      Log.info(
        TAG,
        "Archived session totals for $written/${snapshot.size} player(s) (session $sessionStart → $sessionEnd)"
      )
      refreshOwnSessionCount()
    }
  }

  // Skip the row entirely if a player had zero activity in the session — keeps the historical
  // table from filling up with empty rows for every NPC that was briefly upgraded then ignored.
  private fun hasAnySessionActivity(card: PlayerCard): Boolean {
    return card.sessionDamageTotal != 0L ||
        card.sessionHealTotal != 0L ||
        card.sessionCCTotal != 0 ||
        card.sessionBuffTotal != 0 ||
        card.sessionDebuffTotal != 0 ||
        card.sessionCharmTotal != 0 ||
        card.sessionSongsTotal != 0 ||
        card.sessionDistressTotal != 0 ||
        card.sessionSilenceTotal != 0 ||
        card.sessionGliderTotal != 0 ||
        card.sessionItemSkillTotal != 0 ||
        card.sessionPotionTotal != 0 ||
        card.sessionKillTotal != 0 ||
        card.sessionKillTotalKB != 0 ||
        card.sessionDeathTotal != 0 ||
        card.sessionDamageTakenTotal != 0 ||
        card.sessionHealsReceivedTotal != 0 ||
        card.sessionOdeHealsTotal != 0L ||
        card.sessionTigerStrikeTotal != 0 ||
        card.sessionFreezeTotal != 0 ||
        card.sessionTripsTotal != 0 ||
        card.sessionBubblesTotal != 0 ||
        card.sessionBracingsTotal != 0 ||
        card.sessionShieldStripTotal != 0 ||
        card.sessionWeaponDisablesTotal != 0 ||
        card.sessionPotionDisablesTotal != 0 ||
        card.sessionBdGliderTotal != 0 ||
        card.sessionCrystalWingsTotal != 0 ||
        card.sessionGliderDisablesTotal != 0 ||
        card.sessionProvokedTotal != 0
        || card.sessionDefianceTotal != 0
        || card.sessionGardenDefianceTotal != 0
        || card.sessionPurgeTotal != 0
        || card.sessionSacDanceTotal != 0
        || card.sessionDeepTranquilityTotal != 0
        || card.sessionDeependDebuffTotal != 0
        || card.sessionThrowDaggerTotal != 0
        || card.sessionStunsTotal != 0
        || card.sessionStaggersTotal != 0
        || card.sessionPetrificationTotal != 0
        || card.sessionAbsorbLifeforceTotal != 0
        || card.sessionCorrosiveBarrageTotal != 0
        || card.sessionBlindedByCrowsTotal != 0
        || card.sessionMistSunderTotal != 0
        || card.sessionRegularSunderTotal != 0
        || card.sessionImpaleImmunityTotal != 0
        || card.sessionProtectiveWingsTotal != 0
        || card.sessionCourageousActionTotal != 0
        || card.sessionManaBarrierTotal != 0
        || card.sessionReviveTotal != 0
        || card.sessionBlockTotal != 0
        || card.sessionParryTotal != 0
        || card.sessionEvadeTotal != 0
        || card.sessionImmuneTotal != 0
        || card.sessionMissTotal != 0
        || card.sessionAbsorbTotal != 0L
        || card.sessionDissonanceQuakeTotal != 0
        || card.sessionCriticalDiscordAoETotal != 0
        || card.sessionShackleTotal != 0
        || card.sessionDissonanceNonAoETotal != 0
        || card.sessionCriticalDiscordNonAoETotal != 0
        || card.sessionBattleHymnTotal != 0
        || card.sessionBanishmentTotal != 0
        || card.sessionBackdraftDamage != 0L
        || card.sessionMistRetributionCasts != 0
        || card.sessionMistRetributionMs != 0L
        || card.sessionEnervatedTotal != 0
        || card.sessionEnervatedGaleTotal != 0
        || card.sessionEnervatedLightningTotal != 0
        || card.sessionStillnessCleanses != 0
        || card.sessionStillnessDispels != 0
        || card.sessionStillnessCharmsCleansed != 0
        || card.sessionStillnessMostAffectedEnemies != 0
        || card.sessionDamageTowardsKillsMD != 0L
        || card.sessionDamageTowardsKillsKB != 0L
        || card.sessionSacDanceLivesSaved != 0
        || card.sessionCritDamageCount != 0
        || card.sessionCritHealCount != 0
        || card.sessionMaxHitDamage != 0
        || card.sessionMaxHitHeal != 0
  }

  /**
   * Fetches the [limit] most recently archived sessions for [playerName] (newest first by
   * `sessionEnd`) and returns a single aggregated [PlayerSessionTotalsEntity] whose fields are
   * the sum of all returned sessions. Returns null when no historical sessions exist.
   * Pass `null` for [limit] to aggregate every archived session for the player.
   */
  suspend fun getHistoricalTotalsForPlayer(
    playerName: String,
    limit: Int? = null
  ): PlayerSessionTotalsEntity? {
    val sessions = if (limit != null) {
      RFDao.playerSessionDao.getRecentSessionsForPlayer(playerName, limit)
    } else {
      RFDao.playerSessionDao.getSessionsForPlayer(playerName)
    }
    if (sessions.isEmpty()) return null
    return PlayerSessionTotalsEntity(
      playerName = playerName,
      sessionStart = sessions.minOf { it.sessionStart },
      sessionEnd = sessions.maxOf { it.sessionEnd },
      sessionType = sessions.first().sessionType,
      sessionTitle = "${sessions.size} sessions",
      totalDamage = sessions.sumOf { it.totalDamage },
      totalHealing = sessions.sumOf { it.totalHealing },
      totalCC = sessions.sumOf { it.totalCC },
      totalBuffs = sessions.sumOf { it.totalBuffs },
      totalDebuffs = sessions.sumOf { it.totalDebuffs },
      totalCharms = sessions.sumOf { it.totalCharms },
      totalSongs = sessions.sumOf { it.totalSongs },
      totalDistresses = sessions.sumOf { it.totalDistresses },
      totalSilences = sessions.sumOf { it.totalSilences },
      totalGliderUses = sessions.sumOf { it.totalGliderUses },
      totalItemSkills = sessions.sumOf { it.totalItemSkills },
      totalPotions = sessions.sumOf { it.totalPotions },
      totalKills = sessions.sumOf { it.totalKills },
      totalKillsKB = sessions.sumOf { it.totalKillsKB },
      totalDeaths = sessions.sumOf { it.totalDeaths },
      totalDamageTaken = sessions.sumOf { it.totalDamageTaken },
      totalHealsReceived = sessions.sumOf { it.totalHealsReceived },
      totalOdeHeals = sessions.sumOf { it.totalOdeHeals },
      totalTigerStrikes = sessions.sumOf { it.totalTigerStrikes },
      totalFreezes = sessions.sumOf { it.totalFreezes },
      totalTrips = sessions.sumOf { it.totalTrips },
      totalBubbles = sessions.sumOf { it.totalBubbles },
      totalBracings = sessions.sumOf { it.totalBracings },
      totalShieldStrip = sessions.sumOf { it.totalShieldStrip },
      totalWeaponDisables = sessions.sumOf { it.totalWeaponDisables },
      totalPotionDisables = sessions.sumOf { it.totalPotionDisables },
      totalBdGlider = sessions.sumOf { it.totalBdGlider },
      totalCrystalWings = sessions.sumOf { it.totalCrystalWings },
      totalGliderDisables = sessions.sumOf { it.totalGliderDisables },
      totalProvoked = sessions.sumOf { it.totalProvoked },
      totalDefiance = sessions.sumOf { it.totalDefiance },
      totalGardenDefiance = sessions.sumOf { it.totalGardenDefiance },
      totalPurges = sessions.sumOf { it.totalPurges },
      totalSacDances = sessions.sumOf { it.totalSacDances },
      totalDeepTranquility = sessions.sumOf { it.totalDeepTranquility },
      totalDeependDebuff = sessions.sumOf { it.totalDeependDebuff },
      totalThrowDagger = sessions.sumOf { it.totalThrowDagger },
      totalStuns = sessions.sumOf { it.totalStuns },
      totalStaggers = sessions.sumOf { it.totalStaggers },
      totalPetrification = sessions.sumOf { it.totalPetrification },
      totalAbsorbLifeforce = sessions.sumOf { it.totalAbsorbLifeforce },
      totalCorrosiveBarrage = sessions.sumOf { it.totalCorrosiveBarrage },
      totalBlindedByCrows = sessions.sumOf { it.totalBlindedByCrows },
      totalMistSunder = sessions.sumOf { it.totalMistSunder },
      totalRegularSunder = sessions.sumOf { it.totalRegularSunder },
      totalImpaleImmunity = sessions.sumOf { it.totalImpaleImmunity },
      totalProtectiveWings = sessions.sumOf { it.totalProtectiveWings },
      totalCourageousAction = sessions.sumOf { it.totalCourageousAction },
      totalManaBarrier = sessions.sumOf { it.totalManaBarrier },
      totalRevive = sessions.sumOf { it.totalRevive },
      totalBlocks = sessions.sumOf { it.totalBlocks },
      totalParries = sessions.sumOf { it.totalParries },
      totalEvades = sessions.sumOf { it.totalEvades },
      totalImmunes = sessions.sumOf { it.totalImmunes },
      totalMisses = sessions.sumOf { it.totalMisses },
      totalAbsorbs = sessions.sumOf { it.totalAbsorbs },
      totalBlockMitigated = sessions.sumOf { it.totalBlockMitigated },
      totalParryMitigated = sessions.sumOf { it.totalParryMitigated },
      // Hit quality session totals
      totalCritDamageCount = sessions.sumOf { it.totalCritDamageCount },
      totalCritHealCount = sessions.sumOf { it.totalCritHealCount },
      totalDamageEventCount = sessions.sumOf { it.totalDamageEventCount },
      totalHealEventCount = sessions.sumOf { it.totalHealEventCount },
      totalMaxHitDamage = sessions.maxOf { it.totalMaxHitDamage },
      totalMaxHitDamageSpell = sessions.firstOrNull { it.totalMaxHitDamageSpell.isNotBlank() }?.totalMaxHitDamageSpell
        ?: "",
      totalDamageHitCount = sessions.sumOf { it.totalDamageHitCount },
      totalMaxHitHeal = sessions.maxOf { it.totalMaxHitHeal },
      totalMaxHitHealSpell = sessions.firstOrNull { it.totalMaxHitHealSpell.isNotBlank() }?.totalMaxHitHealSpell ?: "",
      totalHealHitCount = sessions.sumOf { it.totalHealHitCount },
      // Songcraft triplet tracking
      totalDissonanceQuake = sessions.sumOf { it.totalDissonanceQuake },
      totalCriticalDiscordAoE = sessions.sumOf { it.totalCriticalDiscordAoE },
      totalShackle = sessions.sumOf { it.totalShackle },
      totalDissonanceNonAoE = sessions.sumOf { it.totalDissonanceNonAoE },
      totalCriticalDiscordNonAoE = sessions.sumOf { it.totalCriticalDiscordNonAoE },
      totalBattleHymn = sessions.sumOf { it.totalBattleHymn },
      totalBanishment = sessions.sumOf { it.totalBanishment },
      totalBackdraftDamage = sessions.sumOf { it.totalBackdraftDamage },
      totalMistRetributionCasts = sessions.sumOf { it.totalMistRetributionCasts },
      totalMistRetributionMs = sessions.sumOf { it.totalMistRetributionMs },
      totalEnervated = sessions.sumOf { it.totalEnervated },
      totalEnervatedGale = sessions.sumOf { it.totalEnervatedGale },
      totalEnervatedLightning = sessions.sumOf { it.totalEnervatedLightning },
      // Stillness session totals
      totalStillnessCleanses = sessions.sumOf { it.totalStillnessCleanses },
      totalStillnessDispels = sessions.sumOf { it.totalStillnessDispels },
      totalStillnessCharmsCleansed = sessions.sumOf { it.totalStillnessCharmsCleansed },
      totalStillnessMostAffectedEnemies = sessions.maxOf { it.totalStillnessMostAffectedEnemies },
      totalStillnessAverageAffectedEnemies = (sessions.sumOf { it.totalStillnessAverageAffectedEnemies } / sessions.size),
      totalStillnessLeastAffectedEnemies = sessions.minOf { it.totalStillnessLeastAffectedEnemies },
      // Kill damage session totals
      totalDamageTowardsKillsMD = sessions.sumOf { it.totalDamageTowardsKillsMD },
      totalDamageTowardsKillsKB = sessions.sumOf { it.totalDamageTowardsKillsKB },
      // Sacred Dance placeholder
      totalSacDanceLivesSaved = sessions.sumOf { it.totalSacDanceLivesSaved }
    )
  }

  // filter pve damage by checking if the target is a real player
  fun isRealPlayer(playerName: String): Boolean {
    return cards.values.any { it.isRealPlayer && it.name == playerName }
  }

  fun getCard(name: String): PlayerCard? {
    return cards[name]
  }

  /**
   * Reverse-lookup: given a CID, find the player name whose card contains that CID.
   * CIDs are ephemeral identifiers assigned per login session; this finds the player
   * who most recently used the given CID.
   */
  fun getPlayerNameByCid(cid: String): String? {
    return cards.values.find { cid in it.recentCids }?.name
  }

  // gets a list of player cards matching a filter predicate
  fun getGroupCards(filter: (PlayerCard) -> Boolean): List<PlayerCard> {
    return cards.values.filter(filter)
  }

  /**
   * Infers faction for real players in the same raid who have unknown faction.
   * Only infers when all known-faction members agree on the same faction.
   * In cross-faction instances where multiple factions are present, no inference is made
   * to avoid incorrectly assigning faction.
   */
  private suspend fun inferAndPersistFactionForRaidMembers() {
    mutex.withLock {
      raids.forEach { (raidId, parties) ->
        val raidMemberNames = parties.flatten().map { it.playerName }.toSet()
        val raidCards = cards.values.filter { it.name in raidMemberNames && it.isRealPlayer }

        // Collect all known factions in this raid
        val knownFactions = raidCards.mapNotNull { card ->
          val f = Faction.fromString(card.lastKnownFaction)
          if (f != Faction.UNKNOWN) f else null
        }.toSet()

        // Only infer if all known factions agree (single faction) or if no factions are known
        // In cross-faction instances with multiple known factions, don't infer
        val inferredFaction = when {
          knownFactions.size == 1 -> knownFactions.single()
          knownFactions.isEmpty() -> return@forEach // No known faction to infer from
          else -> return@forEach // Mixed factions - can't safely infer
        }

        // Find the faction status from any known-faction card
        val inferredStatus = raidCards.find { Faction.fromString(it.lastKnownFaction) == inferredFaction }
          ?.let { FactionStatus.fromString(it.lastKnownFactionStatus) }
          ?: FactionStatus.FRIENDLY

        raidCards.forEach { card ->
          if (Faction.fromString(card.lastKnownFaction) == Faction.UNKNOWN) {
            val updatedCard = card.setFaction(inferredFaction, inferredStatus)
            cards[card.name] = updatedCard
            updatedCard.cache?.let { cacheEntity ->
              RFDao.playerCacheDao.insert(cacheEntity)
            }
            Log.info(TAG, "Inferred faction for ${card.name}: $inferredFaction / $inferredStatus (from raid $raidId)")
          }
        }
      }
    }
  }

  /**
   * Tracks attendance by detecting players who joined or left raids.
   * Players who were in a raid but are no longer present are moved to departures.
   */
  private suspend fun updateRaidAttendance() {
    mutex.withLock {
      raids.forEach { (raidId, parties) ->
        val currentMembers = parties.flatten().map { it.playerName }.toSet()

        // Initialize attendance set if needed
        if (!raidAttendance.containsKey(raidId)) {
          raidAttendance[raidId] = mutableSetOf()
        }
        if (!raidDepartures.containsKey(raidId)) {
          raidDepartures[raidId] = mutableSetOf()
        }

        // Add all current members to attendance (set prevents duplicates)
        raidAttendance[raidId]?.addAll(currentMembers)

        // Find members who left (were in attendance but not currently in raid)
        val leftMembers = raidAttendance[raidId]?.filter { it !in currentMembers } ?: emptyList()
        raidDepartures[raidId]?.addAll(leftMembers)
      }
      // Emit an immutable snapshot so observers can react to changes
      _raidDeparturesFlow.value = raidDepartures.mapValues { it.value.toSet() }
    }
  }

  /**
   * Updates a player's leadership status and persists the change.
   */
  fun updatePlayerLeadershipFor(playerName: String, newLeadership: Int) {
    scope.launch {
      mutex.withLock {
        createCardIfNoneExists(playerName = playerName)
        cards[playerName]?.let { card ->
          val updatedCard = card.updatePlayerLeadership(newLeadership)
          cards[playerName] = updatedCard

          // Persist to DB
          updatedCard.cache?.let {
            RFDao.playerCacheDao.insert(it)
          }
        }
      }
    }
  }

  /**
   * Removes a player's cached card and persisted cache entry.
   */
  fun deletePlayerFromCache(playerName: String) {
    scope.launch {
      mutex.withLock {
        cards.remove(playerName)
        preSessionCacheSnapshot.remove(playerName)
        RFDao.playerCacheDao.deletePlayerCache(playerName)
      }
    }
  }

  /**
   * Manually assigns a player to a faction and persists the change.
   */
  fun updatePlayerFactionFor(playerName: String, faction: Faction) {
    scope.launch {
      mutex.withLock {
        createCardIfNoneExists(playerName = playerName)
        cards[playerName]?.let { card ->
          val updatedCard = card.setFaction(faction, FactionStatus.FRIENDLY)
          cards[playerName] = updatedCard

          // Persist to DB
          updatedCard.cache?.let {
            RFDao.playerCacheDao.insert(it)
          }
        }
      }
    }
  }

  /**
   * Helps upgrade an NPC card to a real player card immediately based on metadata from the game proving it's a player.
   * Also persists the updated cache to the database right away. (which we didn't use to do and records got lost eek!)
   *
   * @param cid The player's current CID (ephemeral session identifier).
   * @param name The player's character name.
   * @param classMap The player's class/skill tree map.
   * @param faction The player's faction from PlayerInfo (e.g., "Haranya", "Nuia", "Pirate"). May be empty.
   * @param guild The player's guild/expedition name from PlayerInfo. May be empty.
   * @param gearScore The player's gear score from PlayerInfo. 0 if unknown.
   */
  fun stronglyAssertIsPlayer(
    cid: String?,
    name: String,
    classMap: Map<String, Int>,
    faction: String = "",
    guild: String = "",
    gearScore: Int = 0
  ) {
    // Defense in depth: callers already filter NPC unit types / spaced names, but a mob
    // must never reach the strong assert — it permanently promotes the card to a player
    // and persists it, which is how mobs leak into the rankings.
    if (!isPlayerName(name)) {
      Log.debug(TAG, "Skipping strong player assertion for '$name' — names with spaces are NPCs")
      return
    }
    val spec = SpecType.fromTrees(classMap.values.mapNotNull { gameId -> SkillTreeType.fromGameId(gameId) }.toSet())
    val parsedFaction = Faction.fromString(faction)
    scope.launch {
      mutex.withLock {
        createCardIfNoneExists(cid, name)
        cards[name]?.let { card ->
          // Resolve metadata: only update when we have actual new data
          val resolvedFaction = if (parsedFaction != Faction.UNKNOWN) parsedFaction.value else card.lastKnownFaction
          val resolvedGuild = if (guild.isNotBlank()) guild else card.lastKnownGuild
          val resolvedGearScore = if (gearScore > 0) gearScore else card.lastKnownGearScore
          Log.debug(
            TAG,
            "Strongly asserting $name is a real player with spec $spec, faction $resolvedFaction, guild $resolvedGuild, gearScore $resolvedGearScore and recent cid of $cid."
          )
          // Build the updated card with all available metadata
          val updated = card.copy(
            isRealPlayer = true,
            currentBuild = if (spec != SpecType.UNKNOWN) spec.name else card.currentBuild,
            currentRole = if (spec != SpecType.UNKNOWN) spec.guessPlayerRole().value else card.currentRole,
            recentCids = cid?.let { (card.recentCids + it).distinct().takeLast(50) } ?: card.recentCids,
            lastKnownFaction = resolvedFaction,
            lastKnownGuild = resolvedGuild,
            lastKnownGearScore = resolvedGearScore,
            cache = card.createCacheObject(
              specOverride = spec.name,
              factionOverride = parsedFaction,
              guildOverride = guild,
              gearScoreOverride = gearScore.takeIf { it > 0 })
          )
          cards[name] = updated

          // Persist immediately that this is a player
          updated.cache?.let { cacheEntity ->
            RFDao.playerCacheDao.insert(cacheEntity)
            //Log.debug(TAG, "Persisted player cache on strong-assert for ${cacheEntity.playerName}")
          }
        }
      }
    }

    // Clean up stale Leech cast entries (older than 10 seconds)
    val now = System.currentTimeMillis()
    recentLeechCasts.entries.removeIf { now - it.value > 10_000L }
  }

  ///////////////////////////
  // Regular Event Posting //
  ///////////////////////////

  fun postEvent(event: CombatEvent) {
    if (CombatLogInteractor.isRecording.value) {
      when (event) {
        is DamageEvent -> postDamage(event)
        is HealEvent -> postHeal(event)
        is CastingEvent -> postCasting(event)
        is SuccessfulCastEvent -> postSuccessfulCast(event)
        is BuffGainedEvent -> postBuffGained(event)
        is BuffEndedEvent -> postBuffEnded(event)
        is DebuffGainedEvent -> postDebuffGained(event)
        is DebuffEndedEvent -> postDebuffEnded(event)
        is AvoidanceEvent -> postAvoidance(event)
        else -> {} // no-op for other event types
      }
    }
    if (shouldRecordEvent(event)) {
      CombatLogInteractor.recordEvent(event)
    }
  }

  fun postEventInternal(event: CombatEvent) {
    if (CombatLogInteractor.isRecording.value) {
      when (event) {
        is DamageEvent -> postDamageInternal(event)
        is HealEvent -> postHeal(event)
        is CastingEvent -> postCasting(event)
        is SuccessfulCastEvent -> postSuccessfulCastInternal(event)
        is BuffGainedEvent -> postBuffGained(event)
        is BuffEndedEvent -> postBuffEnded(event)
        is DebuffGainedEvent -> postDebuffGained(event)
        is DebuffEndedEvent -> postDebuffEnded(event)
        is AvoidanceEvent -> postAvoidance(event)
        else -> {} // no-op for other event types
      }
    }
    // basically whitelisting event types to put in the final rf report for now
    if (shouldRecordEvent(event)) {
      CombatLogInteractor.recordEvent(event)
    }
  }

  // --- Stillness helper methods (11/03/26) ---
  // Called from PatternAnalysisDefinition correlators to update Stillness counters.

  fun postStillnessCleansed(caster: String, count: Int) {
    if (count <= 0) return
    scope.launch {
      mutex.withLock {
        createCardIfNoneExists(playerName = caster)
        cards[caster]?.let { card ->
          cards[caster] = card.postStillnessCleansed(count)
        }
      }
    }
  }

  fun postStillnessDispelled(caster: String, count: Int) {
    if (count <= 0) return
    scope.launch {
      mutex.withLock {
        createCardIfNoneExists(playerName = caster)
        cards[caster]?.let { card ->
          cards[caster] = card.postStillnessDispelled(count)
        }
      }
    }
  }

  fun postStillnessCharmsCleansed(caster: String, count: Int) {
    if (count <= 0) return
    scope.launch {
      mutex.withLock {
        createCardIfNoneExists(playerName = caster)
        cards[caster]?.let { card ->
          cards[caster] = card.postStillnessCharmsCleansed(count)
        }
      }
    }
  }

  fun postStillnessAffectedEnemies(caster: String, targetCount: Int) {
    if (targetCount <= 0) return
    scope.launch {
      mutex.withLock {
        createCardIfNoneExists(playerName = caster)
        cards[caster]?.let { card ->
          cards[caster] = card.postStillnessAffectedEnemies(targetCount)
        }
      }
    }
  }

  private fun shouldRecordEvent(event: CombatEvent): Boolean {
    if (!CombatLogInteractor.isRecording.value) return false
    val allowPvE = RFConfig.state.value.allowPVEDamage
    // For cast events, check the source (caster) instead of the target —
    // if the player casted they casted regardless of whether it's a PvP or a PvE event
    return when (event) {
      is CastingEvent, is SuccessfulCastEvent -> isRealPlayer(event.source) || allowPvE
      else -> isRealPlayer(event.target) || allowPvE
    }
  }

  /**
   * Avoidance pump: every kind credits the avoider (target card).
   * The source card is only touched so it exists for rendering.
   * OTHER is recorded but uncounted.
   */
  private fun postAvoidance(event: AvoidanceEvent) {
    scope.launch {
      mutex.withLock {
        createCardIfNoneExists(cid = event.cid, playerName = event.source)
        createCardIfNoneExists(cid = event.cid, playerName = event.target)
        when (event.missResult) {
          AvoidanceKind.BLOCK, AvoidanceKind.PARRY, AvoidanceKind.DODGE,
          AvoidanceKind.IMMUNE, AvoidanceKind.MISS -> {
            cards[event.target]?.let { card ->
              cards[event.target] = card.postAvoidanceTaken(event)
            }
            // still touch the source card so it exists for playercard rendering
            cards[event.source]?.let { card ->
              cards[event.source] = card.postAvoidanceCaused(event)
            }
          }

          AvoidanceKind.OTHER -> {
            Log.debug(TAG, "Unclassified avoidance result for ${event.source} -> ${event.target}")
          }
        }
      }
    }
  }

  private fun postDamage(event: DamageEvent) {
    val cleanSource = event.source.replace("\\s*\\([^)]*\\)$".toRegex(), "").trim()
    val eventSourceIsPet = getPetEntriesByName(cleanSource).isNotEmpty()
    val isWhitelistedSkill = isWhitelistedPetSkill(event.spellId, event.spell)
    // Pet attribution is spell-whitelist driven. A registered pet may emit
    // ordinary game abilities, but those abilities must not enter pet totals.
    if (isWhitelistedSkill) {
      PetAccumulatorInteractor.postEvent(event)
      return
    }
    postDamageInternal(event)
  }

  private fun isWhitelistedPetSkill(spellId: Int, spellName: String): Boolean {
    return petSkillWhitelist.any { skill ->
      !skill.isPetInitiator &&
          (skill.id == spellId || skill.possibleNames.any { it.equals(spellName, ignoreCase = true) })
    }
  }

  /**
   * Matches only rider/initiator spells on the pet whitelist.
   * Used for cast routing where we need rider spells to reach PetAccumulatorInteractor
   * for CastWindow/PendingRiderCast attribution. Non-initiator spells must NOT be
   * routed here or they create duplicate breath entries.
   */
  private fun isPetInitiatorSkill(spellId: Int, spellName: String): Boolean {
    return petSkillWhitelist.any { skill ->
      skill.isPetInitiator && (
          skill.id == spellId || skill.possibleNames.any { it.equals(spellName, ignoreCase = true) }
          )
    }
  }

  private fun postDamageInternal(event: DamageEvent) {
    scope.launch {
      mutex.withLock {
        createCardIfNoneExists(cid = null, playerName = event.source)
        createCardIfNoneExists(cid = event.cid, playerName = event.target)
        cards[event.source]?.let { card ->
          cards[event.source] = card.postDamageEvent(event)
        }
        GraphDataInteractor.postEvent(event)
        cards[event.target]?.let { card ->
          cards[event.target] = card.postDamageTakenEvent(event)
        }
      }
    }
  }

  private fun postHeal(event: HealEvent) {
    scope.launch {
      mutex.withLock {
        createCardIfNoneExists(cid = null, event.source)
        createCardIfNoneExists(cid = event.cid, event.target)
        cards[event.source]?.let { card ->
          cards[event.source] = card.postHealEvent(event)
        }
        GraphDataInteractor.postEvent(event)
        cards[event.target]?.let { card ->
          cards[event.target] = card.postHealsReceivedEvent(event)
        }
      }
    }
  }

  private fun postCasting(event: CastingEvent) {
    if (isWhitelistedPetSkill(event.spellId, event.spell)) {
      // A cast-start event is still subject to the pet spell whitelist. Generic
      // abilities such as Melee Attack must not become pet attribution signals.
      return
    }
    scope.launch {
      mutex.withLock {
        createCardIfNoneExists(cid = event.cid, event.source)
        cards[event.source]?.let { card ->
          cards[event.source] = card.postCastingEvent(event)
        }
        if (event.spellId == LEECH_SPELL_ID) {
          recentLeechCasts[event.source] = event.timestamp
        }
      }
    }
  }

  private fun postSuccessfulCast(event: SuccessfulCastEvent) {
    val cleanSource = event.source.replace("\\s*\\([^)]*\\)$".toRegex(), "").trim()
    val eventSourceIsPet = getPetEntriesByName(cleanSource).isNotEmpty()
    // Only route rider/initiator spells to PetAccumulatorInteractor for CastWindow attribution.
    // Non-initiator spells (like the direct breath damage skills) must go through
    // postSuccessfulCastInternal to avoid creating duplicate breath entries.
    val isWhitelistedSkill = isPetInitiatorSkill(event.spellId, event.spell)
    if (isWhitelistedSkill) {
      PetAccumulatorInteractor.postEvent(event)
      return
    }
    postSuccessfulCastInternal(event)
  }

  private fun postSuccessfulCastInternal(event: SuccessfulCastEvent) {
    scope.launch {
      mutex.withLock {
        createCardIfNoneExists(cid = event.cid, event.source)
        cards[event.source]?.let { card ->
          cards[event.source] = card.postSuccessfulCastEvent(event)
        }
        if (event.spellId == LEECH_SPELL_ID) {
          recentLeechCasts[event.source] = event.timestamp
        }
      }
    }
  }

  private fun postBuffGained(event: BuffGainedEvent) {
    scope.launch {
      mutex.withLock {
        createCardIfNoneExists(cid = event.cid, event.target)
        cards[event.target]?.let { card ->
          cards[event.target] = card.postBuffGainedEvent(event)
        }

        // credit the source because they are the buffer
        event.source.let { source ->
          createCardIfNoneExists(cid = event.cid, source)
          cards[source]?.let { card ->
            cards[source] = card.postBuffAppliedEvent(
              BuffAppliedEvent(
                cid = event.cid,
                timestamp = event.timestamp,
                source = event.source,
                target = event.target,
                buff = event.buff,
                buffId = event.buffId
              )
            )
            // track Life Mend casts on the healer's card
            if (event.buffId == LIFE_MEND_BUFF_ID) {
              // Filter out Life Mend buffs stolen via Leech: if the source recently cast Leech
              // and the buff appeared on themselves (source == target), it's a steal, not a cast.
              val isLeechSteal = event.source == event.target &&
                  (recentLeechCasts[event.source]?.let { event.timestamp - it <= LEECH_WINDOW_MS } == true)
              if (!isLeechSteal) {
                cards[source] = cards[source]!!.postLifeMendApplied(event.target)
                lifeMendCasterMap[event.target] = source
              } else {
                Log.debug(TAG, "Filtered Leech-stolen Life Mend from $source")
              }
            }
          }
        }
      }
    }
  }

  private fun postBuffEnded(event: BuffEndedEvent) {
    scope.launch {
      mutex.withLock {
        createCardIfNoneExists(cid = event.cid, event.target)
        cards[event.target]?.let { card ->
          cards[event.target] = card.postBuffEndedEvent(event)
        }
        // clean up Life Mend caster mapping when buff expires
        if (event.buffId == LIFE_MEND_BUFF_ID) {
          lifeMendCasterMap.remove(event.target)
        }
      }
    }
  }

  private fun postDebuffGained(event: DebuffGainedEvent) {
    scope.launch {
      mutex.withLock {
        createCardIfNoneExists(cid = event.cid, event.target)
        cards[event.target]?.let { card ->
          cards[event.target] = card.postDebuffGainedEvent(event)
        }

        // give credit to the source
        event.source.let { source ->
          GraphDataInteractor.postEvent(
            DebuffAppliedEvent(
              cid = event.cid,
              timestamp = event.timestamp,
              source = event.source,
              target = event.target,
              debuff = event.debuff,
              debuffId = event.debuffId
            )
          )
          cards[source]?.let { card ->
            cards[source] = card.postDebuffAppliedEvent(
              DebuffAppliedEvent(
                cid = event.cid,
                timestamp = event.timestamp,
                source = event.source,
                target = event.target,
                debuff = event.debuff,
                debuffId = event.debuffId
              )
            )
          }
        }
      }
    }
  }

  private fun postDebuffEnded(event: DebuffEndedEvent) {
    scope.launch {
      mutex.withLock {
        createCardIfNoneExists(cid = event.cid, event.target)
        cards[event.target]?.let { card ->
          cards[event.target] = card.postDebuffEndedEvent(event)
        }
      }
    }
  }

  ///////////////////////
  // Pet Event Posting //
  ///////////////////////

  /**
   * Called by PetAccumulatorInteractor to apply pet damage to a specific pet card key.
   * `petKey` is the internal key format used by petCards: "$owner:$petName".
   */
  fun postPetDamage(petKey: String, event: DamageEvent) {
    if (!CombatLogInteractor.isRecording.value) return
    // PvP/PvE filtering: in PvP mode, only count damage towards real players
    if (!isRealPlayer(event.target) && !RFConfig.state.value.allowPVEDamage) return
    Log.info(TAG, "Posting pet damage event to petKey=$petKey: $event")
    scope.launch {
      mutex.withLock {
        val existing = petCards[petKey]
        if (existing == null) {
          Log.info(
            TAG,
            "Pet card not found for key '$petKey' when posting damage. Available keys: ${petCards.keys.toList()}"
          )
          return@withLock
        }

        // Attribute damage to the most recent breath/rocket cast if applicable
        val isBreathDamage = event.spellId in DRAGON_BREATH_DAMAGE_SPELL_IDS ||
            event.spellId in DRAKE_BREATH_DAMAGE_SPELL_IDS ||
            event.spell.contains("Clinging Flame", ignoreCase = true) ||
            event.spell.contains("폭발하는 씨앗", ignoreCase = true) ||
            event.spell.contains("Раскаленная лава", ignoreCase = true) ||
            event.spell.contains("Thunderbreath", ignoreCase = true) ||
            event.spell.contains("천둥의 숨결", ignoreCase = true)
        val isRocketDamage = event.spellId in GUIDED_MISSILES_DAMAGE_SPELL_IDS ||
            event.spell.contains("Guided Missiles", ignoreCase = true) ||
            event.spell.contains("유도탄", ignoreCase = true) ||
            event.spell.contains("Ковровая бомбардировка", ignoreCase = true)

        var breathCasts = existing.sessionBreathCasts
        var rocketCasts = existing.sessionRocketCasts

        if (isBreathDamage && breathCasts.isNotEmpty()) {
          val lastIdx = breathCasts.indexOfLast { cast ->
            event.timestamp >= cast.timestamp && event.timestamp - cast.timestamp <= 15_000L
          }
          if (lastIdx >= 0) {
            val last = breathCasts[lastIdx]
            val updatedTargetMap = last.damageByTarget.toMutableMap()
            updatedTargetMap[event.target] = (updatedTargetMap[event.target] ?: 0L) + event.damage.toLong()
            breathCasts = breathCasts.toMutableList().apply {
              set(
                lastIdx, last.copy(
                  damage = last.damage + event.damage.toLong(),
                  damageByTarget = updatedTargetMap
                )
              )
            }
          }
        } else if (isRocketDamage && rocketCasts.isNotEmpty()) {
          val lastIdx = rocketCasts.indexOfLast { cast ->
            event.timestamp >= cast.timestamp && event.timestamp - cast.timestamp <= 15_000L
          }
          if (lastIdx >= 0) {
            val last = rocketCasts[lastIdx]
            val updatedTargetMap = last.damageByTarget.toMutableMap()
            updatedTargetMap[event.target] = (updatedTargetMap[event.target] ?: 0L) + event.damage.toLong()
            rocketCasts = rocketCasts.toMutableList().apply {
              set(
                lastIdx, last.copy(
                  damage = last.damage + event.damage.toLong(),
                  damageByTarget = updatedTargetMap
                )
              )
            }
          }
        }

        val updated = existing.copy(
          recentDamageEvents = (existing.recentDamageEvents + event).takeLast(100),
          sessionDamageTotal = existing.sessionDamageTotal + event.damage.toLong(),
          recentCids = event.cid.let { (existing.recentCids + it).distinct().takeLast(50) },
          lastEvent = event.timestamp,
          sessionBreathCasts = breathCasts,
          sessionRocketCasts = rocketCasts
        )
        petCards[petKey] = updated
      }
    }
  }

  /**
   * Called by PetAccumulatorInteractor to record pet successful casts (helpful for correlation).
   */
  fun postPetSuccessfulCast(petKey: String, event: SuccessfulCastEvent) {
    if (!CombatLogInteractor.isRecording.value) return
    Log.info(TAG, "Posting pet successful cast event to petKey=$petKey: $event")
    scope.launch {
      mutex.withLock {
        val existing = petCards[petKey]
        if (existing == null) {
          Log.info(
            TAG,
            "Pet card not found for key '$petKey' when posting cast. Available keys: ${petCards.keys.toList()}"
          )
          return@withLock
        }

        val isDuplicateRider = existing.sessionBreathCasts.any {
          it.timestamp == event.timestamp && it.spellName.equals(event.spell, ignoreCase = true)
        } || existing.sessionRocketCasts.any {
          it.timestamp == event.timestamp && it.spellName.equals(event.spell, ignoreCase = true)
        }

        // Track rider spell casts for breath/rocket counters
        val petSkill = petSkillWhitelist.find { skill ->
          skill.isPetInitiator && (
              skill.id == event.spellId ||
                  skill.possibleNames.any { it.equals(event.spell, ignoreCase = true) }
              )
        }
        val isDragonBreath = petSkill?.id in DRAGON_BREATH_RIDER_SPELL_IDS
        val isDrakeBreath = petSkill?.id == DRAKE_BREATH_RIDER_SPELL_ID
        val isGuidedMissilesRider = petSkill?.id == GUIDED_MISSILES_RIDER_SPELL_ID

        val castEvent = RiderCastEvent(
          timestamp = event.timestamp,
          damage = 0L,
          spellName = event.spell,
          emoji = if (isDrakeBreath) "\u2744\uFE0F" else "\uD83D\uDD25" // ❄️ for drake, 🔥 for dragon
        )

        val updated = existing.copy(
          recentDebuffAppliedEvents = existing.recentDebuffAppliedEvents,
          recentDamageEvents = existing.recentDamageEvents,
          recentCids = event.cid.let { (existing.recentCids + it).distinct().takeLast(50) },
          lastEvent = event.timestamp,
          sessionBreathCasts = if (!isDuplicateRider && (isDragonBreath == true || isDrakeBreath == true)) existing.sessionBreathCasts + castEvent else existing.sessionBreathCasts,
          sessionRocketCasts = if (!isDuplicateRider && isGuidedMissilesRider) existing.sessionRocketCasts + castEvent else existing.sessionRocketCasts
        )
        petCards[petKey] = updated
      }
    }
  }

  /**
   * Lightweight accessor used by PetAccumulatorInteractor to search petCards by pet name.
   * Returns list of Map.Entry\<String, PetCard\> to preserve the internal key.
   */
  fun getPetEntriesByName(petName: String): List<Map.Entry<String, com.reoky.raidframer.core.model.PetCard>> {
    return if (petName.isBlank()) petCards.entries.toList()
    else petCards.entries.filter { it.value.name.equals(petName, ignoreCase = true) }
  }


  /*
   * Returns a list of real players to be used by analysis interactors. (Like the accumulator)
   * This allows other interactors to search player history without holding the main lock.
   */
  fun getRealPlayersSnapshot(): List<PlayerCard> {
    return cards.values.filter { it.isRealPlayer }
  }

  /*
   * When the user tabs over a target the active target is switched here and throughout the app. This is performed inside the
   * interactor to ensure thread-safety and proper synchronization because we will be updating the corresponding player card with
   * the faction info. Which could change if the player exiles or is in a duel.
   */
  fun switchActiveTarget(target: TargetUpdatedPayload) {
    if (target.name.isBlank()) return // don't switch to non-targets
    AppState.selectTarget(target.name)
    val faction = Faction.fromString(target.faction)
    val hasStatueBuff = faction != Faction.UNKNOWN
    scope.launch {
      mutex.withLock {
        createCardIfNoneExists(playerName = target.name)
        cards[target.name]?.let { card ->
          // Preserve cached values when target payload has empty/zero data
          val resolvedFaction = if (faction != Faction.UNKNOWN) faction.value else card.lastKnownFaction
          val resolvedGuild = if (target.guild.isNotBlank()) target.guild else card.lastKnownGuild
          val resolvedGearScore = if (target.gearScore > 0) target.gearScore else card.lastKnownGearScore

          val updatedCache = card.cache
            // If a DB cache already exists, copy just the small faction fields (cheap)
            ?.copy(
              identity = card.cache.identity.copy(
                lastKnownFaction = resolvedFaction,
                lastKnownFactionStatus = FactionStatus.fromString(target.factionStatus).value,
                lastKnownGuild = resolvedGuild,
                lastKnownGearScore = resolvedGearScore
              )
            )
          // Otherwise build a full cache object (fills timestamps and defaults) and apply overrides
            ?: card.createCacheObject().let { baseCache ->
              baseCache.copy(
                identity = baseCache.identity.copy(
                  lastKnownFaction = resolvedFaction,
                  lastKnownFactionStatus = FactionStatus.fromString(target.factionStatus).value,
                  lastKnownGuild = resolvedGuild,
                  lastKnownGearScore = resolvedGearScore
                )
              )
            }

          cards[target.name] = card.copy(
            lastKnownFactionStatus = updatedCache.lastKnownFactionStatus,
            lastKnownFaction = updatedCache.lastKnownFaction,
            lastKnownGuild = updatedCache.lastKnownGuild,
            lastKnownGearScore = updatedCache.lastKnownGearScore,
            cache = updatedCache
          )
        }
      }
    }
    if (target.type == "character") {
      stronglyAssertIsPlayer(
        cid = null,
        name = target.name,
        classMap = target.classMap,
        faction = target.faction,
        guild = target.guild,
        gearScore = target.gearScore
      )
    }
    if (hasStatueBuff) {
      Log.info(
        TAG,
        "Player's tab-target switched to ${target.name} with faction $faction (from statue buff) and gear score of ${target.gearScore}."
      )
    } else {
      Log.info(
        TAG,
        "Player's tab-target switched to ${target.name} with faction UNKNOWN (no statue buff detected) and gear score of ${target.gearScore}."
      )
    }
  }

  /*
   * Processes a batch of resolved death/kill attributions atomically.
   * Input: List of Triple(VictimName, DeathTimestamp, KillerName?)'
   * This doesn't do the calculation of who killed whom, just applies the results to the cache.
   * The calculation is performed in the DeathAccumulatorInteractor. ^_^
   */
  fun processDeathBatch(batchResults: List<DeathAccumulatorInteractor.DeathAttribution>) {
    if (!CombatLogInteractor.isRecording.value) return
    scope.launch {
      mutex.withLock {
        batchResults.forEach { attribution ->

          // First we update the victim with both kill methods
          createCardIfNoneExists(playerName = attribution.victimName)
          cards[attribution.victimName]?.let { victim ->
            cards[attribution.victimName] = victim.postDeathEvent(
              timestamp = attribution.timestamp,
              killerMostDamage = attribution.killerMostDamage,
              killerKillingBlow = attribution.killerKillingBlow
            )
          }

          // 2. Update Killer (Most Damage method)
          attribution.killerMostDamage?.let { killerName ->
            cards[killerName]?.let { killer ->
              var updatedKiller = killer.postKillEvent(
                timestamp = attribution.timestamp,
                victimName = attribution.victimName,
                preDeathSpells = attribution.killerMostDamageSpells
              )
              // Credit damage towards kill (Most Damage method)
              if (attribution.killerMostDamageAmount > 0L) {
                updatedKiller = updatedKiller.postDamageTowardsKillMD(attribution.killerMostDamageAmount)
              }
              cards[killerName] = updatedKiller
            }
          }

          // 3. Update Killer (Killing Blow method)
          attribution.killerKillingBlow?.let { killerName ->
            cards[killerName]?.let { killer ->
              var updatedKiller = killer.postKillEventKB(
                timestamp = attribution.timestamp,
                victimName = attribution.victimName
              )
              // Credit damage towards kill (Killing Blow method)
              if (attribution.killerKillingBlowDamage > 0L) {
                updatedKiller = updatedKiller.postDamageTowardsKillKB(attribution.killerKillingBlowDamage)
              }
              cards[killerName] = updatedKiller
            }
          }
        }
      }
    }
  }

  /**
   * Categorize players by faction instead of by raid membership.
   * Returns Pair(ourFactionPlayers, oppositionPlayers) where opposition aggregates all opposing factions
   */
  private fun aggregateSessionLongByFaction(selector: (PlayerCard) -> Number): Map<Faction, Float> {
    val totals = mutableMapOf(
      Faction.HARANYA to 0L,
      Faction.NUIA to 0L,
      Faction.PIRATE to 0L
    )

    // iterate snapshot of cards to avoid concurrent modification issues
    cards.values
      .filter { it.isRealPlayer }
      .forEach { card ->
        val faction = Faction.fromString(card.lastKnownFaction)
        if (faction == Faction.HARANYA || faction == Faction.NUIA || faction == Faction.PIRATE) {
          totals[faction] = totals.getOrDefault(faction, 0L) + selector(card).toLong()
        }
      }
    return totals.mapValues { it.value.toFloat() }
  }

  data class SpellDamage(val spell: String, val total: Double)

  private fun aggregateDamageBySpellForFaction(cards: List<PlayerCard>, faction: Faction): List<SpellDamage> {
    val totals = mutableMapOf<String, Double>()
    cards
      .filter { it.isRealPlayer && Faction.fromString(it.lastKnownFaction) == faction }
      .forEach { card ->
        card.sessionSpellDamageMap.forEach { (spell, damage) ->
          totals[spell] =
            totals.getOrDefault(spell, 0.0) + damage.toDouble() // accumulate from cards instead of recent events yayaya
        }
      }

    return totals.entries
      .map { SpellDamage(it.key, it.value) }
      .sortedByDescending { it.total }
      .take(100)
  }

  data class ItemUsage(val itemName: StringResource, val count: Int)

  private fun aggregateItemUsesByFaction(cards: List<PlayerCard>, faction: Faction): List<ItemUsage> {
    val totals = mutableMapOf<StringResource, Int>()
    cards
      .filter { it.isRealPlayer && Faction.fromString(it.lastKnownFaction) == faction }
      .forEach { card ->
        card.recentSkillItemUsages.forEach { triple ->
          val itemRes = triple.second
          totals[itemRes] = totals.getOrDefault(itemRes, 0) + 1
        }
      }

    return totals.entries
      .map { ItemUsage(it.key, it.value) }
      .sortedByDescending { it.count }
      .take(100)
  }

  /**
   * You can, like, feed these Comparators to sortedWith() and it allows you compare against a running sequence by returning
   */
  private val gearComparator = Comparator<PlayerCard> { a, b ->
    b.lastKnownGearScore.compareTo(a.lastKnownGearScore)
  }

  /* UI Subscriptions */
  fun observeCard(name: String): StateFlow<PlayerCard?> {
    return snapshotFlow { cards[name]?.copy() }
      .sample(250L)
      .distinctUntilChanged()
      .stateIn(scope, SharingStarted.WhileSubscribed(5000), cards[name])
  }

  data class SkillFactionTotals(
    val spell: String,
    val haranya: Long,
    val nuia: Long,
    val pirate: Long,
    val playerCount: Int = 0
  )

  enum class SkillBreakdownMetric { DAMAGE, HEALS, CC }

  val skillBreakdownPlayers: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && (it.sessionDamageTotal > 0 || it.sessionHealTotal > 0 || it.sessionCCTotal > 0) }
        .sortedByDescending { it.pvpPerformancePoints() }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  /** Aggregate spell totals only when the faction breakdown view is requested. */
  suspend fun getSkillFactionTotals(metric: SkillBreakdownMetric): List<SkillFactionTotals> {
    val playerSnapshot = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
      cards.values.asSequence()
        .filter { it.isRealPlayer }
        .map { card ->
          Pair(
            Faction.fromString(card.lastKnownFaction),
            when (metric) {
              SkillBreakdownMetric.DAMAGE -> card.sessionSpellDamageMap.toMap()
              SkillBreakdownMetric.HEALS -> card.sessionSpellHealMap.toMap()
              SkillBreakdownMetric.CC -> card.sessionSpellCCMap.mapValues { it.value.toLong() }
            }
          )
        }
        .toList()
    }
    return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
      val mapsByFaction = mutableMapOf(
        Faction.HARANYA to mutableMapOf<String, Long>(),
        Faction.NUIA to mutableMapOf<String, Long>(),
        Faction.PIRATE to mutableMapOf<String, Long>()
      )
      val playerCounts = mutableMapOf<String, Int>()
      playerSnapshot.forEach { (faction, spellMap) ->
        val destination = mapsByFaction[faction] ?: return@forEach
        spellMap.forEach { (spell, value) ->
          destination[spell] = (destination[spell] ?: 0L) + value
          if (value > 0) playerCounts[spell] = (playerCounts[spell] ?: 0) + 1
        }
      }
      val allSpells = mapsByFaction.values.flatMap { it.keys }.toSet()
      allSpells.map { spell ->
        SkillFactionTotals(
          spell = spell,
          haranya = mapsByFaction[Faction.HARANYA]?.get(spell) ?: 0L,
          nuia = mapsByFaction[Faction.NUIA]?.get(spell) ?: 0L,
          pirate = mapsByFaction[Faction.PIRATE]?.get(spell) ?: 0L,
          playerCount = playerCounts[spell] ?: 0
        )
      }.sortedWith(compareByDescending<SkillFactionTotals> { it.playerCount }.thenByDescending { it.haranya + it.nuia + it.pirate })
    }
  }

  var topDamage: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionDamageTotal > 0 }.sortedByDescending { it.sessionDamageTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  var topHeals: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionHealTotal > 0 }.sortedByDescending { it.sessionHealTotal }
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  var topCC: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionCCTotal > 0 }.sortedByDescending { it.sessionCCTotal }
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  var topBuffs: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionBuffTotal > 0 }.sortedByDescending { it.sessionBuffTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  var topLifeMenders: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.lifeMendTotal > 0 && it.lifeMendHealAmounts.isNotEmpty() }
        .sortedByDescending { it.lifeMendTotal }
        .take(25)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  var topDebuff: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionDebuffTotal > 0 }.sortedByDescending { it.sessionDebuffTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  var topCharms: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionCharmTotal > 0 }.sortedByDescending { it.sessionCharmTotal }
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topSilences: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionSilenceTotal > 0 }.sortedByDescending { it.sessionSilenceTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topSongs: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionSongsTotal > 0 }.sortedByDescending { it.sessionSongsTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topDistresses: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionDistressTotal > 0 }.sortedByDescending { it.sessionDistressTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  // Songcraft triplet tracking (10/18/26)
  val topDissonanceQuake: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionDissonanceQuakeTotal > 0 }
        .sortedByDescending { it.sessionDissonanceQuakeTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())
  val topCriticalDiscordAoE: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionCriticalDiscordAoETotal > 0 }
        .sortedByDescending { it.sessionCriticalDiscordAoETotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())
  val topShackle: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionShackleTotal > 0 }.sortedByDescending { it.sessionShackleTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())
  val topDissonanceNonAoE: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionDissonanceNonAoETotal > 0 }
        .sortedByDescending { it.sessionDissonanceNonAoETotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())
  val topCriticalDiscordNonAoE: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionCriticalDiscordNonAoETotal > 0 }
        .sortedByDescending { it.sessionCriticalDiscordNonAoETotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())
  val topBattleHymn: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionBattleHymnTotal > 0 }.sortedByDescending { it.sessionBattleHymnTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  // Banishment / backdraft tracking (11/28/26)
  val topBanishment: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionBanishmentTotal > 0 }
        .sortedByDescending { it.sessionBanishmentTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())
  val topBackdraft: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionBackdraftDamage > 0L }
        .sortedByDescending { it.sessionBackdraftDamage }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topMistRetribution: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && (it.sessionMistRetributionCasts > 0 || it.sessionMistRetributionMs > 0L) }
        .sortedWith(
          compareByDescending<PlayerCard> { it.sessionMistRetributionMs }
            .thenByDescending { it.sessionMistRetributionCasts }
        )
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topEnervated: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionEnervatedTotal > 0 }
        .sortedByDescending { it.sessionEnervatedTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())
  val topEnervatedGale: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionEnervatedGaleTotal > 0 }
        .sortedByDescending { it.sessionEnervatedGaleTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())
  val topEnervatedLightning: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionEnervatedLightningTotal > 0 }
        .sortedByDescending { it.sessionEnervatedLightningTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  // Stillness tracking StateFlows (11/03/26)
  val topStillnessCleanses: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionStillnessCleanses > 0 }
        .sortedByDescending { it.sessionStillnessCleanses }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())
  val topStillnessDispels: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionStillnessDispels > 0 }
        .sortedByDescending { it.sessionStillnessDispels }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())
  val topStillnessCharmsCleansed: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionStillnessCharmsCleansed > 0 }
        .sortedByDescending { it.sessionStillnessCharmsCleansed }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())
  val topStillnessMostAffected: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionStillnessMostAffectedEnemies > 0 }
        .sortedByDescending { it.sessionStillnessMostAffectedEnemies }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())
  val topStillnessAverageAffected: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionStillnessAverageAffectedEnemies > 0 }
        .sortedByDescending { it.sessionStillnessAverageAffectedEnemies }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())
  val topStillnessLeastAffected: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionStillnessLeastAffectedEnemies > 0 }
        .sortedByDescending { it.sessionStillnessLeastAffectedEnemies }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  // Kill damage tracking StateFlows (11/03/26)
  val topDamageTowardsKillsMD: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionDamageTowardsKillsMD > 0L }
        .sortedByDescending { it.sessionDamageTowardsKillsMD }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())
  val topDamageTowardsKillsKB: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionDamageTowardsKillsKB > 0L }
        .sortedByDescending { it.sessionDamageTowardsKillsKB }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())
  val topSacDanceLivesSaved: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionSacDanceLivesSaved > 0 }
        .sortedByDescending { it.sessionSacDanceLivesSaved }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topTigerStrikes: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionTigerStrikeTotal > 0 }
        .sortedByDescending { it.sessionTigerStrikeTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topFreezes: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionFreezeTotal > 0 }.sortedByDescending { it.sessionFreezeTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topTrips: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionTripsTotal > 0 }.sortedByDescending { it.sessionTripsTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topBubbles: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionBubblesTotal > 0 }.sortedByDescending { it.sessionBubblesTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topBracings: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionBracingsTotal > 0 }.sortedByDescending { it.sessionBracingsTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topShieldStrip: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionShieldStripTotal > 0 }
        .sortedByDescending { it.sessionShieldStripTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topWeaponDisables: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionWeaponDisablesTotal > 0 }
        .sortedByDescending { it.sessionWeaponDisablesTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topPotionDisables: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionPotionDisablesTotal > 0 }
        .sortedByDescending { it.sessionPotionDisablesTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topBdGlider: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionBdGliderTotal > 0 }.sortedByDescending { it.sessionBdGliderTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topCrystalWings: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionCrystalWingsTotal > 0 }
        .sortedByDescending { it.sessionCrystalWingsTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topGliderDisables: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionGliderDisablesTotal > 0 }
        .sortedByDescending { it.sessionGliderDisablesTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topProvoked: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionProvokedTotal > 0 }.sortedByDescending { it.sessionProvokedTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topDefiance: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionDefianceTotal > 0 }
        .sortedByDescending { card -> card.sessionDefianceTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topGardenDefiance: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionGardenDefianceTotal > 0 }
        .sortedByDescending { card -> card.sessionGardenDefianceTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topPurges: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionPurgeTotal > 0 }
        .sortedByDescending { card -> card.sessionPurgeTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topSacDances: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionSacDanceTotal > 0 }
        .sortedByDescending { card -> card.sessionSacDanceTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topDeepTranquility: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionDeepTranquilityTotal > 0 }
        .sortedByDescending { card -> card.sessionDeepTranquilityTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topDeependDebuff: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionDeependDebuffTotal > 0 }
        .sortedByDescending { card -> card.sessionDeependDebuffTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topThrowDagger: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionThrowDaggerTotal > 0 }
        .sortedByDescending { card -> card.sessionThrowDaggerTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topStuns: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionStunsTotal > 0 }
        .sortedByDescending { card -> card.sessionStunsTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topStaggers: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionStaggersTotal > 0 }
        .sortedByDescending { card -> card.sessionStaggersTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topPetrification: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionPetrificationTotal > 0 }
        .sortedByDescending { card -> card.sessionPetrificationTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topAbsorbLifeforce: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionAbsorbLifeforceTotal > 0 }
        .sortedByDescending { card -> card.sessionAbsorbLifeforceTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topCorrosiveBarrage: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionCorrosiveBarrageTotal > 0 }
        .sortedByDescending { card -> card.sessionCorrosiveBarrageTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topBlindedByCrows: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionBlindedByCrowsTotal > 0 }
        .sortedByDescending { card -> card.sessionBlindedByCrowsTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topMistSunder: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionMistSunderTotal > 0 }
        .sortedByDescending { card -> card.sessionMistSunderTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topRegularSunder: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionRegularSunderTotal > 0 }
        .sortedByDescending { card -> card.sessionRegularSunderTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topImpaleImmunity: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionImpaleImmunityTotal > 0 }
        .sortedByDescending { card -> card.sessionImpaleImmunityTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topProtectiveWings: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionProtectiveWingsTotal > 0 }
        .sortedByDescending { card -> card.sessionProtectiveWingsTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topCourageousAction: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionCourageousActionTotal > 0 }
        .sortedByDescending { card -> card.sessionCourageousActionTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topManaBarrier: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionManaBarrierTotal > 0 }
        .sortedByDescending { card -> card.sessionManaBarrierTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topRevive: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionReviveTotal > 0 }
        .sortedByDescending { card -> card.sessionReviveTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topBlocks: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionBlockTotal > 0 }
        .sortedWith(compareByDescending<PlayerCard> { it.sessionBlockMitigated }.thenByDescending { it.sessionBlockTotal })
        .take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topParries: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionParryTotal > 0 }
        .sortedWith(compareByDescending<PlayerCard> { it.sessionParryMitigated }.thenByDescending { it.sessionParryTotal })
        .take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topEvades: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionEvadeTotal > 0 }
        .sortedByDescending { card -> card.sessionEvadeTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topImmunes: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionImmuneTotal > 0 }
        .sortedByDescending { card -> card.sessionImmuneTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topMisses: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionMissTotal > 0 }
        .sortedByDescending { card -> card.sessionMissTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topAbsorbs: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionAbsorbTotal > 0L }
        .sortedByDescending { card -> card.sessionAbsorbTotal }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  // Coherence rankings (session time in range of the recorder, sorted by most time at each threshold)
  val topCoherenceRender: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionCoherenceRenderMs > 0L }
        .sortedByDescending { card -> card.sessionCoherenceRenderMs }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topCoherenceRaid: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionCoherenceRaidMs > 0L }
        .sortedByDescending { card -> card.sessionCoherenceRaidMs }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topCoherenceClump: StateFlow<List<PlayerCard>> = cardSnapshots
    .map {
      it.filter { card -> card.isRealPlayer && card.sessionCoherenceClumpMs > 0L }
        .sortedByDescending { card -> card.sessionCoherenceClumpMs }.take(100)
    }
    .distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, emptyList())

  // Loot buff rankings (raid-wide, not faction-based). Best peak = highest summed loot
  // buff %, worst peak = lowest summed % among players who actually loot buffed, and
  // top buff count = most simultaneous buffs (the "too many?" signal).
  val topLootPeak: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionPeakLootBuffAmount > 0 }
        .sortedByDescending { it.sessionPeakLootBuffAmount }
        .take(25)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val worstLootPeak: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionPeakLootBuffAmount > 0 }
        .sortedBy { it.sessionPeakLootBuffAmount }
        .take(25)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topBuffCount: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionCurrentBuffCount > 0 }
        .sortedByDescending { it.sessionCurrentBuffCount }
        .take(25)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  var topGliderGamers: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionGliderTotal > 0 }.sortedByDescending { it.sessionGliderTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  var topPotters: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionPotionTotal > 0 }.sortedByDescending { it.sessionPotionTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  var topItemSkillCasters: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionItemSkillTotal > 0 }.sortedByDescending { it.sessionItemSkillTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topKills: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionKillTotal > 0 }.sortedByDescending { it.sessionKillTotal }
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topKillsKB: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionKillTotalKB > 0 }
        .sortedByDescending { it.sessionKillTotalKB }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topHealsOde: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionOdeHealsTotal > 0 }
        .sortedByDescending { it.sessionOdeHealsTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topKillsLifetime: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && (it.cache?.lifetimeTotalKills ?: 0L) > 0L }
        .sortedByDescending { it.cache?.lifetimeTotalKills ?: 0L }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topDeaths: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionDeathTotal > 0 }.sortedByDescending { it.sessionDeathTotal }
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topDamageTaken: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionDamageTakenTotal > 0 }
        .sortedByDescending { it.sessionDamageTakenTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topHealsReceived: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionHealsReceivedTotal > 0 }
        .sortedByDescending { it.sessionHealsReceivedTotal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  // Hit quality rankings (10/11/26) — separated into Damage (DPS) and Healing categories
  // Damage (DPS) rankings
  val topCrits: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionCritDamageCount > 0 }
        .sortedByDescending { it.sessionCritDamageCount }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topMaxHits: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionMaxHitDamage > 0 }
        .sortedByDescending { it.sessionMaxHitDamage }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topAverageHits: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionDamageHitCount > 0 }
        .sortedByDescending {
          if (it.sessionDamageHitCount > 0) {
            it.sessionDamageTotal / it.sessionDamageHitCount
          } else 0L
        }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  // Healing rankings (excludes self-casts)
  val topCritHeals: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionCritHealCount > 0 }
        .sortedByDescending { it.sessionCritHealCount }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topMaxHeals: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionMaxHitHeal > 0 }
        .sortedByDescending { it.sessionMaxHitHeal }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topAverageHeals: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionHealHitCount > 0 }
        .sortedByDescending {
          if (it.sessionHealHitCount > 0) {
            it.sessionHealTotal / it.sessionHealHitCount
          } else 0L
        }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val nearbyNuianRaidParties: StateFlow<List<PlayerCard>> = snapshotFlow {
    val cardList = cards.values.toList()
    val combinedParties = (raids[0] ?: emptyList()) + (raids[1] ?: emptyList())
    Pair(cardList, combinedParties)
  }.map { (allCards, combinedParties) ->
    val candidates = allCards
      .filter { it.isRealPlayer && it.lastKnownFaction == Faction.NUIA.value }
      .sortedWith(gearComparator)

    RaidOrganizer.organize(candidates, ArrangementMode.CLASSIC_ROLES).take(400)
  }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val nearbyHaraniRaidParties: StateFlow<List<PlayerCard>> = snapshotFlow {
    val cardList = cards.values.toList()
    val combinedParties = (raids[0] ?: emptyList()) + (raids[1] ?: emptyList())
    Pair(cardList, combinedParties)
  }
    .map { (allCards, combinedParties) ->
      val candidates = allCards
        .filter { it.isRealPlayer && it.lastKnownFaction == Faction.HARANYA.value }
        .sortedWith(gearComparator)

      RaidOrganizer.organize(candidates, ArrangementMode.CLASSIC_ROLES).take(400)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val nearbyPirateRaidParties: StateFlow<List<PlayerCard>> = snapshotFlow {
    val cardList = cards.values.toList()
    val combinedParties = (raids[0] ?: emptyList()) + (raids[1] ?: emptyList())
    Pair(cardList, combinedParties)
  }
    .map { (allCards, combinedParties) ->
      val candidates = allCards
        .filter { it.isRealPlayer && it.lastKnownFaction == Faction.PIRATE.value }
        .sortedWith(gearComparator)

      RaidOrganizer.organize(candidates, ArrangementMode.CLASSIC_ROLES).take(400)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  /**
   * Combined set of player names currently in the main raid (0) and co-raid (1).
   * Used by the Composition tab to offer a "show only in-raid" filter.
   */
  val combinedRaidMemberNames: StateFlow<Set<String>> = snapshotFlow {
    val combined = (raids[0] ?: emptyList()) + (raids[1] ?: emptyList())
    combined.flatten().map { it.playerName }.filter { it.isNotBlank() }.toSet()
  }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptySet())

  /////////////////////////
  // Faction Comparisons //
  /////////////////////////

  val topDamageSpellsHaranya: StateFlow<List<SpellDamage>> = cardSnapshots
    .map { cardList -> aggregateDamageBySpellForFaction(cardList, Faction.HARANYA) }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topDamageSpellsNuia: StateFlow<List<SpellDamage>> = cardSnapshots
    .map { cardList -> aggregateDamageBySpellForFaction(cardList, Faction.NUIA) }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topDamageSpellsPirate: StateFlow<List<SpellDamage>> = cardSnapshots
    .map { cardList -> aggregateDamageBySpellForFaction(cardList, Faction.PIRATE) }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topItemUsesHaranya: StateFlow<List<ItemUsage>> = cardSnapshots
    .map { cardList -> aggregateItemUsesByFaction(cardList, Faction.HARANYA) }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topItemUsesNuia: StateFlow<List<ItemUsage>> = cardSnapshots
    .map { cardList -> aggregateItemUsesByFaction(cardList, Faction.NUIA) }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topItemUsesPirate: StateFlow<List<ItemUsage>> = cardSnapshots
    .map { cardList -> aggregateItemUsesByFaction(cardList, Faction.PIRATE) }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  // top kills haranya, nuia, and pirate
  val topKillsHaranya: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionKillTotal > 0 && it.lastKnownFaction == Faction.HARANYA.value }
        .sortedByDescending { it.sessionKillTotal }
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())
  val topKillsNuia: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionKillTotal > 0 && it.lastKnownFaction == Faction.NUIA.value }
        .sortedByDescending { it.sessionKillTotal }
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())
  val topKillsPirate: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionKillTotal > 0 && it.lastKnownFaction == Faction.PIRATE.value }
        .sortedByDescending { it.sessionKillTotal }
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topOdeHaranya: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionOdeHealsTotal > 0 && it.lastKnownFaction == Faction.HARANYA.value }
        .sortedByDescending { it.sessionOdeHealsTotal }
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())
  val topOdeNuia: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionOdeHealsTotal > 0 && it.lastKnownFaction == Faction.NUIA.value }
        .sortedByDescending { it.sessionOdeHealsTotal }
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())
  val topOdePirate: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cards ->
      cards.filter { it.isRealPlayer && it.sessionOdeHealsTotal > 0 && it.lastKnownFaction == Faction.PIRATE.value }
        .sortedByDescending { it.sessionOdeHealsTotal }
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  /**
   * Compares average charm totals between raid members and opposition.
   * Returns a map with "Our Raid" and "Opposition" as keys.
   */

  // three-way compare
  val factionCharmComparisonAll: StateFlow<Map<String, Float>> = cardSnapshots
    .map {
      val totals = aggregateSessionLongByFaction({ it.sessionCharmTotal })
      mapOf(
        Faction.HARANYA.value to (totals[Faction.HARANYA] ?: 0f),
        Faction.NUIA.value to (totals[Faction.NUIA] ?: 0f),
        Faction.PIRATE.value to (totals[Faction.PIRATE] ?: 0f)
      )
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyMap())

  val factionSilenceComparisonAll: StateFlow<Map<String, Float>> = cardSnapshots
    .map {
      val totals = aggregateSessionLongByFaction({ it.sessionSilenceTotal })
      mapOf(
        Faction.HARANYA.value to (totals[Faction.HARANYA] ?: 0f),
        Faction.NUIA.value to (totals[Faction.NUIA] ?: 0f),
        Faction.PIRATE.value to (totals[Faction.PIRATE] ?: 0f)
      )
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyMap())

  val factionDistressComparisonAll: StateFlow<Map<String, Float>> = cardSnapshots
    .map {
      val totals = aggregateSessionLongByFaction({ it.sessionDistressTotal })
      mapOf(
        Faction.HARANYA.value to (totals[Faction.HARANYA] ?: 0f),
        Faction.NUIA.value to (totals[Faction.NUIA] ?: 0f),
        Faction.PIRATE.value to (totals[Faction.PIRATE] ?: 0f)
      )
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyMap())

  val factionTigerStrikeComparisonAll: StateFlow<Map<String, Float>> = cardSnapshots
    .map {
      val totals = aggregateSessionLongByFaction({ it.sessionTigerStrikeTotal })
      mapOf(
        Faction.HARANYA.value to (totals[Faction.HARANYA] ?: 0f),
        Faction.NUIA.value to (totals[Faction.NUIA] ?: 0f),
        Faction.PIRATE.value to (totals[Faction.PIRATE] ?: 0f)
      )
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyMap())

  val factionFreezeComparisonAll: StateFlow<Map<String, Float>> = cardSnapshots
    .map {
      val totals = aggregateSessionLongByFaction({ it.sessionFreezeTotal })
      mapOf(
        Faction.HARANYA.value to (totals[Faction.HARANYA] ?: 0f),
        Faction.NUIA.value to (totals[Faction.NUIA] ?: 0f),
        Faction.PIRATE.value to (totals[Faction.PIRATE] ?: 0f)
      )
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyMap())

  val factionTripsComparisonAll: StateFlow<Map<String, Float>> = cardSnapshots
    .map {
      val totals = aggregateSessionLongByFaction({ it.sessionTripsTotal })
      mapOf(
        Faction.HARANYA.value to (totals[Faction.HARANYA] ?: 0f),
        Faction.NUIA.value to (totals[Faction.NUIA] ?: 0f),
        Faction.PIRATE.value to (totals[Faction.PIRATE] ?: 0f)
      )
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyMap())

  val factionBubblesComparisonAll: StateFlow<Map<String, Float>> = cardSnapshots
    .map {
      val totals = aggregateSessionLongByFaction({ it.sessionBubblesTotal })
      mapOf(
        Faction.HARANYA.value to (totals[Faction.HARANYA] ?: 0f),
        Faction.NUIA.value to (totals[Faction.NUIA] ?: 0f),
        Faction.PIRATE.value to (totals[Faction.PIRATE] ?: 0f)
      )
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyMap())

  val factionBracingsComparisonAll: StateFlow<Map<String, Float>> = cardSnapshots
    .map {
      val totals = aggregateSessionLongByFaction({ it.sessionBracingsTotal })
      mapOf(
        Faction.HARANYA.value to (totals[Faction.HARANYA] ?: 0f),
        Faction.NUIA.value to (totals[Faction.NUIA] ?: 0f),
        Faction.PIRATE.value to (totals[Faction.PIRATE] ?: 0f)
      )
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyMap())

  val factionShieldStripComparisonAll: StateFlow<Map<String, Float>> = cardSnapshots
    .map {
      val totals = aggregateSessionLongByFaction({ it.sessionShieldStripTotal })
      mapOf(
        Faction.HARANYA.value to (totals[Faction.HARANYA] ?: 0f),
        Faction.NUIA.value to (totals[Faction.NUIA] ?: 0f),
        Faction.PIRATE.value to (totals[Faction.PIRATE] ?: 0f)
      )
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyMap())

  val factionWeaponDisablesComparisonAll: StateFlow<Map<String, Float>> = cardSnapshots
    .map {
      val totals = aggregateSessionLongByFaction({ it.sessionWeaponDisablesTotal })
      mapOf(
        Faction.HARANYA.value to (totals[Faction.HARANYA] ?: 0f),
        Faction.NUIA.value to (totals[Faction.NUIA] ?: 0f),
        Faction.PIRATE.value to (totals[Faction.PIRATE] ?: 0f)
      )
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyMap())

  val factionPotionDisablesComparisonAll: StateFlow<Map<String, Float>> = cardSnapshots
    .map {
      val totals = aggregateSessionLongByFaction({ it.sessionPotionDisablesTotal })
      mapOf(
        Faction.HARANYA.value to (totals[Faction.HARANYA] ?: 0f),
        Faction.NUIA.value to (totals[Faction.NUIA] ?: 0f),
        Faction.PIRATE.value to (totals[Faction.PIRATE] ?: 0f)
      )
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyMap())

  val factionBdGliderComparisonAll: StateFlow<Map<String, Float>> = cardSnapshots
    .map {
      val totals = aggregateSessionLongByFaction({ it.sessionBdGliderTotal })
      mapOf(
        Faction.HARANYA.value to (totals[Faction.HARANYA] ?: 0f),
        Faction.NUIA.value to (totals[Faction.NUIA] ?: 0f),
        Faction.PIRATE.value to (totals[Faction.PIRATE] ?: 0f)
      )
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyMap())

  val factionCrystalWingsComparisonAll: StateFlow<Map<String, Float>> = cardSnapshots
    .map {
      val totals = aggregateSessionLongByFaction({ it.sessionCrystalWingsTotal })
      mapOf(
        Faction.HARANYA.value to (totals[Faction.HARANYA] ?: 0f),
        Faction.NUIA.value to (totals[Faction.NUIA] ?: 0f),
        Faction.PIRATE.value to (totals[Faction.PIRATE] ?: 0f)
      )
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyMap())

  val factionGliderDisablesComparisonAll: StateFlow<Map<String, Float>> = cardSnapshots
    .map {
      val totals = aggregateSessionLongByFaction({ it.sessionGliderDisablesTotal })
      mapOf(
        Faction.HARANYA.value to (totals[Faction.HARANYA] ?: 0f),
        Faction.NUIA.value to (totals[Faction.NUIA] ?: 0f),
        Faction.PIRATE.value to (totals[Faction.PIRATE] ?: 0f)
      )
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyMap())

  val factionProvokedComparisonAll: StateFlow<Map<String, Float>> = cardSnapshots
    .map {
      val totals = aggregateSessionLongByFaction({ it.sessionProvokedTotal })
      mapOf(
        Faction.HARANYA.value to (totals[Faction.HARANYA] ?: 0f),
        Faction.NUIA.value to (totals[Faction.NUIA] ?: 0f),
        Faction.PIRATE.value to (totals[Faction.PIRATE] ?: 0f)
      )
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyMap())

  val factionDamageComparisonAll: StateFlow<Map<String, Float>> = cardSnapshots
    .map {
      val totals = aggregateSessionLongByFaction({ it.sessionDamageTotal })
      mapOf(
        Faction.HARANYA.value to (totals[Faction.HARANYA] ?: 0f),
        Faction.NUIA.value to (totals[Faction.NUIA] ?: 0f),
        Faction.PIRATE.value to (totals[Faction.PIRATE] ?: 0f)
      )
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyMap())

  val factionHealsComparisonAll: StateFlow<Map<String, Float>> = cardSnapshots
    .map {
      val totals = aggregateSessionLongByFaction({ it.sessionHealTotal })
      mapOf(
        Faction.HARANYA.value to (totals[Faction.HARANYA] ?: 0f),
        Faction.NUIA.value to (totals[Faction.NUIA] ?: 0f),
        Faction.PIRATE.value to (totals[Faction.PIRATE] ?: 0f)
      )
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyMap())

  val factionCCComparisonAll: StateFlow<Map<String, Float>> = cardSnapshots
    .map {
      val totals = aggregateSessionLongByFaction({ it.sessionCCTotal })
      mapOf(
        Faction.HARANYA.value to (totals[Faction.HARANYA] ?: 0f),
        Faction.NUIA.value to (totals[Faction.NUIA] ?: 0f),
        Faction.PIRATE.value to (totals[Faction.PIRATE] ?: 0f)
      )
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyMap())

  // PvP performance score pumps (one per faction)
  val topPerformanceHaranya: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cardList ->
      cardList
        .filter { it.isRealPlayer && it.lastKnownFaction == Faction.HARANYA.value && it.pvpPerformancePoints() > 0 }
        .sortedByDescending { it.pvpPerformancePoints() }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topPerformanceNuia: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cardList ->
      cardList
        .filter { it.isRealPlayer && it.lastKnownFaction == Faction.NUIA.value && it.pvpPerformancePoints() > 0 }
        .sortedByDescending { it.pvpPerformancePoints() }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val topPerformancePirate: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { cardList ->
      cardList
        .filter { it.isRealPlayer && it.lastKnownFaction == Faction.PIRATE.value && it.pvpPerformancePoints() > 0 }
        .sortedByDescending { it.pvpPerformancePoints() }
        .take(100)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyList())

  val buildCountsHaranya: StateFlow<Map<String, Int>> = cardSnapshots
    .map {
      it
        .filter { it.isRealPlayer && Faction.fromString(it.lastKnownFaction) == Faction.HARANYA && it.hasPvPParticipation() }
        .groupingBy { it.currentBuild }
        .eachCount()
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyMap())

  val buildCountsNuia: StateFlow<Map<String, Int>> = cardSnapshots
    .map {
      it
        .filter { it.isRealPlayer && Faction.fromString(it.lastKnownFaction) == Faction.NUIA && it.hasPvPParticipation() }
        .groupingBy { it.currentBuild }
        .eachCount()
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyMap())

  val buildCountsPirate: StateFlow<Map<String, Int>> = cardSnapshots
    .map {
      it
        .filter { it.isRealPlayer && Faction.fromString(it.lastKnownFaction) == Faction.PIRATE && it.hasPvPParticipation() }
        .groupingBy { it.currentBuild }
        .eachCount()
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyMap())


  // two-way compare (maybe deprecated later)
  val factionCharmComparison: StateFlow<Map<String, Float>> = cardSnapshots
    .map {
      val totals = aggregateSessionLongByFaction({ it.sessionCharmTotal })
      val playerFaction = Faction.fromString(RFConfig.state.value.playerFaction)
      val our = totals[playerFaction] ?: 0f
      val opposition = totals.filterKeys { it != playerFaction }.values.sum()
      mapOf("Our Faction" to our, "Opposition" to opposition)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyMap())

  val factionSilenceComparison: StateFlow<Map<String, Float>> = cardSnapshots
    .map {
      val totals = aggregateSessionLongByFaction({ it.sessionSilenceTotal })
      val playerFaction = Faction.fromString(RFConfig.state.value.playerFaction)
      val our = totals[playerFaction] ?: 0f
      val opposition = totals.filterKeys { it != playerFaction }.values.sum()
      mapOf("Our Faction" to our, "Opposition" to opposition)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.Eagerly, emptyMap())

  val factionDistressComparison: StateFlow<Map<String, Float>> = cardSnapshots
    .map {
      val totals = aggregateSessionLongByFaction({ it.sessionDistressTotal })
      val playerFaction = Faction.fromString(RFConfig.state.value.playerFaction)
      val our = totals[playerFaction] ?: 0f
      val opposition = totals.filterKeys { it != playerFaction }.values.sum()
      mapOf("Our Faction" to our, "Opposition" to opposition)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.WhileSubscribed(20000), emptyMap())

  // Lifetime session count for the current player (archived sessions + 1 if a session is active)
  private val _ownSessionCount = MutableStateFlow(0)
  val ownSessionCount: StateFlow<Int> = _ownSessionCount.asStateFlow()

  /**
   * Queries the archived session count for the current player and adds 1 if there is
   * an active recording session. Called on startup and after every archive step.
   */
  suspend fun refreshOwnSessionCount() {
    val playerName = RFConfig.state.value.playerName
    if (playerName.isBlank()) {
      _ownSessionCount.value = 0
      return
    }
    _ownSessionCount.value = getSessionCountForPlayer(playerName)
  }

  /**
   * Returns the total number of sessions for [playerName] (archived rows in
   * player_session_totals plus one if there is an active recording session for that player).
   */
  suspend fun getSessionCountForPlayer(playerName: String): Int {
    val archivedCount = RFDao.playerSessionDao.getSessionCountForPlayer(playerName)
    val hasActiveSession = RFConfig.state.value.lastSessionStart > 0L && RFConfig.state.value.playerName == playerName
    return archivedCount + if (hasActiveSession) 1 else 0
  }

  var activePets: StateFlow<List<PetCard>> = snapshotFlow { petCards.values.toList() }
    .sample(250L)
    .map { pets ->
      pets.filter { it.sessionDamageTotal > 0 || it.sessionDebuffTotal > 0 || it.sessionBreathCasts.isNotEmpty() || it.sessionRocketCasts.isNotEmpty() || it.recentDamageEvents.isNotEmpty() }
        .sortedByDescending { it.sessionDamageTotal }
        .take(50)
    }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  // Reactive snapshot of real (non-NPC) players, used by the Raid Caller overlay to render
  // faction-based dragon/riso usage, meta class breakdown, and coherence averages.
  val realPlayers: StateFlow<List<PlayerCard>> = cardSnapshots
    .map { list -> list.filter { it.isRealPlayer } }
    .distinctUntilChanged()
    .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

  fun getRankingFlow(category: CombatRankingCategory): StateFlow<List<PlayerCard>> {
    return when (category) {
      CombatRankingCategory.CHARMS -> topCharms
      CombatRankingCategory.SILENCES -> topSilences
      CombatRankingCategory.DISTRESSES -> topDistresses
      CombatRankingCategory.DEBUFFS -> topDebuff
      CombatRankingCategory.SONGS -> topSongs
      CombatRankingCategory.BUFFS -> topBuffs
      CombatRankingCategory.POTIONS -> topPotters
      CombatRankingCategory.GLIDERS -> topGliderGamers
      CombatRankingCategory.ITEMS -> topItemSkillCasters
      CombatRankingCategory.TIGER_STRIKES -> topTigerStrikes
      CombatRankingCategory.FREEZES -> topFreezes
      CombatRankingCategory.TRIPS -> topTrips
      CombatRankingCategory.BUBBLES -> topBubbles
      CombatRankingCategory.BRACINGS -> topBracings
      CombatRankingCategory.SHIELD_STRIP -> topShieldStrip
      CombatRankingCategory.WEAPON_DISABLES -> topWeaponDisables
      CombatRankingCategory.POTION_DISABLES -> topPotionDisables
      CombatRankingCategory.BD_GLIDER -> topBdGlider
      CombatRankingCategory.CRYSTAL_WINGS -> topCrystalWings
      CombatRankingCategory.GLIDER_DISABLES -> topGliderDisables
      CombatRankingCategory.PROVOKED -> topProvoked
      CombatRankingCategory.KILLS -> topKills
      CombatRankingCategory.COHERENCE_RENDER -> topCoherenceRender
      CombatRankingCategory.COHERENCE_RAID -> topCoherenceRaid
      CombatRankingCategory.COHERENCE_CLUMP -> topCoherenceClump
      // older gaps (10/05/26)
      CombatRankingCategory.DEATHS -> topDeaths
      CombatRankingCategory.DAMAGE_TAKEN -> topDamageTaken
      CombatRankingCategory.HEALS_RECEIVED -> topHealsReceived
      CombatRankingCategory.ODE_HEALS -> topHealsOde
      CombatRankingCategory.KILLS_KB -> topKillsKB
      // 08/04 + deep tranquility batch
      CombatRankingCategory.DEFIANCE -> topDefiance
      CombatRankingCategory.GARDEN_DEFIANCE -> topGardenDefiance
      CombatRankingCategory.PURGES -> topPurges
      CombatRankingCategory.SAC_DANCES -> topSacDances
      CombatRankingCategory.DEEP_TRANQUILITY -> topDeepTranquility
      // 08/13 batch
      CombatRankingCategory.DEEPEND_DEBUFF -> topDeependDebuff
      CombatRankingCategory.THROW_DAGGER -> topThrowDagger
      CombatRankingCategory.STUNS -> topStuns
      CombatRankingCategory.STAGGERS -> topStaggers
      CombatRankingCategory.PETRIFICATION -> topPetrification
      CombatRankingCategory.ABSORB_LIFEFORCE -> topAbsorbLifeforce
      CombatRankingCategory.CORROSIVE_BARRAGE -> topCorrosiveBarrage
      CombatRankingCategory.BLINDED_BY_CROWS -> topBlindedByCrows
      CombatRankingCategory.MIST_SUNDER -> topMistSunder
      CombatRankingCategory.REGULAR_SUNDER -> topRegularSunder
      CombatRankingCategory.IMPALE_IMMUNITY -> topImpaleImmunity
      CombatRankingCategory.PROTECTIVE_WINGS -> topProtectiveWings
      CombatRankingCategory.COURAGEOUS_ACTION -> topCourageousAction
      CombatRankingCategory.MANA_BARRIER -> topManaBarrier
      CombatRankingCategory.REVIVE -> topRevive
      // avoidance batch (10/05/26) — block/parry rankings already sort by mitigated HP first
      CombatRankingCategory.BLOCKS -> topBlocks
      CombatRankingCategory.PARRIES -> topParries
      CombatRankingCategory.EVADES -> topEvades
      CombatRankingCategory.IMMUNES -> topImmunes
      CombatRankingCategory.MISSES -> topMisses
      CombatRankingCategory.ABSORBS -> topAbsorbs
      CombatRankingCategory.DAMAGE_BLOCKED -> topBlocks
      CombatRankingCategory.DAMAGE_PARRIED -> topParries
      // Hit quality batch (10/11/26) — Damage (DPS)
      CombatRankingCategory.CRITS -> topCrits
      CombatRankingCategory.MAX_HIT -> topMaxHits
      CombatRankingCategory.AVERAGE_HIT -> topAverageHits
      // Healing hit quality (10/13/26) — excludes self-casts
      CombatRankingCategory.CRIT_HEALS -> topCritHeals
      CombatRankingCategory.MAX_HEAL -> topMaxHeals
      CombatRankingCategory.AVERAGE_HEAL -> topAverageHeals
      // ODE (Offensive Debuff Enhancement) stats — Songcraft triplet tracking (10/18/26)
      CombatRankingCategory.DISSONANCE_QUAKE -> topDissonanceQuake
      CombatRankingCategory.CRITICAL_DISCORD_AOE -> topCriticalDiscordAoE
      CombatRankingCategory.SHACKLE -> topShackle
      CombatRankingCategory.DISSONANCE_NON_AOE -> topDissonanceNonAoE
      CombatRankingCategory.CRITICAL_DISCORD_NON_AOE -> topCriticalDiscordNonAoE
      CombatRankingCategory.BATTLE_HYMN -> topBattleHymn
      CombatRankingCategory.BANISHMENT -> topBanishment
      CombatRankingCategory.BACKDRAFT -> topBackdraft
      CombatRankingCategory.MIST_RETRIBUTION -> topMistRetribution
      CombatRankingCategory.ENERVATED -> topEnervated
      CombatRankingCategory.ENERVATED_GALE -> topEnervatedGale
      CombatRankingCategory.ENERVATED_LIGHTNING -> topEnervatedLightning
    }
  }

  /* Raid Parties UI Subscriptions */
  private val raidFlows = mutableMapOf<Int, StateFlow<List<Party>>>()

  fun getRaidById(raidId: Int): StateFlow<List<Party>> {
    return raidFlows.getOrPut(raidId) {
      snapshotFlow { raids[raidId] ?: emptyList() }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())
    }
  }

}
