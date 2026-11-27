package com.recetapp

import android.content.Context
import coil.ImageLoader
import coil.decode.SvgDecoder
import com.recetapp.data.local.DatabaseSeeder
import com.recetapp.data.local.RecetAppDatabase
import com.recetapp.data.repository.RecetAppRepository
import com.recetapp.data.storage.LocalFileStorage

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: RecetAppDatabase by lazy {
        RecetAppDatabase.create(appContext)
    }

    val fileStorage: LocalFileStorage by lazy {
        LocalFileStorage(appContext)
    }

    val repository: RecetAppRepository by lazy {
        RecetAppRepository(database = database, fileStorage = fileStorage)
    }

    val seeder: DatabaseSeeder by lazy {
        DatabaseSeeder(database = database)
    }

    val imageLoader: ImageLoader by lazy {
        ImageLoader.Builder(appContext)
            .components {
                add(SvgDecoder.Factory())
            }
            .build()
    }
}
