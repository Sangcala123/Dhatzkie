package com.example.game

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight persistent local storage for career stats, match history, loadout, and settings.
 */
class StatsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("ros_pinasarap_prefs", Context.MODE_PRIVATE)

    fun loadCareerStats(): CareerStats {
        val matchesArrayStr = prefs.getString(KEY_RECENT_MATCHES, "[]") ?: "[]"
        val matches = mutableListOf<MatchRecord>()
        try {
            val arr = JSONArray(matchesArrayStr)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                matches.add(
                    MatchRecord(
                        id = obj.optLong("id", i.toLong()),
                        timestampMs = obj.optLong("ts", 0L),
                        modeName = obj.optString("mode", "SOLO"),
                        rank = obj.optInt("rank", 24),
                        totalSurvivors = obj.optInt("total", 24),
                        kills = obj.optInt("kills", 0),
                        damage = obj.optInt("damage", 0),
                        survivalSec = obj.optInt("sec", 0),
                        weaponUsed = obj.optString("weapon", "M4A1"),
                    ),
                )
            }
        } catch (_: Exception) {
            // Keep empty list on corrupt JSON
        }
        return CareerStats(
            matchesPlayed = prefs.getInt(KEY_MATCHES, 0),
            wins = prefs.getInt(KEY_WINS, 0),
            totalKills = prefs.getInt(KEY_TOTAL_KILLS, 0),
            totalDamage = prefs.getInt(KEY_TOTAL_DAMAGE, 0),
            bestRank = prefs.getInt(KEY_BEST_RANK, 0),
            bestKillsInMatch = prefs.getInt(KEY_BEST_KILLS, 0),
            currentWinStreak = prefs.getInt(KEY_STREAK, 0),
            bestWinStreak = prefs.getInt(KEY_BEST_STREAK, 0),
            recentMatches = matches,
        )
    }

    fun recordMatch(record: MatchRecord): CareerStats {
        val current = loadCareerStats()
        val isWin = record.rank == 1
        val newMatches = current.matchesPlayed + 1
        val newWins = current.wins + if (isWin) 1 else 0
        val newStreak = if (isWin) current.currentWinStreak + 1 else 0
        val newBestStreak = maxOf(current.bestWinStreak, newStreak)
        val newBestRank = if (current.bestRank == 0) record.rank else minOf(current.bestRank, record.rank)
        val newBestKills = maxOf(current.bestKillsInMatch, record.kills)
        val updatedHistory = (listOf(record) + current.recentMatches).take(25)

        val arr = JSONArray()
        updatedHistory.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("ts", m.timestampMs)
                    put("mode", m.modeName)
                    put("rank", m.rank)
                    put("total", m.totalSurvivors)
                    put("kills", m.kills)
                    put("damage", m.damage)
                    put("sec", m.survivalSec)
                    put("weapon", m.weaponUsed)
                },
            )
        }

        prefs.edit()
            .putInt(KEY_MATCHES, newMatches)
            .putInt(KEY_WINS, newWins)
            .putInt(KEY_TOTAL_KILLS, current.totalKills + record.kills)
            .putInt(KEY_TOTAL_DAMAGE, current.totalDamage + record.damage)
            .putInt(KEY_BEST_RANK, newBestRank)
            .putInt(KEY_BEST_KILLS, newBestKills)
            .putInt(KEY_STREAK, newStreak)
            .putInt(KEY_BEST_STREAK, newBestStreak)
            .putString(KEY_RECENT_MATCHES, arr.toString())
            .apply()

        return CareerStats(
            matchesPlayed = newMatches,
            wins = newWins,
            totalKills = current.totalKills + record.kills,
            totalDamage = current.totalDamage + record.damage,
            bestRank = newBestRank,
            bestKillsInMatch = newBestKills,
            currentWinStreak = newStreak,
            bestWinStreak = newBestStreak,
            recentMatches = updatedHistory,
        )
    }

    fun resetCareerStats(): CareerStats {
        prefs.edit()
            .remove(KEY_MATCHES)
            .remove(KEY_WINS)
            .remove(KEY_TOTAL_KILLS)
            .remove(KEY_TOTAL_DAMAGE)
            .remove(KEY_BEST_RANK)
            .remove(KEY_BEST_KILLS)
            .remove(KEY_STREAK)
            .remove(KEY_BEST_STREAK)
            .remove(KEY_RECENT_MATCHES)
            .apply()
        return CareerStats()
    }

    fun loadSettings(): GameSettings = GameSettings(
        soundEnabled = prefs.getBoolean(KEY_SOUND, true),
        hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
        autoFire = prefs.getBoolean(KEY_AUTO_FIRE, true),
        aimAssist = prefs.getBoolean(KEY_AIM_ASSIST, true),
        largeControls = prefs.getBoolean(KEY_LARGE_CONTROLS, false),
    )

    fun saveSettings(settings: GameSettings) {
        prefs.edit()
            .putBoolean(KEY_SOUND, settings.soundEnabled)
            .putBoolean(KEY_HAPTICS, settings.hapticsEnabled)
            .putBoolean(KEY_AUTO_FIRE, settings.autoFire)
            .putBoolean(KEY_AIM_ASSIST, settings.aimAssist)
            .putBoolean(KEY_LARGE_CONTROLS, settings.largeControls)
            .apply()
    }

    fun loadSelectedSkin(): OperatorSkin {
        val name = prefs.getString(KEY_SKIN, OperatorSkin.SCOUT_OLIVE.name)
        return OperatorSkin.entries.firstOrNull { it.name == name } ?: OperatorSkin.SCOUT_OLIVE
    }

    fun saveSelectedSkin(skin: OperatorSkin) {
        prefs.edit().putString(KEY_SKIN, skin.name).apply()
    }

    fun loadSelectedPerk(): DropPerk {
        val name = prefs.getString(KEY_PERK, DropPerk.EXTRA_MEDKIT.name)
        return DropPerk.entries.firstOrNull { it.name == name } ?: DropPerk.EXTRA_MEDKIT
    }

    fun saveSelectedPerk(perk: DropPerk) {
        prefs.edit().putString(KEY_PERK, perk.name).apply()
    }

    fun loadSelectedMode(): GameMode {
        val name = prefs.getString(KEY_MODE, GameMode.SOLO.name)
        return GameMode.entries.firstOrNull { it.name == name } ?: GameMode.SOLO
    }

    fun saveSelectedMode(mode: GameMode) {
        prefs.edit().putString(KEY_MODE, mode.name).apply()
    }

    companion object {
        private const val KEY_MATCHES = "matches_played"
        private const val KEY_WINS = "wins"
        private const val KEY_TOTAL_KILLS = "total_kills"
        private const val KEY_TOTAL_DAMAGE = "total_damage"
        private const val KEY_BEST_RANK = "best_rank"
        private const val KEY_BEST_KILLS = "best_kills"
        private const val KEY_STREAK = "win_streak"
        private const val KEY_BEST_STREAK = "best_win_streak"
        private const val KEY_RECENT_MATCHES = "recent_matches_json"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_AUTO_FIRE = "auto_fire"
        private const val KEY_AIM_ASSIST = "aim_assist"
        private const val KEY_LARGE_CONTROLS = "large_controls"
        private const val KEY_SKIN = "selected_skin"
        private const val KEY_PERK = "selected_perk"
        private const val KEY_MODE = "selected_mode"
    }
}
