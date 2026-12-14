import SwiftUI
import SwiftExportSample   // :sample:swiftexport (Swift export の検証用コード)

struct ContentView: View {
    // Kotlin の class をそのまま保持 (ViewModel 的に使う)
    @State private var vm = CounterViewModel()
    @State private var fetched: String = "-"
    @State private var wordList: [String] = []

    var body: some View {
        NavigationStack {
            List {
                Section("Basics") {
                    Text(greet(name: "iOS"))                          // [✅ SE / 旧SKIE] グローバル関数
                    Text(makeGreeting(name: "iOS", greeting: "Hi"))   // [❌ SE → SKIE] デフォルト引数の代わりにオーバーロード
                    Text("favorite: \(favoriteColor().label())")
                }

                Section("sealed -> switch") {
                    ForEach(Array(sampleStates().enumerated()), id: \.offset) { _, state in
                        // [✅ SE / 旧SKIE] SKIE なら onEnum(of: state)
                        switch state.sealedType() {
                        case .loading: Text("Loading…")
                        case let .success(s): Text("Success: \(s.value.items.joined(separator: ", "))")
                        case let .failure(f): Text("Failure: \(f.value.message)").foregroundStyle(.red)
                        }
                    }
                }

                Section("StateFlow を観測") {
                    // [❌ SE → SKIE] SKIE なら Observing(vm.count) { ... } で済む。自作の FlowObserver で代用
                    FlowObserver(
                        initial: vm.count.value,
                        sequence: { vm.count.asAsyncSequence() }
                    ) { count in
                        Text("count = \(count)").font(.title2.monospacedDigit())
                    }
                    HStack {
                        Button("+1") { vm.increment() }
                        Spacer()
                        Button("自動 Start") { vm.startAutoIncrement() }
                        Spacer()
                        Button("Stop") { vm.stopAutoIncrement() }
                    }
                    .buttonStyle(.borderless)
                }

                Section("suspend / Flow") {
                    Text("fetchUser: \(fetched)")
                    Text("words: \(wordList.joined(separator: " "))")
                }
            }
            .navigationTitle("Swift export")
            .task {
                // [✅ SE / 旧SKIE] suspend -> async。メインスレッド以外からでも呼べる
                if let u = try? await fetchUser(id: 42) {
                    fetched = u.name
                }
                // [✅ SE / 旧SKIE] Flow -> AsyncSequence
                do {
                    for try await w in words().asAsyncSequence() {
                        wordList.append(w)
                    }
                } catch {}
            }
        }
    }
}

#Preview {
    ContentView()
}
