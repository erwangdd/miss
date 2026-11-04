@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"

rem ---- 定位 git（PATH 未生效时回退到安装路径）----
set "GIT=git"
where git >nul 2>nul
if errorlevel 1 set "GIT=D:\1ruanjian\Git\cmd\git.exe"

echo ==========================================
echo    FuYunBoxUI  同步到 GitHub
echo ==========================================
echo.

"%GIT%" rev-parse --git-dir >nul 2>nul
if errorlevel 1 (
    echo [错误] 当前目录不是 Git 仓库
    goto :done
)

rem ---- 识别当前分支 ----
set "BRANCH="
for /f "usebackq delims=" %%i in (`"%GIT%" branch --show-current`) do set "BRANCH=%%i"
if "!BRANCH!"=="" (
    echo [错误] 无法识别当前分支（可能处于游离 HEAD 状态）
    goto :done
)
echo 当前分支: !BRANCH!
echo.

rem ---- 步骤 1：暂存 ----
echo [1/4] 暂存所有改动 ...
"%GIT%" add -A
if errorlevel 1 (
    echo [错误] git add 执行失败
    goto :done
)

rem ---- 步骤 2：提交 ----
echo [2/4] 检查并提交 ...
"%GIT%" diff --cached --quiet
if errorlevel 1 (
    "%GIT%" commit -m "auto sync %date% %time%" >nul
    if errorlevel 1 (
        echo [错误] 提交失败
        goto :done
    )
    echo        已生成新提交
) else (
    echo        没有新改动，跳过提交
)

rem ---- 步骤 3：统计未推送提交 ----
echo [3/4] 统计待推送提交 ...
set "NEED_PUSH=1"
set "TMPF=%TEMP%\fuyun_ahead_%RANDOM%.tmp"

"%GIT%" rev-parse --verify "origin/!BRANCH!" >nul 2>nul
if errorlevel 1 (
    echo        远程还没有 !BRANCH! 分支，将新建
) else (
    "%GIT%" rev-list --count "origin/!BRANCH!..HEAD" > "!TMPF!" 2>nul
    set "AHEAD=0"
    if exist "!TMPF!" set /p AHEAD=<"!TMPF!"
    if exist "!TMPF!" del "!TMPF!" >nul 2>nul
    if "!AHEAD!"=="0" (
        echo        没有需要推送的内容
        set "NEED_PUSH=0"
    ) else (
        echo        待推送 !AHEAD! 个提交
    )
)

if "!NEED_PUSH!"=="0" goto :summary

rem ---- 步骤 4：推送 ----
echo [4/4] 推送到 GitHub ...
"%GIT%" push -u origin "!BRANCH!"
if errorlevel 1 (
    echo [错误] 推送失败，请检查网络或 SSH 密钥
    goto :done
)
echo        推送成功

:summary
echo.
echo ---- 当前状态 ----
"%GIT%" status -sb
"%GIT%" log --oneline -3

:done
echo.
echo 按任意键关闭窗口 ...
pause >nul
endlocal
