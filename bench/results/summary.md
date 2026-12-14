# iOS ビルド時間の比較 (秒、同条件が複数回あれば中央値)

- Gradle = Kotlin のビルド (Swift export は Swift ソース生成まで、SKIE は framework 内の Swift コンパイルまで含む)
- Xcode = 最小アプリのビルド (Swift export は生成された Swift のコンパイルを含む)
- 規模 = ダミーの公開 API ファイル数 (0 = 今の Pokédex + デモのみ)

## クリーンビルド

| 構成 | 規模 0: 合計 (Gradle + Xcode) | 規模 200: 合計 (Gradle + Xcode) | 規模 600: 合計 (Gradle + Xcode) |
|---|---|---|---|
| Swift export (Kotlin 2.5.0) | **22** (12 + 10) | **47** (25 + 22) | **153** (54 + 99) |
| ObjC export (Kotlin 2.5.0) | **14** (7 + 6) | **24** (15 + 9) | **34** (27 + 7) |
| ObjC export + SKIE (Kotlin 2.4.21) | **16** (9 + 7) | **24** (18 + 7) | **45** (38 + 8) |
| ObjC export (Kotlin 2.4.21) | **14** (7 + 7) | **20** (14 + 7) | **35** (28 + 7) |

## 差分ビルド (Kotlin の関数の中身を 1 行変更)

| 構成 | 規模 0: 合計 (Gradle + Xcode) | 規模 200: 合計 (Gradle + Xcode) | 規模 600: 合計 (Gradle + Xcode) |
|---|---|---|---|
| Swift export (Kotlin 2.5.0) | **16** (10 + 6) | **43** (22 + 21) | **152** (53 + 99) |
| ObjC export (Kotlin 2.5.0) | **7** (5 + 2) | **14** (12 + 2) | **27** (24 + 3) |
| ObjC export + SKIE (Kotlin 2.4.21) | **8** (6 + 2) | **16** (14 + 2) | **30** (27 + 3) |
| ObjC export (Kotlin 2.4.21) | **7** (5 + 2) | **14** (11 + 3) | **26** (24 + 3) |

## 成果物のサイズ (クリーンビルド後、MB)

| 構成 | 規模 0 | 規模 200 | 規模 600 |
|---|---|---|---|
| Swift export (Kotlin 2.5.0) | 78.3 | 98.4 | 137.0 |
| ObjC export (Kotlin 2.5.0) | 77.6 | 92.2 | 121.5 |
| ObjC export + SKIE (Kotlin 2.4.21) | 70.7 | 109.9 | 186.6 |
| ObjC export (Kotlin 2.4.21) | 68.6 | 83.1 | 112.4 |
