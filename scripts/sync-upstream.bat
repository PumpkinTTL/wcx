@echo off
REM 把上游的更新合并进本地 master 分支
REM 用法: scripts\sync-upstream.bat              合并 upstream/dev（有新功能）
REM       scripts\sync-upstream.bat --stable     合并 upstream/master（正式版快照，更稳）
REM       scripts\sync-upstream.bat --rebase     用 rebase 代替 merge

setlocal
cd /d "%~dp0.."

set SOURCE=dev
set MODE=merge
for %%a in (%*) do (
    if "%%a"=="--rebase" set MODE=rebase
    if "%%a"=="--stable" set SOURCE=master
    if "%%a"=="--dev"    set SOURCE=dev
)

for /f "delims=" %%i in ('git rev-parse --abbrev-ref HEAD') do set BRANCH=%%i
echo ==^> 当前分支: %BRANCH%
if not "%BRANCH%"=="master" (
    echo !! 请先切到 master 分支: git checkout master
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

echo ==^> 合并 upstream/%SOURCE%
if "%MODE%"=="rebase" (
    git rebase upstream/%SOURCE%
) else (
    git merge upstream/%SOURCE% --no-edit
)
if errorlevel 1 (
    echo !! 有冲突，解决后:
    echo      merge : git add . ^&^& git commit
    echo      rebase: git add . ^&^& git rebase --continue
    exit /b 1
)

echo.
echo ==^> 完成。检查无误后: git push origin master
git log --oneline -5
endlocal
