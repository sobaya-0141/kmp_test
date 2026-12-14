// objc-skie ブランチ版の Pokédex 画面。
// main (Swift export) 版の iosApp/KmpTestApp/PokedexView.swift と同じ画面を ObjC export + SKIE で書いたもの。
// どちらも画面が触るのは Kotlin の ViewModel だけ。見比べると Swift から見た API の違いが分かる。
import SwiftUI
import Shared   // ObjC export では全モジュールが 1 つの framework に入るので import は 1 つ

enum AppDependencies {
    // [SKIE] トップレベル関数がグローバル関数になる (SKIE 無しだと AppGraph_appleKt.createAppGraph())
    static let appGraph = createAppGraph()
}

/// Kotlin の ViewModel を SwiftUI の画面の寿命に結び付ける (main 版と同じ)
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
    @State private var state: (any PokemonListUiState)?

    var body: some View {
        let viewModel = holder.viewModel
        NavigationStack {
            Group {
                if let state {
                    PokemonListContent(state: state, onRefresh: { viewModel.refresh() })
                } else {
                    ProgressView()
                }
            }
            .navigationTitle("Pokédex (SKIE)")
            .navigationDestination(for: Int32.self) { id in
                PokemonDetailView(id: id)
            }
            .task {
                // [SKIE] StateFlow がそのまま AsyncSequence として for await で回せる
                //   Swift export 版は viewModel.state.asAsyncSequence() を自作の FlowObserver で回している
                for await newState in viewModel.state {
                    state = newState
                }
            }
        }
    }
}

private struct PokemonListContent: View {
    let state: any PokemonListUiState
    let onRefresh: () -> Void

    var body: some View {
        // [SKIE] onEnum(of:) で sealed interface を網羅 switch
        //   Swift export 版は state.sealedType() で、ケースの中身に .value を挟む必要がある
        switch onEnum(of: state) {
        case .loading:
            ProgressView()

        case .failure(let f):
            ContentUnavailableView {
                Label("読み込めませんでした", systemImage: "wifi.exclamationmark")
            } description: {
                Text(f.message)
            } actions: {
                Button("再試行", action: onRefresh)
            }

        case .content(let c):
            List {
                if let message = c.errorMessage {
                    Text("キャッシュを表示しています: \(message)")
                        .font(.footnote)
                        .foregroundStyle(.red)
                }
                ForEach(c.pokemons, id: \.id) { pokemon in
                    NavigationLink(value: pokemon.id) {
                        PokemonRow(pokemon: pokemon)
                    }
                }
            }
            .refreshable { onRefresh() }
            .overlay(alignment: .top) {
                if c.isRefreshing { ProgressView().padding(.top, 8) }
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
                Text(String(format: "No.%03d", pokemon.id)).font(.caption).foregroundStyle(.secondary)
            }
        }
    }
}

// MARK: - 詳細

struct PokemonDetailView: View {
    @StateObject private var holder: ViewModelHolder<PokemonDetailViewModel>
    @State private var state: (any PokemonDetailUiState)?

    init(id: Int32) {
        _holder = StateObject(wrappedValue: ViewModelHolder(
            AppDependencies.appGraph.pokemonDetailViewModel(pokemonId: id),
            close: { $0.close() }
        ))
    }

    var body: some View {
        let viewModel = holder.viewModel
        Group {
            if let state {
                PokemonDetailContent(state: state)
            } else {
                ProgressView()
            }
        }
        .toolbar {
            Button("再取得") { viewModel.refresh() }
        }
        .task {
            for await newState in viewModel.state {
                state = newState
            }
        }
    }
}

private struct PokemonDetailContent: View {
    let state: any PokemonDetailUiState

    var body: some View {
        switch onEnum(of: state) {
        case .loading:
            ProgressView()

        case .failure(let f):
            ContentUnavailableView("読み込めませんでした", systemImage: "exclamationmark.triangle",
                                   description: Text(f.message))

        case .content(let c):
            let detail = c.detail
            ScrollView {
                VStack(spacing: 12) {
                    if c.isRefreshing { ProgressView() }
                    if let message = c.errorMessage {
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
