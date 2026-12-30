package com.example.data.local

import android.content.Context
import com.example.data.model.GroupingMode
import com.example.data.model.GroupingRemainderMode
import com.example.data.model.GroupingToolState
import com.example.data.model.ScorecardPlayer
import com.example.data.model.ScorecardSortMode
import com.example.data.model.ScorecardState
import com.example.data.model.ScorecardWinMode
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight on-device auto-save storage for Scorecard and Grouping Tool.
 * Uses org.json in SharedPreferences matching the existing app preferences pattern.
 */
object UtilityToolsPreferences {
    private const val PREFS_NAME = "party_games_prefs"
    private const val KEY_SCORECARD_JSON = "scorecard_last_session_v1"
    private const val KEY_GROUPING_JSON = "grouping_tool_last_session_v1"

    fun loadScorecard(context: Context): ScorecardState {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SCORECARD_JSON, null)
            ?: return ScorecardState()
        return deserializeScorecard(raw)
    }

    fun saveScorecard(context: Context, state: ScorecardState) {
        val json = serializeScorecard(state)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SCORECARD_JSON, json)
            .apply()
    }

    fun loadGroupingTool(context: Context): GroupingToolState {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_GROUPING_JSON, null)
            ?: return GroupingToolState()
        return deserializeGroupingTool(raw)
    }

    fun saveGroupingTool(context: Context, state: GroupingToolState) {
        val json = serializeGroupingTool(state)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GROUPING_JSON, json)
            .apply()
    }

    internal fun serializeScorecard(state: ScorecardState): String {
        val obj = JSONObject()
        val playersArr = JSONArray()
        state.players.forEach { p ->
            playersArr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
            })
        }
        obj.put("players", playersArr)
        obj.put("roundCount", state.roundCount.coerceAtLeast(1))
        if (state.targetScore != null) {
            obj.put("targetScore", state.targetScore)
        }
        if (state.targetRounds != null && state.targetRounds >= 1) {
            obj.put("targetRounds", state.targetRounds)
        }
        obj.put("winMode", state.winMode.wireValue)
        obj.put("sortMode", state.sortMode.wireValue)
        obj.put("fillZerosOnNextRound", state.fillZerosOnNextRound)

        val scoresObj = JSONObject()
        state.scores.forEach { (playerId, rounds) ->
            val roundsObj = JSONObject()
            rounds.forEach { (roundIdx, score) ->
                if (score != null) {
                    roundsObj.put(roundIdx.toString(), score)
                }
            }
            scoresObj.put(playerId, roundsObj)
        }
        obj.put("scores", scoresObj)
        return obj.toString()
    }

    internal fun deserializeScorecard(raw: String): ScorecardState {
        return try {
            val obj = JSONObject(raw)
            val players = mutableListOf<ScorecardPlayer>()
            val playersArr = obj.optJSONArray("players") ?: JSONArray()
            for (i in 0 until playersArr.length()) {
                val pObj = playersArr.optJSONObject(i) ?: continue
                val id = pObj.optString("id").trim()
                val name = pObj.optString("name").trim()
                if (id.isNotEmpty() && name.isNotEmpty()) {
                    players.add(ScorecardPlayer(id = id, name = name))
                }
            }
            val roundCount = obj.optInt("roundCount", 1).coerceAtLeast(1)
            val targetScore = if (obj.has("targetScore") && !obj.isNull("targetScore")) {
                obj.optInt("targetScore")
            } else {
                null
            }
            val targetRounds = if (obj.has("targetRounds") && !obj.isNull("targetRounds")) {
                obj.optInt("targetRounds").takeIf { it >= 1 }
            } else {
                null
            }
            val winMode = ScorecardWinMode.fromWire(obj.optString("winMode"))
            val sortMode = ScorecardSortMode.fromWire(obj.optString("sortMode"))
            val scores = mutableMapOf<String, Map<Int, Int?>>()
            val scoresObj = obj.optJSONObject("scores")
            if (scoresObj != null) {
                val keys = scoresObj.keys()
                while (keys.hasNext()) {
                    val playerId = keys.next()
                    val roundsObj = scoresObj.optJSONObject(playerId) ?: continue
                    val roundMap = mutableMapOf<Int, Int?>()
                    val rKeys = roundsObj.keys()
                    while (rKeys.hasNext()) {
                        val rKey = rKeys.next()
                        val rIdx = rKey.toIntOrNull() ?: continue
                        if (!roundsObj.isNull(rKey)) {
                            roundMap[rIdx] = roundsObj.optInt(rKey)
                        }
                    }
                    scores[playerId] = roundMap
                }
            }
            val fillZerosOnNextRound = obj.optBoolean("fillZerosOnNextRound", false)
            ScorecardState(
                players = players,
                roundCount = roundCount,
                scores = scores,
                targetScore = targetScore,
                targetRounds = targetRounds,
                winMode = winMode,
                sortMode = sortMode,
                fillZerosOnNextRound = fillZerosOnNextRound
            )
        } catch (_: Exception) {
            ScorecardState()
        }
    }

    internal fun serializeGroupingTool(state: GroupingToolState): String {
        val obj = JSONObject()
        obj.put("rawNamesText", state.rawNamesText)
        obj.put("mode", state.mode.wireValue)
        obj.put("value", state.value.coerceAtLeast(1))
        obj.put("remainderMode", state.remainderMode.wireValue)
        val groupsArr = JSONArray()
        state.groups.forEach { group ->
            val gArr = JSONArray()
            group.forEach { gArr.put(it) }
            groupsArr.put(gArr)
        }
        obj.put("groups", groupsArr)
        return obj.toString()
    }

    internal fun deserializeGroupingTool(raw: String): GroupingToolState {
        return try {
            val obj = JSONObject(raw)
            val rawNamesText = obj.optString("rawNamesText", "")
            val mode = GroupingMode.fromWire(obj.optString("mode"))
            val value = obj.optInt("value", 2).coerceAtLeast(1)
            val remainderMode = GroupingRemainderMode.fromWire(obj.optString("remainderMode"))
            val groups = mutableListOf<List<String>>()
            val groupsArr = obj.optJSONArray("groups") ?: JSONArray()
            for (i in 0 until groupsArr.length()) {
                val gArr = groupsArr.optJSONArray(i) ?: continue
                val members = mutableListOf<String>()
                for (j in 0 until gArr.length()) {
                    val m = gArr.optString(j).trim()
                    if (m.isNotEmpty()) members.add(m)
                }
                if (members.isNotEmpty()) groups.add(members)
            }
            GroupingToolState(
                rawNamesText = rawNamesText,
                mode = mode,
                value = value,
                remainderMode = remainderMode,
                groups = groups
            )
        } catch (_: Exception) {
            GroupingToolState()
        }
    }
}
