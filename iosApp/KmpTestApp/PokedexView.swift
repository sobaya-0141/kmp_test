// Pokédex 画面 (一覧 → 詳細)。
// Android 版 (androidApp/.../PokedexScreen.kt) と同じ Kotlin の PokemonSdk / PokemonListViewModel を使っている。
import SwiftUI
import Shared

/// Kotlin の PokemonSdk (中身は Metro の AppGraph) はアプリ全体で 1 つにする。
/// HttpClient や Room の DB はグラフ内でシングルトンなので、作り直すと二重に作られてしまう。
enum AppDependencies {
    static let pokemonSdk = createPokemonSdk()   // [✅ SE] appleMain のトップレベル関数
}

// MARK: - 一覧

struct PokedexView: View {
    // Kotlin のクラスをそのまま @State で持つ
    // ※ Kotlin 側の ViewModel に deinit 連動の仕組みは無いので、アプリ終了まで生きる前提の画面で使っている
    @State private var viewModel = AppDependencies.pokemonSdk.pokemonListViewModel()

    var body: some View {
        NavigationStack {
            // [❌ SE → SKIE] SKIE なら Observing(viewModel.state) { state in ... } と書けた。
            //   Swift export では StateFlow を AsyncSequence で回す FlowObserver (自作) で代用する
            FlowObserver(
                initial: viewModel.state.value,                    // [✅ SE / 旧SKIE] 型付きの .value
                sequence: { viewModel.state.asAsyncSequence() }    // [✅ SE / 旧SKIE] StateFlow → AsyncSequence
            ) { state in
                content(for: state)
            }
            .navigationTitle("Pokédex")
            .navigationDestination(for: Int32.self) { id in
                PokemonDetailView(id: id)
            }
        }
    }

    @ViewBuilder
    private func content(for state: any PokemonListState) -> some View {
        // [✅ SE / 旧SKIE] sealed interface → sealedType() で網羅 switch (SKIE なら onEnum(of: state))
        switch state.sealedType() {
        case .loading:
            ProgressView()

        case let .failure(f):
            ContentUnavailableView {
                Label("読み込めませんでした", systemImage: "wifi.exclamationmark")
            } description: {
                Text(f.value.message)
            } actions: {
                Button("再試行") { viewModel.refresh() }
            }

        case let .content(c):
            List {
                if let message = c.value.errorMessage {
                    Text("キャッシュを表示しています: \(message)")
                        .font(.footnote)
                        .foregroundStyle(.red)
                }
                // Kotlin の List<Pokemon> は Swift の [Pokemon] になる
                ForEach(c.value.pokemons, id: \.id) { pokemon in
                    NavigationLink(value: pokemon.id) {
                        PokemonRow(pokemon: pokemon)
                    }
                }
            }
            .refreshable {
                // refresh() は Kotlin 側で launch するだけ (完了を待たない)。進捗は state.isRefreshing で分かる
                viewModel.refresh()
            }
            .overlay(alignment: .top) {
                if c.value.isRefreshing { ProgressView().padding(.top, 8) }
            }
        }
    }
}

private struct PokemonRow: View {
    let pokemon: Pokemon

    var body: some View {
        HStack(spacing: 12) {
            AsyncImage(url: URL(string: pokemon.imageUrl)) { image in
                image.resizable().scaledToFit()
            } placeholder: {
                Color.secondary.opacity(0.1)
            }
            .frame(width: 56, height: 56)

            VStack(alignment: .leading) {
                Text(pokemon.name).font(.headline)
                // Kotlin の Int は Swift では Int32
                Text(String(format: "No.%03d", pokemon.id)).font(.caption).foregroundStyle(.secondary)
            }
        }
    }
}

// MARK: - 詳細

struct PokemonDetailView: View {
    let id: Int32

    @State private var detail: PokemonDetail?
    @State private var errorMessage: String?

    var body: some View {
        Group {
            if let detail {
                ScrollView {
                    VStack(spacing: 12) {
                        AsyncImage(url: URL(string: detail.imageUrl)) { image in
                            image.resizable().scaledToFit()
                        } placeholder: {
                            ProgressView()
                        }
                        .frame(width: 240, height: 240)

                        HStack {
                            ForEach(detail.types, id: \.self) { type in
                                Text(type)
                                    .padding(.horizontal, 12).padding(.vertical, 4)
                                    .background(.thinMaterial, in: Capsule())
                            }
                        }
                        Text("高さ \(detail.heightCm) cm / 重さ \(detail.weightKg, specifier: "%.1f") kg")
                    }
                    .padding()
                }
            } else if let errorMessage {
                ContentUnavailableView("読み込めませんでした", systemImage: "exclamationmark.triangle",
                                       description: Text(errorMessage))
            } else {
                ProgressView()
            }
        }
        .navigationTitle(detail.map { String(format: "No.%03d %@", $0.id, $0.name) } ?? "")
        .toolbar {
            Button("再取得") { Task { await load(forceRefresh: true) } }
        }
        .task(id: id) {
            await load(forceRefresh: false)
        }
    }

    private func load(forceRefresh: Bool) async {
        do {
            // [✅ SE / 旧SKIE] suspend fun → async throws
            // [❌ SE → SKIE] デフォルト引数が効かないので、Kotlin 側に
            //   pokemonDetail(id:) と pokemonDetail(id:forceRefresh:) の 2 つのオーバーロードを用意している
            detail = forceRefresh
                ? try await AppDependencies.pokemonSdk.pokemonDetail(id: id, forceRefresh: true)
                : try await AppDependencies.pokemonSdk.pokemonDetail(id: id)
            errorMessage = nil
        } catch let e as PokemonError {
            // [✅ SE] @Throws(PokemonError::class) を付けたので型付きで catch できる
            errorMessage = e.message ?? "不明なエラー"
        } catch is CancellationError {
            // 画面を閉じた (Task がキャンセルされた)
        } catch {
            errorMessage = "\(error)"
        }
    }
}
