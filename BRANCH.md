# objc-skie ブランチ (比較用)

main ブランチ (Swift export) と同じ Kotlin コードを、**ObjC export + SKIE** で iOS に出す構成です。
`bench/setup-skie-branch.sh` が main から自動で作ります。手で編集する前提ではありません。

| | main | objc-skie |
|---|---|---|
| Kotlin | 2.5.0 | **2.4.21** (SKIE 0.10.16 が 2.5.0 未対応のため) |
| iOS への出し方 | Swift export → Swift Package | ObjC export → `Shared.framework` + SKIE 0.10.16 |
| iOS の最低バージョン | 18.0 | 17.0 (ObjC export なら 18 未満も可) |
| iOS アプリ | Pokédex + Swift export デモ | Pokédex のみ |

- `-Pkmptest.skie=false` を付けると SKIE を外した素の ObjC export になる (SKIE そのもののコストの切り分け用)
- iOS アプリ: `cd iosApp && xcodegen generate && open KmpTestApp.xcodeproj` (ビルド時に Gradle が framework を作る)
- `iosApp/KmpTestApp/PokedexView.swift` を main 版と見比べると、SKIE と Swift export の API の違いが分かる
