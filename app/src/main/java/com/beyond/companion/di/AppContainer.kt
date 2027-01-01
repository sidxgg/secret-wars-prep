package com.beyond.companion.di

import android.content.Context
import com.beyond.companion.data.local.BeyondDatabase
import com.beyond.companion.data.local.CatalogAssetLoader
import com.beyond.companion.data.remote.FirebaseAuthManager
import com.beyond.companion.data.remote.FirestoreSyncManager
import com.beyond.companion.data.remote.TmdbMetadataClient
import com.beyond.companion.data.repository.BeyondRepository

class AppContainer(context: Context) {
    private val database = BeyondDatabase.build(context)
    private val assetLoader = CatalogAssetLoader(context)
    private val authManager = FirebaseAuthManager(context)
    private val syncManager = FirestoreSyncManager(context)
    private val tmdbClient = TmdbMetadataClient()

    val repository: BeyondRepository = BeyondRepository(
        database = database,
        assetLoader = assetLoader,
        authManager = authManager,
        syncManager = syncManager,
        tmdbClient = tmdbClient
    )
}
