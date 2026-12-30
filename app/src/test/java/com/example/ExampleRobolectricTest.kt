package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.UtilityToolsPreferences
import com.example.data.model.GroupingMode
import com.example.data.model.GroupingRemainderMode
import com.example.data.model.GroupingToolState
import com.example.data.model.ScorecardPlayer
import com.example.data.model.ScorecardSortMode
import com.example.data.model.ScorecardState
import com.example.data.model.ScorecardWinMode
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Party Games", appName)
  }

  @Test
  fun `scorecard preferences round trip preserves players, negative scores, target, and win mode`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val state = ScorecardState(
      players = listOf(
        ScorecardPlayer(id = "a", name = "Alex"),
        ScorecardPlayer(id = "b", name = "Sam"),
        ScorecardPlayer(id = "c", name = "Maya")
      ),
      roundCount = 3,
      scores = mapOf(
        "a" to mapOf(0 to 40, 1 to -10, 2 to 20),
        "b" to mapOf(0 to 30, 1 to 20),
        "c" to mapOf(0 to 15, 1 to -25)
      ),
      targetScore = 50,
      targetRounds = 4,
      winMode = ScorecardWinMode.LOWEST_WINS,
      sortMode = ScorecardSortMode.WINNING,
      fillZerosOnNextRound = true
    )

    val serialized = UtilityToolsPreferences.serializeScorecard(state)
    assertEquals(state, UtilityToolsPreferences.deserializeScorecard(serialized))

    UtilityToolsPreferences.saveScorecard(context, state)
    assertEquals(state, UtilityToolsPreferences.loadScorecard(context))
  }

  @Test
  fun `grouping tool preferences round trip preserves names, mode, value, remainder mode, and groups`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val state = GroupingToolState(
      rawNamesText = "Alex\nSam\nMaya\nZoe\nLiam",
      mode = GroupingMode.BY_GROUP_COUNT,
      value = 2,
      remainderMode = GroupingRemainderMode.LEAVE_REMAINDER,
      groups = listOf(
        listOf("Alex", "Sam"),
        listOf("Maya", "Zoe"),
        listOf("Liam")
      )
    )

    val serialized = UtilityToolsPreferences.serializeGroupingTool(state)
    assertEquals(state, UtilityToolsPreferences.deserializeGroupingTool(serialized))

    UtilityToolsPreferences.saveGroupingTool(context, state)
    assertEquals(state, UtilityToolsPreferences.loadGroupingTool(context))
  }
}
