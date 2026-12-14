package com.example.kmptest.core.database

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/** 一覧のキャッシュ */
@Entity(tableName = "pokemon")
public data class PokemonEntity(
    @PrimaryKey val id: Int,
    val name: String,
)

/** 詳細のキャッシュ */
@Entity(tableName = "pokemon_detail")
public data class PokemonDetailEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val heightCm: Int,
    val weightKg: Double,
    // TypeConverter を使わず、カンマ区切りの文字列で保存している ("grass,poison")
    val types: String,
)
