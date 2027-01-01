package com.beyond.companion.data.export

import com.beyond.companion.domain.model.BeyondExportPayload
import com.beyond.companion.domain.model.ContentItem
import com.beyond.companion.domain.model.UserProgress
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object DataPortabilityManager {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun exportToJson(payload: BeyondExportPayload): String = json.encodeToString(payload)

    fun importFromJson(rawJson: String): Result<BeyondExportPayload> = runCatching {
        json.decodeFromString<BeyondExportPayload>(rawJson)
    }

    fun exportToCsv(
        catalog: List<ContentItem>,
        progressMap: Map<String, UserProgress>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("ContentID,Title,Year,Type,Universe,Phase,RelevanceTier,WatchStatus,PersonalRating,Favourite,CompletedAtMillis,Notes")
        for (item in catalog) {
            val p = progressMap[item.id]
            val row = listOf(
                item.id,
                item.title,
                item.releaseYear.toString(),
                item.contentType.displayName,
                item.universe.displayName,
                item.mcuPhase?.displayName ?: "",
                item.relevanceTier.displayName,
                p?.status?.displayName ?: "Not Started",
                p?.personalRating?.toString() ?: "",
                (p?.isFavourite == true).toString(),
                p?.completedAtMillis?.toString() ?: "",
                p?.notes ?: ""
            ).joinToString(",") { escapeCsv(it) }
            sb.appendLine(row)
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n')
        return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
    }
}
