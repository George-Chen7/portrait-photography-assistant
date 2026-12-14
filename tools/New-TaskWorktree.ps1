[CmdletBinding(SupportsShouldProcess)]
param(
    [Parameter(Mandatory)]
    [ValidatePattern('^[a-z0-9][a-z0-9-]{0,39}$')]
    [string]$Task
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
[string]$root = Split-Path -Parent $PSScriptRoot
[string]$branch = "codex/$Task"
[string]$target = Join-Path $HOME ".codex/worktrees/$Task/portrait-photography-assistant"
[string]$base = git -C $root rev-parse --verify HEAD
if ($LASTEXITCODE -ne 0) { throw "无法读取基准提交，请检查 $root" }
[string[]]$changes = git -C $root -c core.quotePath=false status --porcelain --untracked-files=all
if ($LASTEXITCODE -ne 0) { throw "无法检查 $root 的基准文件" }
# 历史资料中的未跟踪附件不参与开发，报告正文和所有已跟踪改动仍须核对。
[string[]]$pending = $changes | Where-Object {
    $_ -notmatch '^\?\? "?docs/[0-9]{8}[^/]+/' -or $_ -match '开题报告[^/]*\.docx"?$'
}
if ($pending) { throw "基准文件有未提交改动，新工作区无法继承。请先审阅并确认提交。$([Environment]::NewLine)$($pending -join [Environment]::NewLine)" }
if (Test-Path -LiteralPath $target) { throw "工作区路径已存在，请检查 $target" }
if ($PSCmdlet.ShouldProcess($target, "git worktree add -b $branch from $base")) {
    git -C $root worktree add -b $branch $target $base
    if ($LASTEXITCODE -ne 0) { throw "创建工作区失败，请检查分支 $branch 和目录 $target" }
    [pscustomobject]@{ Branch = $branch; Worktree = $target; Base = $base }
}
