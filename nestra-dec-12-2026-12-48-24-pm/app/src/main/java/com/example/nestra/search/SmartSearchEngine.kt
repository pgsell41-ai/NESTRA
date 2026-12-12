package com.example.nestra.search

import com.example.nestra.data.entities.DocumentEntity
import com.example.nestra.domain.model.ItemWithDetails
import com.example.nestra.domain.model.LocationNode
import com.example.nestra.domain.model.SearchHitDocument
import com.example.nestra.domain.model.SearchHitItem
import com.example.nestra.domain.model.SearchHitLocation
import com.example.nestra.domain.model.SearchResultBundle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SmartSearchEngine {

    private val stopWords = setOf(
        // English conversational words
        "where", "is", "are", "was", "were", "my", "the", "a", "an", "in", "inside",
        "on", "at", "to", "for", "of", "did", "i", "keep", "kept", "put", "store",
        "stored", "find", "show", "me", "what", "things", "items", "which", "box",
        "contains", "contain", "have", "has", "do",
        // Hinglish conversational words
        "mera", "meri", "mere", "kahan", "kaha", "kidhar", "hai", "hain", "kya",
        "rakha", "rakhi", "rakhe", "mein", "me", "par", "pe", "ke", "ka", "ki",
        "andar", "wala", "wali", "wale", "dhundo", "batao", "dikhao", "ko", "se"
    )

    fun extractTokens(rawQuery: String): List<String> {
        val cleaned = rawQuery.lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        val meaningful = cleaned.filter { it !in stopWords }
        return if (meaningful.isNotEmpty()) meaningful else cleaned
    }

    suspend fun search(
        rawQuery: String,
        items: List<ItemWithDetails>,
        documents: List<DocumentEntity>,
        locations: List<LocationNode>
    ): SearchResultBundle = withContext(Dispatchers.Default) {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) {
            return@withContext SearchResultBundle(
                query = "",
                normalizedTokens = emptyList(),
                items = emptyList(),
                documents = emptyList(),
                locations = emptyList()
            )
        }

        val tokens = extractTokens(trimmed)
        val fullPhrase = tokens.joinToString(" ")

        val matchedItems = items.mapNotNull { details ->
            scoreItem(details, fullPhrase, tokens)
        }.sortedWith(
            compareByDescending<SearchHitItem> { it.score }
                .thenByDescending { it.details.item.accessCount }
                .thenByDescending { it.details.item.updatedAt }
        )

        val matchedDocs = documents.mapNotNull { doc ->
            scoreDocument(doc, fullPhrase, tokens)
        }.sortedWith(
            compareByDescending<SearchHitDocument> { it.score }
                .thenByDescending { it.document.createdAt }
        )

        val matchedLocs = locations.mapNotNull { node ->
            scoreLocation(node, fullPhrase, tokens)
        }.sortedByDescending { it.score }

        SearchResultBundle(
            query = trimmed,
            normalizedTokens = tokens,
            items = matchedItems,
            documents = matchedDocs,
            locations = matchedLocs
        )
    }

    fun buildSuggestions(
        prefix: String,
        items: List<ItemWithDetails>,
        locations: List<LocationNode>,
        recentQueries: List<String>
    ): List<String> {
        val clean = prefix.trim().lowercase()
        val pool = linkedSetOf<String>()
        recentQueries.forEach { if (clean.isEmpty() || it.lowercase().contains(clean)) pool.add(it) }
        if (clean.isNotEmpty()) {
            items.forEach { details ->
                if (details.item.name.lowercase().contains(clean)) pool.add(details.item.name)
                details.item.tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { tag ->
                    if (tag.lowercase().contains(clean)) pool.add(tag)
                }
            }
            locations.forEach { node ->
                if (node.location.name.lowercase().contains(clean)) pool.add(node.location.name)
            }
        }
        return pool.take(8)
    }

    private fun scoreItem(
        details: ItemWithDetails,
        fullPhrase: String,
        tokens: List<String>
    ): SearchHitItem? {
        val item = details.item
        val name = item.name.lowercase()
        val desc = item.description.lowercase()
        val category = (details.category?.name ?: "").lowercase()
        val tags = item.tags.lowercase()
        val locationText = listOf(
            details.breadcrumb,
            item.roomName,
            item.storageLocationName,
            item.containerName
        ).joinToString(" ").lowercase()
        val notes = item.notes.lowercase()

        val combined = "$name $desc $category $tags $locationText $notes"
        if (tokens.isEmpty() || !tokens.all { combined.contains(it) }) {
            return null
        }

        var score = 0
        var primaryMatch = "Details"

        if (name == fullPhrase) {
            score += 200
            primaryMatch = "Exact Item Name"
        } else if (name.startsWith(fullPhrase)) {
            score += 140
            primaryMatch = "Item Name"
        } else if (name.contains(fullPhrase)) {
            score += 110
            primaryMatch = "Item Name"
        }

        tokens.forEach { token ->
            when {
                name.contains(token) -> {
                    score += 55
                    if (primaryMatch == "Details") primaryMatch = "Item Name"
                }
                tags.contains(token) -> {
                    score += 40
                    if (primaryMatch == "Details") primaryMatch = "Tags"
                }
                locationText.contains(token) -> {
                    score += 36
                    if (primaryMatch == "Details") primaryMatch = "Location"
                }
                category.contains(token) -> {
                    score += 30
                    if (primaryMatch == "Details") primaryMatch = "Category"
                }
                desc.contains(token) -> {
                    score += 22
                    if (primaryMatch == "Details") primaryMatch = "Description"
                }
                notes.contains(token) -> {
                    score += 16
                    if (primaryMatch == "Details") primaryMatch = "Notes"
                }
            }
        }

        if (item.isFavorite) score += 6
        return SearchHitItem(details = details, score = score, matchedField = primaryMatch)
    }

    private fun scoreDocument(
        doc: DocumentEntity,
        fullPhrase: String,
        tokens: List<String>
    ): SearchHitDocument? {
        val title = doc.title.lowercase()
        val category = doc.category.lowercase()
        val desc = doc.description.lowercase()
        val ocr = doc.extractedText.lowercase()
        val notes = doc.notes.lowercase()
        val combined = "$title $category $desc $ocr $notes"
        if (tokens.isEmpty() || !tokens.all { combined.contains(it) }) return null

        var score = 0
        var matchField = "Document"
        if (title == fullPhrase) {
            score += 180
            matchField = "Document Title"
        } else if (title.contains(fullPhrase)) {
            score += 100
            matchField = "Document Title"
        }

        tokens.forEach { token ->
            when {
                title.contains(token) -> {
                    score += 50
                    if (matchField == "Document") matchField = "Title"
                }
                ocr.contains(token) -> {
                    score += 35
                    if (matchField == "Document") matchField = "OCR Text"
                }
                category.contains(token) -> {
                    score += 25
                    if (matchField == "Document") matchField = "Category"
                }
                desc.contains(token) || notes.contains(token) -> {
                    score += 18
                }
            }
        }
        return SearchHitDocument(document = doc, score = score, matchedField = matchField)
    }

    private fun scoreLocation(
        node: LocationNode,
        fullPhrase: String,
        tokens: List<String>
    ): SearchHitLocation? {
        val name = node.location.name.lowercase()
        val crumb = node.breadcrumb.lowercase()
        val notes = node.location.notes.lowercase()
        val combined = "$name $crumb $notes"
        if (tokens.isEmpty() || !tokens.all { combined.contains(it) }) return null

        var score = 0
        if (name == fullPhrase) score += 160
        else if (name.contains(fullPhrase)) score += 90
        tokens.forEach { token ->
            if (name.contains(token)) score += 45
            else if (crumb.contains(token)) score += 25
            else if (notes.contains(token)) score += 12
        }
        return SearchHitLocation(node = node, score = score)
    }
}
