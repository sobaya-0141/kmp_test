#!/usr/bin/env python3
"""`am instrument -w -r` の出力を JUnit XML に変換する。

使い方: instrument_to_junit.py <am instrument の出力> <junit.xml>
終了コード: 全テスト成功なら 0、失敗・エラー・テスト 0 件・クラッシュなら 1。
(adb shell の終了コードは当てにならないので、出力を見て判定する)
"""
import sys
import xml.etree.ElementTree as ET

# INSTRUMENTATION_STATUS_CODE の意味
START, OK, ERROR, FAILURE, IGNORED, ASSUMPTION = 1, 0, -1, -2, -3, -4


def parse(lines):
    tests, status, key = [], {}, None
    crashed = False
    for raw in lines:
        line = raw.rstrip("\n")
        if line.startswith("INSTRUMENTATION_STATUS: "):
            k, _, v = line[len("INSTRUMENTATION_STATUS: "):].partition("=")
            status[k] = v
            key = k
        elif line.startswith("INSTRUMENTATION_STATUS_CODE: "):
            code = int(line.split(": ", 1)[1])
            if code != START and "test" in status:
                tests.append((status.get("class", "?"), status["test"], code, status.get("stack", "")))
            status, key = {}, None
        elif line.startswith("INSTRUMENTATION_RESULT: shortMsg=") or line.startswith("INSTRUMENTATION_FAILED"):
            crashed = True
        elif line.startswith("INSTRUMENTATION_"):
            key = None
        elif key is not None:
            status[key] += "\n" + line  # stack などの複数行の値
    return tests, crashed


def main():
    src, dest = sys.argv[1], sys.argv[2]
    tests, crashed = parse(open(src, errors="replace"))
    failures = sum(1 for t in tests if t[2] in (FAILURE, ERROR))
    skipped = sum(1 for t in tests if t[2] in (IGNORED, ASSUMPTION))

    suite = ET.Element("testsuite", name="apksim", tests=str(len(tests)),
                       failures=str(failures), errors="0", skipped=str(skipped))
    for cls, name, code, stack in tests:
        case = ET.SubElement(suite, "testcase", classname=cls, name=name)
        if code in (FAILURE, ERROR):
            ET.SubElement(case, "failure", message=stack.splitlines()[0] if stack else "failed").text = stack
        elif code in (IGNORED, ASSUMPTION):
            ET.SubElement(case, "skipped")
    ET.ElementTree(suite).write(dest, encoding="utf-8", xml_declaration=True)

    print(f"テスト {len(tests)} 件 / 失敗 {failures} 件 / スキップ {skipped} 件")
    if crashed:
        print("インストルメンテーションが異常終了しました", file=sys.stderr)
    sys.exit(1 if crashed or failures or not tests else 0)


if __name__ == "__main__":
    main()
