package com.unexus.voidcore.game

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.min

enum class NemesisSourceMode {
    GAME1_ARENA,
    GAME2_BASTION
}

data class NemesisProfile(
    val id: String,
    val callsign: String,
    val titleAr: String,
    val enemyType: EnemyType,
    val rank: Int,
    val stolenClass: HeroClass,
    val sourceMode: NemesisSourceMode,
    val kills: Int
)

data class NemesisHistoryEntry(
    val callsign: String,
    val titleAr: String,
    val enemyType: EnemyType,
    val rank: Int,
    val defeatedByPlayer: Boolean
)

/**
 * Persistent Cross-Game Rival ("The Nemesis System").
 * Any non-boss enemy that kills the player in Game 1 or destroys the Bastion in Game 2
 * is promoted to a persistent Nemesis (Rank 1..5) with a Stolen Class Trait.
 */
class NemesisSystem(private val context: Context) {

    companion object {
        private const val PREFS_NAME = "void_nemesis_v1"
        private const val KEY_ACTIVE = "active_nemesis_json"
        private const val KEY_HISTORY = "nemesis_history_json"

        private val CALLSIGNS = arrayOf(
            "VEX-09", "KHOR-04", "NYX-17", "DRAK-88",
            "ZED-31", "MORT-12", "RAZE-07", "VULK-55"
        )
    }

    var activeNemesis: NemesisProfile? = null
        private set

    private val historyList = ArrayList<NemesisHistoryEntry>(3)
    val recentHistory: List<NemesisHistoryEntry> get() = historyList

    init {
        load()
    }

    fun promoteKiller(
        enemyType: EnemyType,
        playerClass: HeroClass,
        sourceMode: NemesisSourceMode
    ): NemesisProfile? {
        if (enemyType == EnemyType.MINI_BOSS || enemyType == EnemyType.MEGA_BOSS) return null
        val cur = activeNemesis
        val promoted = if (cur != null && cur.enemyType == enemyType) {
            cur.copy(
                rank = min(5, cur.rank + 1),
                stolenClass = playerClass,
                sourceMode = sourceMode,
                kills = cur.kills + 1
            )
        } else {
            val hash = kotlin.math.abs(enemyType.ordinal * 31 + playerClass.ordinal * 17 + sourceMode.ordinal * 7)
            val callsign = CALLSIGNS[hash % CALLSIGNS.size]
            val title = if (sourceMode == NemesisSourceMode.GAME2_BASTION) {
                "محطّم الحصن"
            } else {
                "قاتل ${playerClass.nameAr}"
            }
            NemesisProfile(
                id = "${callsign}_${enemyType.name}",
                callsign = callsign,
                titleAr = title,
                enemyType = enemyType,
                rank = 1,
                stolenClass = playerClass,
                sourceMode = sourceMode,
                kills = 1
            )
        }
        activeNemesis = promoted
        save()
        return promoted
    }

    /**
     * Marks the active Nemesis as slain by the player, returning the Void Shards bounty.
     */
    fun recordVengeanceKill(): Int {
        val cur = activeNemesis ?: return 0
        val bounty = 180 + cur.rank * 90
        historyList.add(
            0,
            NemesisHistoryEntry(
                callsign = cur.callsign,
                titleAr = cur.titleAr,
                enemyType = cur.enemyType,
                rank = cur.rank,
                defeatedByPlayer = true
            )
        )
        while (historyList.size > 3) {
            historyList.removeAt(historyList.size - 1)
        }
        activeNemesis = null
        save()
        return bounty
    }

    fun hpMultiplier(rank: Int): Float = 3.2f + (rank - 1) * 1.15f
    fun speedMultiplier(rank: Int): Float = 1.12f + (rank - 1) * 0.06f

    fun stolenTraitLabelAr(cls: HeroClass): String = when (cls) {
        HeroClass.CYBER_VANGUARD -> "درع صد أمامي"
        HeroClass.PHANTOM_STRIKER -> "وميض خاطف"
        HeroClass.VOID_ARCANIST -> "حلقة صعق ساكنة"
        HeroClass.CHRONO_WEAVER -> "نبضة تباطؤ زمني"
        HeroClass.MECH_ARTIFICER -> "برج آلي دوّار"
        HeroClass.CRIMSON_REAPER -> "نبضة استنزاف"
    }

    private fun save() {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val cur = activeNemesis
        if (cur == null) {
            prefs.remove(KEY_ACTIVE)
        } else {
            val o = JSONObject()
            o.put("id", cur.id)
            o.put("callsign", cur.callsign)
            o.put("title", cur.titleAr)
            o.put("enemyType", cur.enemyType.name)
            o.put("rank", cur.rank)
            o.put("stolenClass", cur.stolenClass.name)
            o.put("sourceMode", cur.sourceMode.name)
            o.put("kills", cur.kills)
            prefs.putString(KEY_ACTIVE, o.toString())
        }

        val arr = JSONArray()
        for (h in historyList) {
            val o = JSONObject()
            o.put("callsign", h.callsign)
            o.put("title", h.titleAr)
            o.put("enemyType", h.enemyType.name)
            o.put("rank", h.rank)
            o.put("defeated", h.defeatedByPlayer)
            arr.put(o)
        }
        prefs.putString(KEY_HISTORY, arr.toString())
        prefs.apply()
    }

    private fun load() {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val activeRaw = prefs.getString(KEY_ACTIVE, null)
        if (activeRaw != null) {
            try {
                val o = JSONObject(activeRaw)
                val eType = EnemyType.entries.firstOrNull { it.name == o.optString("enemyType") }
                val sClass = HeroClass.entries.firstOrNull { it.name == o.optString("stolenClass") }
                val sMode = NemesisSourceMode.entries.firstOrNull { it.name == o.optString("sourceMode") } ?: NemesisSourceMode.GAME1_ARENA
                if (eType != null && sClass != null) {
                    activeNemesis = NemesisProfile(
                        id = o.optString("id"),
                        callsign = o.optString("callsign"),
                        titleAr = o.optString("title"),
                        enemyType = eType,
                        rank = o.optInt("rank", 1).coerceIn(1, 5),
                        stolenClass = sClass,
                        sourceMode = sMode,
                        kills = o.optInt("kills", 1)
                    )
                }
            } catch (_: Exception) {
            }
        }

        val histRaw = prefs.getString(KEY_HISTORY, null)
        if (histRaw != null) {
            try {
                val arr = JSONArray(histRaw)
                historyList.clear()
                for (i in 0 until min(3, arr.length())) {
                    val o = arr.optJSONObject(i) ?: continue
                    val eType = EnemyType.entries.firstOrNull { it.name == o.optString("enemyType") } ?: continue
                    historyList.add(
                        NemesisHistoryEntry(
                            callsign = o.optString("callsign"),
                            titleAr = o.optString("title"),
                            enemyType = eType,
                            rank = o.optInt("rank", 1),
                            defeatedByPlayer = o.optBoolean("defeated", true)
                        )
                    )
                }
            } catch (_: Exception) {
            }
        }
    }
}
