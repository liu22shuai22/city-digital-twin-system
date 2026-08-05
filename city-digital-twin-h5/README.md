# 城市数字孪生 - 公众端 H5

## 启动

```bash
npm install
npm run dev
```

浏览器访问：`http://localhost:3000`（代理后端 `http://localhost:8080`）

## 部署城市配置

在 `.env.development` / `.env.production` 中设置，**须与后端数据覆盖范围一致**：

```env
VITE_CITY_NAME=大连
VITE_MAP_CENTER_LNG=121.538
VITE_MAP_CENTER_LAT=38.888
VITE_MAP_CENTER_LABEL=甘井子区软件园
```

- `VITE_CITY_NAME`：城市名，用于空态提示等文案
- `VITE_MAP_CENTER_*`：GPS 失败时的默认地图中心（WGS-84）
- 换城市时：同步修改后端种子/业务数据，并更新上述环境变量后重新构建

## 使用流程

1. 后端启动并导入对应城市数据（开发环境可参考 `demo_data.sql`）
2. H5 注册账号 → 登录
3. **附近**：自动 GPS 定位，或拖动地图选点；有数据才显示活力分
4. **生活圈**：拖动地图或切换分类，查看 15 分钟圈内 POI
5. **提建议**：选点提交 →「我的反馈」查看列表
6. **我的**：参与方案投票
7. **孪生助手**：右下角浮窗，需后端配置 `SILICONFLOW_API_KEY`（见后端 README「AI 孪生助手」）

## 定位说明

- 浏览器 GPS 为 WGS-84，高德底图为 GCJ-02，已做坐标转换
- 无数据时不显示 0 分；定位失败时可拖动地图，或点「前往默认区域」
