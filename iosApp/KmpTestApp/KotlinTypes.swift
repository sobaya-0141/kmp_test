// Kotlin の型に Swift 側で短い名前を付ける。
//
// [⚠️ SE] Swift export (Kotlin 2.5.0) の挙動:
//   shared/build.gradle.kts の configure(...) { rootPackage = ... } は、:shared が `api` で依存しているモジュール
//   (SwiftExportSample) にしか効かなかった。`implementation` で依存しているモジュール (feature / core:model) は、
//   moduleName は効くが rootPackage は無視され、型は ExportedKotlinPackages.com.example... の長い名前でしか参照できない。
//   feature モジュールを `api` にすれば短い名前になるが、それだと ViewModel のファクトリや UseCase の型まで
//   Swift に公開されてしまう (公開 API を絞る設計が崩れる) ので、Swift 側の typealias で対応している。
import PokemonListFeature
import PokemonDetailFeature
import PokemonModel

// :feature:pokemonlist
typealias PokemonListViewModel = ExportedKotlinPackages.com.example.kmptest.feature.pokemonlist.PokemonListViewModel
typealias PokemonListUiState = ExportedKotlinPackages.com.example.kmptest.feature.pokemonlist.PokemonListUiState

// :feature:pokemondetail
typealias PokemonDetailViewModel = ExportedKotlinPackages.com.example.kmptest.feature.pokemondetail.PokemonDetailViewModel
typealias PokemonDetailUiState = ExportedKotlinPackages.com.example.kmptest.feature.pokemondetail.PokemonDetailUiState

// :core:model
typealias Pokemon = ExportedKotlinPackages.com.example.kmptest.core.model.Pokemon
typealias PokemonDetail = ExportedKotlinPackages.com.example.kmptest.core.model.PokemonDetail
