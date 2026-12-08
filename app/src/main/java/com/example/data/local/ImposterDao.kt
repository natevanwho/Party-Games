package com.example.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class CustomPackWithItems(
    @Embedded val pack: CustomPackEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "packId"
    )
    val items: List<CustomPromptItemEntity>
)

@Dao
interface ImposterDao {
    @Transaction
    @Query("SELECT * FROM custom_packs ORDER BY createdAt DESC")
    fun observeCustomPacksWithItems(): Flow<List<CustomPackWithItems>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPack(pack: CustomPackEntity): Long

    @Update
    suspend fun updatePack(pack: CustomPackEntity)

    @Query("DELETE FROM custom_packs WHERE id = :packId")
    suspend fun deletePackById(packId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<CustomPromptItemEntity>)

    @Query("DELETE FROM custom_prompt_items WHERE packId = :packId")
    suspend fun deleteItemsByPackId(packId: Long)

    @Transaction
    suspend fun upsertPackWithItems(
        pack: CustomPackEntity,
        items: List<CustomPromptItemEntity>
    ): Long {
        val resolvedPackId = if (pack.id == 0L) {
            insertPack(pack)
        } else {
            updatePack(pack)
            deleteItemsByPackId(pack.id)
            pack.id
        }
        if (items.isNotEmpty()) {
            insertItems(items.map { it.copy(id = 0, packId = resolvedPackId) })
        }
        return resolvedPackId
    }

    @Query("SELECT * FROM pack_expansion_items ORDER BY addedAt ASC")
    fun observeAllPackExpansions(): Flow<List<PackExpansionItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPackExpansions(items: List<PackExpansionItemEntity>)

    @Query("DELETE FROM pack_expansion_items WHERE packId = :packId")
    suspend fun clearPackExpansions(packId: String)

    @Query("DELETE FROM pack_expansion_items WHERE id IN (:ids)")
    suspend fun deletePackExpansionsByIds(ids: List<Long>)

    @Query("SELECT * FROM pack_override_states")
    fun observePackOverrideStates(): Flow<List<PackOverrideStateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPackOverrideState(state: PackOverrideStateEntity)

    @Transaction
    suspend fun replaceBuiltInPackItems(
        packId: String,
        items: List<PackExpansionItemEntity>
    ) {
        clearPackExpansions(packId)
        if (items.isNotEmpty()) {
            insertPackExpansions(items)
            upsertPackOverrideState(
                PackOverrideStateEntity(
                    packId = packId,
                    replaceBuiltInItems = true,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    @Transaction
    suspend fun replaceCustomPackItems(
        packId: Long,
        items: List<CustomPromptItemEntity>
    ) {
        if (items.isEmpty()) return
        deleteItemsByPackId(packId)
        insertItems(items.map { it.copy(id = 0, packId = packId) })
    }

    @Query("SELECT * FROM recent_players ORDER BY lastUsedAt DESC LIMIT 18")
    fun observeRecentPlayers(): Flow<List<RecentPlayerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentPlayers(players: List<RecentPlayerEntity>)

    @Query("DELETE FROM recent_players WHERE LOWER(name) = LOWER(:name)")
    suspend fun deleteRecentPlayer(name: String)

    @Query("DELETE FROM recent_players")
    suspend fun clearRecentPlayers()

    // ==================== NO-REPEAT PLAYED HISTORY ====================

    @Query("SELECT promptKey FROM played_prompts")
    fun observePlayedPromptKeys(): Flow<List<String>>

    @Query("SELECT promptKey FROM played_prompts")
    suspend fun getPlayedPromptKeysSnapshot(): List<String>

    @Query("SELECT * FROM played_prompts ORDER BY playedAt ASC")
    fun observePlayedPrompts(): Flow<List<PlayedPromptEntity>>

    @Query("SELECT * FROM played_prompts ORDER BY playedAt ASC")
    suspend fun getPlayedPromptsSnapshot(): List<PlayedPromptEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayedPrompt(entity: PlayedPromptEntity)

    @Query("DELETE FROM played_prompts WHERE promptKey IN (:promptKeys)")
    suspend fun deletePlayedPromptsByKeys(promptKeys: List<String>)

    @Query("DELETE FROM played_prompts WHERE packId = :packId")
    suspend fun clearPlayedPromptsForPack(packId: String)

    @Query("DELETE FROM played_prompts")
    suspend fun clearAllPlayedPrompts()

    // ==================== PACK FRESHNESS & SYNC PREFS ====================

    @Query("SELECT * FROM pack_freshness")
    fun observePackFreshness(): Flow<List<PackFreshnessEntity>>

    @Query("SELECT * FROM pack_freshness")
    suspend fun getPackFreshnessSnapshot(): List<PackFreshnessEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPackFreshness(entity: PackFreshnessEntity)

    @Query("SELECT * FROM sync_preferences WHERE id = 1")
    fun observeSyncPreferences(): Flow<SyncPreferencesEntity?>

    @Query("SELECT * FROM sync_preferences WHERE id = 1")
    suspend fun getSyncPreferencesSnapshot(): SyncPreferencesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncPreferences(prefs: SyncPreferencesEntity)

    // ==================== WORKER SNAPSHOT QUERIES ====================

    @Transaction
    @Query("SELECT * FROM custom_packs ORDER BY createdAt DESC")
    suspend fun getCustomPacksWithItemsSnapshot(): List<CustomPackWithItems>

    @Query("SELECT * FROM pack_expansion_items ORDER BY addedAt ASC")
    suspend fun getAllPackExpansionsSnapshot(): List<PackExpansionItemEntity>

    @Query("SELECT * FROM pack_override_states")
    suspend fun getPackOverrideStatesSnapshot(): List<PackOverrideStateEntity>
}
