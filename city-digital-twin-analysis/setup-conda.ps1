# 若已安装 Anaconda，可用 conda 安装 PyTorch（通常比 pip+Anaconda 混用更稳）
#
# 用法：
#   conda activate base
#   cd city-digital-twin-analysis
#   .\setup-conda.ps1

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

if (-not (Get-Command conda -ErrorAction SilentlyContinue)) {
    Write-Host "未找到 conda，请先安装 Anaconda/Miniconda，或改用 setup-pytorch.ps1" -ForegroundColor Red
    exit 1
}

Write-Host ">>> 创建 conda 环境 street-analysis (python 3.11)..." -ForegroundColor Cyan
conda env remove -n street-analysis -y 2>$null
conda create -n street-analysis python=3.11 -y

Write-Host ">>> 安装 PyTorch CPU..." -ForegroundColor Cyan
conda install -n street-analysis pytorch torchvision cpuonly -c pytorch -y

Write-Host ">>> 安装其余依赖..." -ForegroundColor Cyan
conda run -n street-analysis pip install -r requirements-core.txt

Write-Host ">>> 验证 torch..." -ForegroundColor Cyan
conda run -n street-analysis python -c "import torch; print('torch OK', torch.__version__)"

Write-Host ""
Write-Host ">>> 以后每次启动前先执行：" -ForegroundColor Green
Write-Host "    conda activate street-analysis" -ForegroundColor Green
Write-Host "    python run.py" -ForegroundColor Green
Write-Host ""
Write-Host ">>> 现在启动服务..." -ForegroundColor Green
conda run -n street-analysis python run.py
