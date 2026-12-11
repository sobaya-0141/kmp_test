// 計測用アプリの唯一の Swift ファイル。Swift export / ObjC export / SKIE のどれでもコンパイルできるように、
// 方式ごとに書き方が変わらない API (クラスの参照) だけを使う。
// アプリ側のコードを最小にして、「Kotlin を取り込むこと自体のコスト」を測るのが目的。
import SwiftUI
import Shared

@main
struct BenchApp: App {
    var body: some Scene {
        WindowGroup {
            Text(String(describing: PokemonSdk.self))
        }
    }
}
