"""bench/results/results.csv を構成 × 規模の表にまとめる (同条件が複数回あれば中央値)。

  python3 bench/summarize.py bench/results/results.csv > bench/results/summary.md
"""

import csv
import statistics
import sys
from collections import defaultdict

ORDER = ["swift-export", "objc-2.5", "objc-skie", "objc-2.4"]
LABEL = {
    "swift-export": "Swift export (Kotlin 2.5.0)",
    "objc-2.5": "ObjC export (Kotlin 2.5.0)",
    "objc-skie": "ObjC export + SKIE (Kotlin 2.4.21)",
    "objc-2.4": "ObjC export (Kotlin 2.4.21)",
}

rows = [r for r in csv.DictReader(open(sys.argv[1], encoding="utf-8")) if r["status"] == "OK"]
groups = defaultdict(list)
for r in rows:
    groups[(r["config"], int(r["size"]), r["kind"])].append(r)

sizes = sorted({k[1] for k in groups})
configs = [c for c in ORDER if any(k[0] == c for k in groups)]


def med(rs, key):
    return statistics.median(float(r[key]) for r in rs)


print("# iOS ビルド時間の比較 (秒、同条件が複数回あれば中央値)\n")
print("- Gradle = Kotlin のビルド (Swift export は Swift ソース生成まで、SKIE は framework 内の Swift コンパイルまで含む)")
print("- Xcode = 最小アプリのビルド (Swift export は生成された Swift のコンパイルを含む)")
print("- 規模 = ダミーの公開 API ファイル数 (0 = 今の Pokédex + デモのみ)\n")

for kind, title in [("clean", "クリーンビルド"), ("incremental", "差分ビルド (Kotlin の関数の中身を 1 行変更)")]:
    print(f"## {title}\n")
    print("| 構成 | " + " | ".join(f"規模 {s}: 合計 (Gradle + Xcode)" for s in sizes) + " |")
    print("|---|" + "---|" * len(sizes))
    for c in configs:
        cells = []
        for s in sizes:
            rs = groups.get((c, s, kind))
            if not rs:
                cells.append("—")
            else:
                cells.append(f"**{med(rs, 'total_sec'):.0f}** ({med(rs, 'gradle_sec'):.0f} + {med(rs, 'xcode_sec'):.0f})")
        print(f"| {LABEL[c]} | " + " | ".join(cells) + " |")
    print()

print("## 成果物のサイズ (クリーンビルド後、MB)\n")
print("| 構成 | " + " | ".join(f"規模 {s}" for s in sizes) + " |")
print("|---|" + "---|" * len(sizes))
for c in configs:
    cells = []
    for s in sizes:
        rs = groups.get((c, s, "clean"))
        cells.append(f"{med(rs, 'artifact_kb') / 1024:.1f}" if rs else "—")
    print(f"| {LABEL[c]} | " + " | ".join(cells) + " |")

fails = [r for r in csv.DictReader(open(sys.argv[1], encoding="utf-8")) if r["status"] != "OK"]
if fails:
    print("\n## 失敗した計測\n")
    for r in fails:
        print(f"- {r['config']} 規模 {r['size']} {r['kind']}: {r['status']} (bench/results/logs/{r['config']}-size{r['size']}.log)")
