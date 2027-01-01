package com.beyond.companion.data.local

import android.content.Context
import com.beyond.companion.domain.model.CatalogMetadata
import com.beyond.companion.domain.model.ComicItem
import com.beyond.companion.domain.model.ContentItem
import kotlinx.serialization.json.Json

class CatalogAssetLoader(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
    }

    fun loadScreenCatalog(): List<ContentItem> {
        val raw = context.assets.open("catalog_screen.json").bufferedReader().use { it.readText() }
        return json.decodeFromString(raw)
    }

    fun loadComicsCatalog(): List<ComicItem> {
        val raw = context.assets.open("catalog_comics.json").bufferedReader().use { it.readText() }
        return json.decodeFromString(raw)
    }

    fun loadMetadata(): CatalogMetadata {
        val raw = context.assets.open("catalog_metadata.json").bufferedReader().use { it.readText() }
        return json.decodeFromString(raw)
    }
}
