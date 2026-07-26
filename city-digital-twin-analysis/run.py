#!/usr/bin/env python3
import os

# 国内网络可设 HF_ENDPOINT=https://hf-mirror.com 加速模型下载
os.environ.setdefault("HF_ENDPOINT", "https://hf-mirror.com")

import uvicorn

if __name__ == "__main__":
    uvicorn.run("app.main:app", host="0.0.0.0", port=8090, reload=False)
