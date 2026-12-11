import SwiftUI

@main
struct KmpTestApp: App {
    var body: some Scene {
        WindowGroup {
            TabView {
                Tab("Pokédex", systemImage: "list.bullet") {
                    PokedexView()
                }
                Tab("Swift export デモ", systemImage: "swift") {
                    ContentView()
                }
            }
        }
    }
}
