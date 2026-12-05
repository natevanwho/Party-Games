package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "custom_packs")
data class CustomPackEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val description: String,
    val mode: String, // "WORDS" or "QUESTIONS"
    val targetGame: String = "SHARED", // "IMPOSTER", "JUST_ONE", or "SHARED"
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "custom_prompt_items",
    foreignKeys = [
        ForeignKey(
            entity = CustomPackEntity::class,
            parentColumns = ["id"],
            childColumns = ["packId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("packId")]
)
data class CustomPromptItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val packId: Long,
    val category: String,
    val primaryText: String, // Secret word (WORDS) or main question (QUESTIONS)
    val imposterQuestionText: String = "" // Empty for WORDS, decoy question for QUESTIONS
)

@Entity(
    tableName = "pack_expansion_items",
    indices = [Index("packId")]
)
data class PackExpansionItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val packId: String, // Built-in pack ID e.g. "builtin_words_places"
    val mode: String, // "WORDS" or "QUESTIONS"
    val category: String,
    val primaryText: String,
    val imposterQuestionText: String = "",
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recent_players")
data class RecentPlayerEntity(
    @PrimaryKey
    val name: String,
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "pack_override_states")
data class PackOverrideStateEntity(
    @PrimaryKey
    val packId: String,
    val replaceBuiltInItems: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "played_prompts",
    indices = [Index("packId")]
)
data class PlayedPromptEntity(
    @PrimaryKey
    val promptKey: String,
    val packId: String,
    val playedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "pack_freshness")
data class PackFreshnessEntity(
    @PrimaryKey
    val packId: String,
    val lastRefreshedAt: Long = System.currentTimeMillis()
)

const val DEFAULT_GITHUB_REPO = "natevanwho/Party-Games"
const val DEFAULT_ROOM_RELAY_URL = "https://party-games-relay.natevanwho.workers.dev"
const val DEFAULT_GUEST_PWA_BASE_URL = "https://natevanwho.github.io/Party-Games/"

@Entity(tableName = "sync_preferences")
data class SyncPreferencesEntity(
    @PrimaryKey
    val id: Int = 1,
    val autoTopUpEnabled: Boolean = true,
    val defaultBatchSize: Int = 25,
    val lastAutoSyncAt: Long = 0L,
    val catalogSource: String = DEFAULT_GITHUB_REPO,
    val lastCatalogEtag: String = "",
    val lastCatalogVersion: String = "",
    val lastSyncedItemCount: Int = 0,
    val roomRelayUrl: String = DEFAULT_ROOM_RELAY_URL,
    val guestPwaBaseUrl: String = DEFAULT_GUEST_PWA_BASE_URL
)

