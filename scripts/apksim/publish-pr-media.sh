#!/usr/bin/env bash
# 録画した GIF / MP4 を pr-media ブランチに置き、PR に 1 件だけのコメント (更新型) で貼る。
#
# GitHub の API では動画を PR コメントに添付できない (ブラウザでのアップロードのみ)。
# そこで GIF を専用ブランチに push し、その URL を画像として埋め込む。
# ?raw=true 付きの github.com の URL は、リポジトリを見られる人ならプライベートでも表示される。
#
# 必須の環境変数: GH_TOKEN, GITHUB_REPOSITORY, PR_NUMBER, HEAD_SHA, MEDIA_DIR(demo.gif と demo.mp4 のある場所)
# 任意: ARTIFACT_URL (actions/upload-artifact の artifact-url), TEST_RESULT (success / failure), RUN_URL
set -euo pipefail
: "${GH_TOKEN:?}" "${GITHUB_REPOSITORY:?}" "${PR_NUMBER:?}" "${HEAD_SHA:?}" "${MEDIA_DIR:?}"
BRANCH=${MEDIA_BRANCH:-pr-media}
short=${HEAD_SHA:0:7}
dest="pr/$PR_NUMBER/$short"
marker="<!-- apksim-demo -->"

work=$(mktemp -d)
git config --global user.name "github-actions[bot]"
git config --global user.email "41898282+github-actions[bot]@users.noreply.github.com"
remote="https://x-access-token:${GH_TOKEN}@github.com/${GITHUB_REPOSITORY}.git"

if git ls-remote --exit-code --heads "$remote" "$BRANCH" >/dev/null 2>&1; then
  git clone --quiet --depth 1 --branch "$BRANCH" "$remote" "$work"
else
  git init --quiet "$work"
  git -C "$work" checkout --quiet --orphan "$BRANCH"
  git -C "$work" remote add origin "$remote"
  echo "PR に貼る動作動画の置き場です (CI が自動で更新します)" > "$work/README.md"
fi

mkdir -p "$work/$dest"
for f in demo.gif demo.mp4; do
  if [ -f "$MEDIA_DIR/$f" ]; then cp "$MEDIA_DIR/$f" "$work/$dest/"; fi
done
git -C "$work" add -A
git -C "$work" commit --quiet -m "PR #$PR_NUMBER ($short) の動作動画"
for _ in 1 2 3; do
  if git -C "$work" push --quiet origin "$BRANCH"; then break; fi
  git -C "$work" pull --quiet --rebase origin "$BRANCH"
done

base="https://github.com/$GITHUB_REPOSITORY/blob/$BRANCH/$dest"
if [ "${TEST_RESULT:-success}" = success ]; then status="✅ シナリオ成功"; else status="❌ シナリオ失敗"; fi
body=$(cat <<EOF
$marker
### 📱 Android 動作動画 (apksim) — $status

対象コミット: $HEAD_SHA

<img src="$base/demo.gif?raw=true" width="300" alt="動作動画">

- [MP4 で見る]($base/demo.mp4?raw=true)
${ARTIFACT_URL:+- [ログ・スクリーンショット一式 (Artifact)]($ARTIFACT_URL)}
${RUN_URL:+- [ワークフローの実行結果]($RUN_URL)}

<sub>apksim (Android CLI の非公開の実験機能) でエミュレータを使わずに動かし、UI テストの中で画面を毎秒数枚保存して作っています。コマ送りに見えるのはそのためです。</sub>
EOF
)

existing=$(gh api "repos/$GITHUB_REPOSITORY/issues/$PR_NUMBER/comments" --paginate \
  --jq "[.[] | select(.body | startswith(\"$marker\"))][0].id // empty")
if [ -n "$existing" ]; then
  gh api --method PATCH "repos/$GITHUB_REPOSITORY/issues/comments/$existing" -f body="$body" >/dev/null
else
  gh api --method POST "repos/$GITHUB_REPOSITORY/issues/$PR_NUMBER/comments" -f body="$body" >/dev/null
fi
echo "PR #$PR_NUMBER にコメントしました"
