package com.foliopress.magazine.data

import com.foliopress.magazine.model.ReaderPreferences
import com.foliopress.magazine.model.normalized
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonParseException

internal data class ReaderDataBackup(
    val schemaVersion: Int,
    val exportedAt: Long,
    val readerPreferences: ReaderPreferences?,
    val readingStates: Map<String, LocalIssueReadingState>?
)

internal object ReaderDataBackupCodec {
    private const val CURRENT_SCHEMA_VERSION = 1
    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()

    fun encode(
        readerPreferences: ReaderPreferences,
        readingStates: Map<String, LocalIssueReadingState>
    ): String = gson.toJson(
        ReaderDataBackup(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            exportedAt = System.currentTimeMillis(),
            readerPreferences = readerPreferences,
            readingStates = readingStates
        )
    )

    fun decode(json: String): ReaderDataBackup {
        val backup = try {
            gson.fromJson(json, ReaderDataBackup::class.java)
        } catch (error: JsonParseException) {
            throw IllegalArgumentException("The selected file is not a valid FOLIO reader backup.", error)
        } ?: throw IllegalArgumentException("The selected file is empty.")

        require(backup.schemaVersion == CURRENT_SCHEMA_VERSION) {
            "This reader backup version is not supported."
        }
        require(backup.readerPreferences != null && backup.readingStates != null) {
            "The selected file is missing required reader data."
        }
        require(backup.readingStates.keys.none { it.isBlank() }) {
            "The selected file contains an invalid issue entry."
        }
        return backup.copy(
            readingStates = backup.readingStates.mapValues { (_, state) ->
                state.copy(
                    highlightedBlocks = state.highlightedBlocks.orEmpty(),
                    blockHighlightColors = state.blockHighlightColors.orEmpty(),
                    textHighlights = state.textHighlights.orEmpty().mapValues { (_, spans) ->
                        spans.orEmpty().map { span ->
                            span.copy(note = span.note.orEmpty(), tags = span.tags.orEmpty())
                        }
                    },
                    bookmarks = state.bookmarks.orEmpty().map { it.normalized() }
                )
            }
        )
    }
}
