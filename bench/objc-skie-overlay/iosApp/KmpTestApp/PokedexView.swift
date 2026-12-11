// objc-skie ブランチ版の Pokédex 画面。
// main (Swift export) 版の iosApp/KmpTestApp/PokedexView.swift と同じ画面を ObjC export + SKIE で書いたもの。
// 両方を並べて見比べると、Swift から見た API の違いが分かる。
import SwiftUI
import Shared

enum AppDependencies {
    // [SKIE] トップレベル関数がグローバル関数になる (SKIE 無しだと PokemonSdk_appleKt.createPokemonSdk())
    static let pokemonSdk = createPokemonSdk()
}

// MARK: - 一覧

struct PokedexView: View {
    @State private var viewModel = AppDependencies.pokemonSdk.pokemonListViewModel()
    // [SKIE] StateFlow の value が型付きで読める (SKIE 無しだと Any? になってキャストが必要)
    @State private var state: (any PokemonListState)?

    var body: some View {
        NavigationStack {
            Group {
                if let state {
                    content(for: state)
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
                //   Swift export 版は viewModel.state.asAsyncSequence() を自作の FlowObserver で回していた。
                //   SKIE には SwiftUI 用の Observing ビューもある (有効化には SKIE の設定が必要なのでここでは使っていない)
                for await newState in viewModel.state {
                    state = newState
                }
            }
        }
    }

    @ViewBuilder
    private func content(for state: any PokemonListState) -> some View {
        // [SKIE] onEnum(of:) で sealed interface を網羅 switch
        //   Swift export 版は state.sealedType() で、ケースの中身に .value を挟む必要があった
        switch onEnum(of: state) {
        case .loading:
            ProgressView()

        case .failure(let f):
            ContentUnavailableView {
                Label("読み込めませんでした", systemImage: "wifi.exclamationmark")
            } description: {
                Text(f.message)
            } actions: {
                Button("再試行") { viewModel.refresh() }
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
            .refreshable { viewModel.refresh() }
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
        .task(id: id) {
            do {
                // [SKIE] suspend fun → async throws (SKIE 無しだと completionHandler 版しか無い)
                detail = try await AppDependencies.pokemonSdk.pokemonDetail(id: id)
            } catch {
                // ObjC export の例外は NSError に包まれて届く。Kotlin の例外は kotlinException から取り出す
                //   Swift export 版は `catch let e as PokemonError` と型で直接 catch できた (ここは Swift export の方が素直)
                if let e = (error as NSError).kotlinException as? PokemonError {
                    errorMessage = e.message ?? "不明なエラー"
                } else {
                    errorMessage = "\(error)"
                }
            }
        }
    }
}
