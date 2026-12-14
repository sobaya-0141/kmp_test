// Pokédex 画面 (一覧 → 詳細)。
// 画面が触るのは Kotlin の ViewModel (state を描画する / 操作を伝える) だけ。
// Android 版 (androidApp/.../PokedexScreen.kt) と同じ ViewModel を使っている。
import SwiftUI
import Shared                 // AppGraph / createAppGraph
import PokemonListFeature     // PokemonListViewModel / PokemonListUiState
import PokemonDetailFeature   // PokemonDetailViewModel / PokemonDetailUiState
import PokemonModel           // Pokemon / PokemonDetail

/// Kotlin の DI グラフ (AppGraph) はアプリ全体で 1 つにする。
/// HttpClient や Room の DB はグラフ内でシングルトンなので、作り直すと二重に作られてしまう。
enum AppDependencies {
    static let appGraph = createAppGraph()   // [✅ SE] appleMain のトップレベル関数
}

/// Kotlin の ViewModel を SwiftUI の画面の寿命に結び付ける。
/// @StateObject に包むことで「画面ごとに 1 回だけ作る」「画面が消えたら close() する」を保証する。
/// (View の struct は何度も作り直されるので、@State に直接入れると ViewModel が余分に作られてしまう)
final class ViewModelHolder<ViewModel>: ObservableObject {
    let viewModel: ViewModel
    private let close: (ViewModel) -> Void

    init(_ viewModel: ViewModel, close: @escaping (ViewModel) -> Void) {
        self.viewModel = viewModel
        self.close = close
    }

    deinit { close(viewModel) }
}

// MARK: - 一覧

struct PokedexView: View {
    @StateObject private var holder = ViewModelHolder(
        AppDependencies.appGraph.pokemonListViewModel(),
        close: { $0.close() }
    )

    var body: some View {
        let viewModel = holder.viewModel
        NavigationStack {
            // [❌ SE → SKIE] SKIE なら Observing(viewModel.state) { state in ... } と書けた。
            //   Swift export では StateFlow を AsyncSequence で回す FlowObserver (自作) で代用する
            FlowObserver(
                initial: viewModel.state.value,
                sequence: { viewModel.state.asAsyncSequence() }
            ) { state in
                PokemonListContent(state: state, onRefresh: { viewModel.refresh() })
            }
            .navigationTitle("Pokédex")
            .navigationDestination(for: Int32.self) { id in
                PokemonDetailView(id: id)
            }
        }
    }
}

private struct PokemonListContent: View {
    let state: any PokemonListUiState
    let onRefresh: () -> Void

    var body: some View {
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
                Button("再試行", action: onRefresh)
            }

        case let .content(c):
            List {
                if let message = c.value.errorMessage {
                    Text("キャッシュを表示しています: \(message)")
                        .font(.footnote)
                        .foregroundStyle(.red)
                }
                ForEach(c.value.pokemons, id: \.id) { pokemon in
                    NavigationLink(value: pokemon.id) {
                        PokemonRow(pokemon: pokemon)
                    }
                }
            }
            // refresh() は Kotlin 側で launch するだけ (完了を待たない)。進捗は isRefreshing で表示する
            .refreshable { onRefresh() }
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
    @StateObject private var holder: ViewModelHolder<PokemonDetailViewModel>

    init(id: Int32) {
        // StateObject(wrappedValue:) の中身は、この画面で最初の 1 回だけ評価される
        _holder = StateObject(wrappedValue: ViewModelHolder(
            AppDependencies.appGraph.pokemonDetailViewModel(pokemonId: id),
            close: { $0.close() }
        ))
    }

    var body: some View {
        let viewModel = holder.viewModel
        FlowObserver(
            initial: viewModel.state.value,
            sequence: { viewModel.state.asAsyncSequence() }
        ) { state in
            PokemonDetailContent(state: state)
        }
        .toolbar {
            Button("再取得") { viewModel.refresh() }
        }
    }
}

private struct PokemonDetailContent: View {
    let state: any PokemonDetailUiState

    var body: some View {
        switch state.sealedType() {
        case .loading:
            ProgressView()

        case let .failure(f):
            ContentUnavailableView("読み込めませんでした", systemImage: "exclamationmark.triangle",
                                   description: Text(f.value.message))

        case let .content(c):
            let detail = c.value.detail
            ScrollView {
                VStack(spacing: 12) {
                    if c.value.isRefreshing { ProgressView() }
                    if let message = c.value.errorMessage {
                        Text(message).font(.footnote).foregroundStyle(.red)
                    }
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
            .navigationTitle(String(format: "No.%03d %@", detail.id, detail.name))
        }
    }
}
