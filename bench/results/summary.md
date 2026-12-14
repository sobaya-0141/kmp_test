# iOS ビルド時間の比較 (秒、同条件が複数回あれば中央値)

- Gradle = Kotlin のビルド (Swift export は Swift ソース生成まで、SKIE は framework 内の Swift コンパイルまで含む)
- Xcode = 最小アプリのビルド (Swift export は生成された Swift のコンパイルを含む)
- 規模 = ダミーの公開 API ファイル数 (0 = 今の Pokédex + デモのみ)

## クリーンビルド

| 構成 | 規模 0: 合計 (Gradle + Xcode) | 規模 200: 合計 (Gradle + Xcode) | 規模 600: 合計 (Gradle + Xcode) |
|---|---|---|---|
| Swift export (Kotlin 2.5.0) | **20** (11 + 9) | **46** (24 + 22) | **152** (54 + 98) |
| ObjC export (Kotlin 2.5.0) | **13** (6 + 6) | **19** (12 + 7) | **34** (27 + 7) |
| ObjC export + SKIE (Kotlin 2.4.21) | **16** (9 + 7) | **24** (17 + 7) | **45** (38 + 7) |
| ObjC export (Kotlin 2.4.21) | **13** (6 + 7) | **19** (12 + 7) | **35** (28 + 7) |

## 差分ビルド (Kotlin の関数の中身を 1 行変更)

| 構成 | 規模 0: 合計 (Gradle + Xcode) | 規模 200: 合計 (Gradle + Xcode) | 規模 600: 合計 (Gradle + Xcode) |
|---|---|---|---|
| Swift export (Kotlin 2.5.0) | **15** (10 + 6) | **42** (22 + 20) | **158** (58 + 99) |
| ObjC export (Kotlin 2.5.0) | **8** (6 + 2) | **16** (14 + 2) | **29** (27 + 3) |
| ObjC export + SKIE (Kotlin 2.4.21) | **8** (6 + 2) | **18** (16 + 2) | **33** (30 + 3) |
| ObjC export (Kotlin 2.4.21) | **7** (6 + 2) | **16** (12 + 4) | **29** (26 + 3) |

## 成果物のサイズ (クリーンビルド後、MB)

| 構成 | 規模 0 | 規模 200 | 規模 600 |
|---|---|---|---|
| Swift export (Kotlin 2.5.0) | 78.3 | 98.3 | 136.9 |
| ObjC export (Kotlin 2.5.0) | 77.6 | 92.2 | 121.5 |
| ObjC export + SKIE (Kotlin 2.4.21) | 70.6 | 109.8 | 186.7 |
| ObjC export (Kotlin 2.4.21) | 68.5 | 83.1 | 112.3 |
