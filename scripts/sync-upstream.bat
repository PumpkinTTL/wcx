@echo off
REM 把上游 Johnny520/wcx 的更新合并进本地 dev 分支
REM 用法: scripts\sync-upstream.bat          (merge)
REM       scripts\sync-upstream.bat --rebase (rebase)

setlocal
cd /d "%~dp0.."

for /f "delims=" %%i in ('git rev-parse --abbrev-ref HEAD') do set BRANCH=%%i
echo ==^> 当前分支: %BRANCH%
if not "%BRANCH%"=="dev" (
    echo !! 请先切到 dev 分支: git checkout dev
    exit /b 1
)

for /f "delims=" %%i in ('git status --porcelain') do (
    echo !! 工作区有未提交改动，先 commit 或 stash
    git status --short
    exit /b 1
)

echo ==^> 拉取 upstream
git fetch upstream --tags
if errorlevel 1 exit /b 1

echo ==^> 合并 upstream/master
if "%~1"=="--rebase" (
    git rebase upstream/master
) else (
    git merge upstream/master --no-edit
)
if errorlevel 1 (
    echo !! 有冲突，解决后 git add . ^&^& git rebase --continue / git commit
    exit /b 1
)

echo.
echo ==^> 完成。检查无误后: git push origin dev
git log --oneline -5
endlocal
