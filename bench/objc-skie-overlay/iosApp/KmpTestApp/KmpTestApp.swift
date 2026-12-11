import SwiftUI

// objc-skie ブランチ版: Pokédex だけ。
// 「Swift export デモ」タブ (ContentView.swift) は Swift export 専用の API (sealedType() など) を使うので、このブランチには無い。
@main
struct KmpTestApp: App {
    var body: some Scene {
        WindowGroup {
            PokedexView()
        }
    }
}
