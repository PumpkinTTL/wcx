#!/usr/bin/env sh
# 把上游 Johnny520/wcx 的更新合并进本地 dev 分支
#
# 用法:
#   ./scripts/sync-upstream.sh          # 合并 upstream/master 到 dev
#   ./scripts/sync-upstream.sh --rebase # 用 rebase 代替 merge
#
# 前置: git remote add upstream https://github.com/Johnny520/wcx.git
set -e

REBASE=0
[ "$1" = "--rebase" ] && REBASE=1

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

echo "==> upstream/master: $(git log --oneline -1 upstream/master)"

BEHIND=$(git rev-list --count dev..upstream/master)
if [ "$BEHIND" -eq 0 ]; then
    echo "==> 已是最新，无需合并"
    exit 0
fi
echo "==> 上游领先 $BEHIND 个提交"

if [ "$REBASE" -eq 1 ]; then
    echo "==> git rebase upstream/master"
    git rebase upstream/master
else
    echo "==> git merge upstream/master"
    git merge upstream/master --no-edit
fi

echo ""
echo "==> 完成。检查冲突后: git push origin dev"
git log --oneline -5
