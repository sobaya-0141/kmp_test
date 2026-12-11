// [❌ SE → SKIE] SwiftUI から Kotlin の StateFlow を観測する仕組み
//
// SKIE (ObjC export) には SwiftUI 用ヘルパーが付属していて、こう書けた:
//
//     Observing(viewModel.count) { count in
//         Text("\(count)")
//     }
//     // または
//     .collect(flow: viewModel.count, into: $count)
//
// Swift export にはこれが無い。そこで AsyncSequence (asAsyncSequence()) を
// .task で回して @State に流し込む小さな部品を自前で用意する。
//
// [❌ SE → SKIE] 本来こういう Swift コードは SKIE の「Swift code bundling」で
// Kotlin 側 (src/iosMain/swift) に置いて一緒に配布できたが、Swift export では
// アプリ側 (または別の Swift Package) に置く必要がある。

import SwiftUI
import Shared

/// StateFlow の現在値を初期値にして、以降の変化を購読する View。
/// - Parameters:
///   - initial: 最初に表示する値 (StateFlow の .value を渡す)
///   - sequence: flow.asAsyncSequence() を返すクロージャ
struct FlowObserver<Value, Seq: AsyncSequence, Content: View>: View where Seq.Element == Value {
    @State private var value: Value
    private let makeSequence: () -> Seq
    private let content: (Value) -> Content

    init(
        initial: Value,
        sequence: @escaping () -> Seq,
        @ViewBuilder content: @escaping (Value) -> Content
    ) {
        _value = State(initialValue: initial)
        self.makeSequence = sequence
        self.content = content
    }

    var body: some View {
        content(value)
            .task {
                // View が消えると .task がキャンセルされ、Kotlin 側の collect もキャンセルされる
                do {
                    for try await v in makeSequence() {
                        await MainActor.run { value = v }  // Kotlin 側は Dispatchers.Default で動く
                    }
                } catch {
                    // CancellationError など
                }
            }
    }
}
