package com.example.kmptest.core.database

import androidx.room3.Room
import androidx.room3.RoomDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/** iOS / macOS 用: キャッシュなので Documents ではなく Caches に置く (iCloud バックアップの対象外) */
public fun pokemonDatabaseBuilder(): RoomDatabase.Builder<PokemonDatabase> =
    Room.databaseBuilder<PokemonDatabase>(
        name = cacheDirectory() + "/" + PokemonDatabase.FILE_NAME,
    )

@OptIn(ExperimentalForeignApi::class)
private fun cacheDirectory(): String {
    val url = NSFileManager.defaultManager.URLForDirectory(
        directory = NSCachesDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    return requireNotNull(url?.path) { "Caches ディレクトリが取得できませんでした" }
}
