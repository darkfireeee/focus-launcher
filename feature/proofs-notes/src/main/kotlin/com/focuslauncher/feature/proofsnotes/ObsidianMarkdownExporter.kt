package com.focuslauncher.feature.proofsnotes

import com.focuslauncher.core.data.db.entity.NoteEntity
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Exports Focus Launcher notes to Obsidian-compatible Markdown (.md)
 * with YAML frontmatter and [[wikilinks]].
 */
object ObsidianMarkdownExporter {
    private val isoDate = DateTimeFormatter.ISO_LOCAL_DATE

    fun toObsidianMarkdown(
        note: NoteEntity,
        linkedGoalTitles: List<String> = emptyList(),
        linkedProofIds: List<String> = emptyList()
    ): String {
        val dateStr = Instant.ofEpochMilli(note.updatedAtMs)
            .atZone(ZoneId.systemDefault())
            .format(isoDate)
        val tags = if (note.isProofNote) "[focus-launcher, proof]" else "[focus-launcher, note]"

        return buildString {
            appendLine("---")
            appendLine("id: ${note.id}")
            appendLine("title: \"${note.title.replace("\"", "'")}\"")
            appendLine("updated: $dateStr")
            appendLine("tags: $tags")
            appendLine("---")
            appendLine()
            appendLine("# ${note.title}")
            appendLine()
            appendLine(note.markdownBody)
            if (linkedGoalTitles.isNotEmpty() || linkedProofIds.isNotEmpty()) {
                appendLine()
                appendLine("## Liens Système")
                linkedGoalTitles.forEach { appendLine("- Objectif : [[$it]]") }
                linkedProofIds.forEach { appendLine("- Preuve vérifiée : [[proof-$it]]") }
            }
        }
    }
}
