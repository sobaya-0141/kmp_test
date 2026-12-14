# iOS ビルド時間の比較 (秒、同条件が複数回あれば中央値)

- Gradle = Kotlin のビルド (Swift export は Swift ソース生成まで、SKIE は framework 内の Swift コンパイルまで含む)
- Xcode = 最小アプリのビルド (Swift export は生成された Swift のコンパイルを含む)
- 規模 = ダミーの公開 API ファイル数 (0 = 今の Pokédex + デモのみ)

## クリーンビルド

| 構成 | 規模 0: 合計 (Gradle + Xcode) | 規模 200: 合計 (Gradle + Xcode) | 規模 600: 合計 (Gradle + Xcode) |
|---|---|---|---|
| Swift export (Kotlin 2.5.0) | **21** (12 + 9) | **46** (24 + 22) | **153** (53 + 100) |
| ObjC export (Kotlin 2.5.0) | **13** (7 + 6) | **18** (12 + 6) | **33** (26 + 7) |
| ObjC export + SKIE (Kotlin 2.4.21) | **15** (8 + 6) | **24** (17 + 7) | **49** (42 + 8) |

## 差分ビルド (Kotlin の関数の中身を 1 行変更)

| 構成 | 規模 0: 合計 (Gradle + Xcode) | 規模 200: 合計 (Gradle + Xcode) | 規模 600: 合計 (Gradle + Xcode) |
|---|---|---|---|
| Swift export (Kotlin 2.5.0) | **16** (10 + 7) | **60** (23 + 37) | **240** (52 + 187) |
| ObjC export (Kotlin 2.5.0) | **7** (5 + 2) | **13** (11 + 2) | **28** (26 + 3) |
| ObjC export + SKIE (Kotlin 2.4.21) | **8** (6 + 2) | **17** (15 + 2) | **33** (30 + 3) |

## 成果物のサイズ (クリーンビルド後、MB)

| 構成 | 規模 0 | 規模 200 | 規模 600 |
|---|---|---|---|
| Swift export (Kotlin 2.5.0) | 78.3 | 98.3 | 136.9 |
| ObjC export (Kotlin 2.5.0) | 77.6 | 92.2 | 121.5 |
| ObjC export + SKIE (Kotlin 2.4.21) | 70.6 | 109.8 | 186.7 |

## 失敗した計測

- objc-2.4 規模 0 warmup: FAIL_XCODE (bench/results/logs/objc-2.4-size0.log)
- objc-2.4 規模 200 warmup: FAIL_XCODE (bench/results/logs/objc-2.4-size200.log)
- objc-2.4 規模 600 warmup: FAIL_XCODE (bench/results/logs/objc-2.4-size600.log)
