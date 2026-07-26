# PyTorch 版安装（推荐：官方 Python 3.11+ + CPU 版 torch，避免 Anaconda 的 c10.dll 问题）
#
# 用法（PowerShell，在本目录执行）：
#   .\setup-pytorch.ps1
#
# 若仍报 c10.dll / WinError 1114：
#   1. 安装 VC++ 运行库：https://aka.ms/vs/17/release/vc_redist.x64.exe
#   2. 确认未混用 Anaconda：where python 应指向 .venv\Scripts\python.exe
#   3. 或改用 conda：.\setup-conda.ps1

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

Write-Host ">>> 检查 Python 来源（Avoid Anaconda in venv）..." -ForegroundColor Cyan
function Test-OfficialPython {
    param([string[]]$Cmd)
    try {
        $ver = & $Cmd[0] @($Cmd[1..($Cmd.Length-1)]) -c "import sys; print(sys.version)" 2>$null
        if ($LASTEXITCODE -ne 0) { return $false }
        if ($ver -match "Anaconda|conda-forge") { return $false }
        return $true
    } catch { return $false }
}

$pyCmd = $null
$candidates = @(
    @("py", "-3.12"),
    @("py", "-3.11"),
    @("E:\python\python3.12.6\python.exe")
)
foreach ($c in $candidates) {
    if ($c[0] -eq "py" -and -not (Get-Command py -ErrorAction SilentlyContinue)) { continue }
    if ($c[0] -ne "py" -and -not (Test-Path $c[0])) { continue }
    if (Test-OfficialPython $c) {
        $pyCmd = $c
        break
    }
}
if (-not $pyCmd) {
    Write-Host ">>> 未找到官方 Python（py -3.12 / py -3.11）。请先安装 python.org 3.11+ 后重试。" -ForegroundColor Red
    exit 1
}
Write-Host ">>> 使用: $($pyCmd -join ' ')" -ForegroundColor Green

Write-Host ">>> 删除旧虚拟环境（若存在）..." -ForegroundColor Yellow
if (Test-Path ".venv") {
    Remove-Item -Recurse -Force ".venv"
}

Write-Host ">>> 创建新虚拟环境..." -ForegroundColor Cyan
& $pyCmd[0] @($pyCmd[1..($pyCmd.Length-1)]) -m venv .venv

$venvPy = Join-Path $PSScriptRoot ".venv\Scripts\python.exe"
& $venvPy -m pip install --upgrade pip

Write-Host ">>> 安装 PyTorch CPU 版（官方 wheel，不用 pip 默认源）..." -ForegroundColor Cyan
& $venvPy -m pip install torch torchvision `
    --index-url https://download.pytorch.org/whl/cpu `
    --extra-index-url https://pypi.tuna.tsinghua.edu.cn/simple `
    --default-timeout 300

Write-Host ">>> 验证 torch 能否加载..." -ForegroundColor Cyan
& $venvPy -c "import torch; print('torch OK', torch.__version__, 'cuda=', torch.cuda.is_available())"
if ($LASTEXITCODE -ne 0) {
    Write-Host ">>> torch 仍无法加载。请先安装 VC++ 运行库后重试：" -ForegroundColor Red
    Write-Host "    https://aka.ms/vs/17/release/vc_redist.x64.exe" -ForegroundColor Red
    exit 1
}

Write-Host ">>> 安装其余依赖..." -ForegroundColor Cyan
& $venvPy -m pip install -r requirements-core.txt -i https://pypi.tuna.tsinghua.edu.cn/simple

Write-Host ">>> 预下载 SegFormer 模型（HF 镜像）..." -ForegroundColor Cyan
$env:HF_ENDPOINT = "https://hf-mirror.com"
& $venvPy -c "from transformers import AutoImageProcessor, AutoModelForSemanticSegmentation; m='nvidia/segformer-b0-finetuned-ade-512-512'; AutoImageProcessor.from_pretrained(m); AutoModelForSemanticSegmentation.from_pretrained(m); print('model cached OK')"

Write-Host ">>> 启动服务 http://127.0.0.1:8090" -ForegroundColor Green
& $venvPy run.py
