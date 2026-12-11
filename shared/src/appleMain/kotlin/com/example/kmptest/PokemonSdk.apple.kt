package com.example.kmptest

import androidx.room3.Room
import com.example.kmptest.pokemon.data.local.PokemonDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/**
 * iOS / macOS 用の入口 (appleMain なので両方で使える)。
 *
 * [✅ SE] appleMain の public 関数も Swift export の対象になる。
 *   Swift: let sdk = createPokemonSdk()
 *   (androidMain の createPokemonSdk(context:) は Apple ターゲットに無いので Swift には出ない)
 */
fun createPokemonSdk(): PokemonSdk =
    buildPokemonSdk(
        Room.databaseBuilder<PokemonDatabase>(
            name = cacheDirectory() + "/" + PokemonDatabase.FILE_NAME,
        ),
    )

/** キャッシュなので Documents ではなく Caches に置く (iCloud バックアップの対象外) */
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
