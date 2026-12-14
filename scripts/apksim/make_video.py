#!/usr/bin/env python3
"""ScreenRecorderRule (UI テスト) が保存した画面を MP4 と GIF にまとめる。

使い方: make_video.py <frames ディレクトリ> <出力ディレクトリ>
出力: demo.mp4 (PR からダウンロードして見る用) / demo.gif (PR コメントに埋め込む用) / last.png

各フレームは「次のフレームが撮れるまで」表示する (撮影間隔がばらついても実時間どおりになる)。
GIF は GitHub で表示できるように 9MB を超えたら解像度とフレームレートを下げて作り直す。
"""
import os
import shutil
import subprocess
import sys

GIF_LIMIT = 9 * 1024 * 1024


def run(*cmd):
    subprocess.run(cmd, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.PIPE)


def main():
    frames, out = sys.argv[1], sys.argv[2]
    os.makedirs(out, exist_ok=True)
    index = os.path.join(frames, "index.txt")
    rows = []
    if os.path.exists(index):
        for line in open(index):
            name, ts = line.split()
            rows.append((name, float(ts)))
    if len(rows) < 2:
        sys.exit(f"フレームが {len(rows)} 枚しかありません。{frames} に index.txt と PNG があるか確認してください")

    concat = os.path.join(frames, "concat.txt")
    with open(concat, "w") as f:
        for (name, ts), (_, nxt) in zip(rows, rows[1:]):
            f.write(f"file '{name}'\nduration {max(nxt - ts, 0.04):.3f}\n")
        f.write(f"file '{rows[-1][0]}'\nduration 1.0\nfile '{rows[-1][0]}'\n")

    mp4 = os.path.join(out, "demo.mp4")
    run("ffmpeg", "-y", "-f", "concat", "-safe", "0", "-i", concat,
        "-vf", "scale=540:-2,fps=15,format=yuv420p",
        "-c:v", "libx264", "-preset", "veryfast", "-crf", "28", "-movflags", "+faststart", mp4)

    gif = os.path.join(out, "demo.gif")
    for width, fps in ((360, 8), (300, 6), (240, 5)):
        run("ffmpeg", "-y", "-i", mp4, "-vf",
            f"fps={fps},scale={width}:-1:flags=lanczos,split[a][b];"
            "[a]palettegen=max_colors=128[p];[b][p]paletteuse=dither=bayer", gif)
        if os.path.getsize(gif) <= GIF_LIMIT:
            break

    shutil.copy(os.path.join(frames, rows[-1][0]), os.path.join(out, "last.png"))
    total = rows[-1][1] - rows[0][1]
    print(f"{len(rows)} 枚 / {total:.1f} 秒 (平均 {len(rows) / max(total, 0.1):.1f} fps)")
    print(f"{mp4} ({os.path.getsize(mp4) // 1024} KB), {gif} ({os.path.getsize(gif) // 1024} KB)")


if __name__ == "__main__":
    main()
