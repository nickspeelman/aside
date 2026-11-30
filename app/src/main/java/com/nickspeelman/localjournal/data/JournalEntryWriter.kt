package com.nickspeelman.localjournal.data

/** Shared creation path for every Aside capture surface. */
class JournalEntryWriter(
    private val repository: MoodRepository,
    private val onRatedCheckIn: suspend () -> Unit = {}
) {
    suspend fun create(rating: Int?, content: String): Long? {
        if (rating == null && content.isBlank()) return null
        return save(MoodInputParser.parseContent(rating, content))
    }

    suspend fun createCompact(input: String): Long? {
        if (input.isBlank()) return null
        return save(MoodInputParser.parse(input))
    }

    private suspend fun save(entry: MoodEntry): Long {
        val id = repository.insert(entry)
        if (entry.rating != null) onRatedCheckIn()
        return id
    }

    suspend fun attachContent(entryId: Int, content: String): Boolean {
        if (content.isBlank()) return true
        val existing = repository.getEntryById(entryId) ?: return false
        val parsed = MoodInputParser.parseContent(null, content)
        repository.update(existing.copy(note = parsed.note, hashtags = parsed.hashtags))
        return true
    }
}
