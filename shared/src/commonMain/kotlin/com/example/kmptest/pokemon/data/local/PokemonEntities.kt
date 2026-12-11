package com.example.kmptest.pokemon.data.local

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/** 一覧のキャッシュ */
@Entity(tableName = "pokemon")
internal data class PokemonEntity(
    @PrimaryKey val id: Int,
    val name: String,
)

/** 詳細のキャッシュ */
@Entity(tableName = "pokemon_detail")
internal data class PokemonDetailEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val heightCm: Int,
    val weightKg: Double,
    // TypeConverter を使わず、カンマ区切りの文字列で保存している ("grass,poison")
    val types: String,
)
