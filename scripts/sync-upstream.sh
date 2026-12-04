#!/usr/bin/env sh
# 把上游 Johnny520/wcx 的更新合并进本地 dev 分支
#
# 用法:
#   ./scripts/sync-upstream.sh              # 合并 upstream/dev（上游活跃分支，推荐）
#   ./scripts/sync-upstream.sh --master     # 合并 upstream/master（上游发版快照）
#   ./scripts/sync-upstream.sh --rebase     # 用 rebase 代替 merge
#
# 前置: git remote add upstream https://github.com/Johnny520/wcx.git
set -e

REBASE=0
SOURCE="dev"
for arg in "$@"; do
    case "$arg" in
        --rebase) REBASE=1 ;;
        --master) SOURCE="master" ;;
        --dev)    SOURCE="dev" ;;
        *) echo "未知参数: $arg"; exit 1 ;;
    esac
done

cd "$(dirname "$0")/.."

echo "==> 当前分支: $(git rev-parse --abbrev-ref HEAD)"
if [ "$(git rev-parse --abbrev-ref HEAD)" != "dev" ]; then
    echo "!! 请先切到 dev 分支: git checkout dev"
    exit 1
fi

if [ -n "$(git status --porcelain)" ]; then
    echo "!! 工作区有未提交改动，先 commit 或 stash"
    git status --short
    exit 1
fi

echo "==> 拉取 upstream"
git fetch upstream --tags

TARGET="upstream/$SOURCE"
echo "==> $TARGET: $(git log --oneline -1 $TARGET)"

BEHIND=$(git rev-list --count dev..$TARGET)
if [ "$BEHIND" -eq 0 ]; then
    echo "==> 已是最新，无需合并"
    exit 0
fi
echo "==> 上游领先 $BEHIND 个提交"

if [ "$REBASE" -eq 1 ]; then
    echo "==> git rebase $TARGET"
    git rebase $TARGET
else
    echo "==> git merge $TARGET"
    git merge $TARGET --no-edit
fi

echo ""
echo "==> 完成。检查冲突后: git push origin dev"
git log --oneline -5
