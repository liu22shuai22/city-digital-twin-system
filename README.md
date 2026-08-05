

# 城市数字孪生平台 (City Digital Twin Platform)

## 项目简介

城市数字孪生平台是一个融合城市街景视觉分析、城市活力评估、安全与公平性分析以及市民互动功能的综合数字化系统。平台通过整合后端服务、AI 分析引擎、可视化仪表盘和公众移动端，实现对城市空间的精细化感知与科学化管理。

## 项目结构

本项目采用多模块化设计，主要包含以下四个核心组成部分：

### 1. 后端服务 (`city-digital-twin`)
基于 **Java (Spring Boot)** 构建的核心业务逻辑层，提供 RESTful API 和 WebSocket 通信。
*   **主要功能**：用户认证、数据管理、城市指标计算（活力、安全、公平）、模拟预测、工单处理。
*   **技术栈**：Spring Boot, MyBatis-Plus, JWT, Redis, WebSocket (STOMP)。
*   **关键服务**：
    *   `VitalityService`: 计算街道活力指数。
    *   `SafetyService`: 评估区域安全评分。
    *   `FairnessService`: 分析公共设施（如 15 分钟生活圈）的可达性与公平性。
    *   `SimulationService`: 提供城市场景修改与模拟预测功能。

### 2. AI 分析引擎 (`city-digital-twin-analysis`)
基于 **Python** 的独立视觉分析服务，负责对街道全景图像进行深度学习推理。
*   **主要功能**：图像分割、绿化率计算、开敞度与围合度分析。
*   **技术栈**：FastAPI, PyTorch, NumPy。
*   **核心模块**：
    *   `StreetSceneAnalyzer`: 使用神经网络模型对图像中的天空、植被、建筑、路面等进行像素级分割，计算城市 Comfort Score（舒适度评分）。

### 3. 管理员端 (`city-digital-twin-dashboard`)
面向城市管理者的可视化大屏与管理系统。
*   **主要功能**：城市数据概览、地图交互、参数配置、用户反馈管理、模拟结果可视化。
*   **技术栈**：Vue 3, Vite, Element Plus, Cesium (地图引擎)。
*   **界面风格**：数据驾驶舱风格 (Cockpit UI)，包含丰富的统计图表和动态地图组件。

### 4. 公众端 H5 (`city-digital-twin-h5`)
面向市民的移动端应用，支持基于位置的服务（LBS）。
*   **主要功能**：位置定位、街道实景浏览、上报城市问题、参与投票、AI 问答助手。
*   **技术栈**：Vue 3, Vant (UI 组件), WebSocket (实时通知), AMap (高德地图)。
*   **特色功能**：
    *   实时反馈城市环境问题。
    *   获取周边生活设施（POI）信息与可达性建议。
    *   AI 智能助手提供城市导览与答疑服务。

## 核心功能特性

1.  **街道景观智能分析**
    *   利用深度学习技术对市民或采集车上传的街景照片进行自动化分析，提取绿化率、开敞度、围合度等物理环境指标，量化评估城市空间品质。

2.  **城市活力与公平性评估**
    *   基于路网数据与 POI（兴趣点）数据，计算区域活力指数。
    *   利用图算法（Graph Service）分析居民到达学校、医院、公园等公共设施的最短距离与可达性，生成城市公平性报告（如基尼系数、盲区分析）。

3.  **情景模拟与推演**
    *   支持对特定区域进行“虚拟改造”（如增加绿化带、增设标识），通过算法预测改造后对交通、活力评分及舒适度的影响，辅助城市规划决策。

4.  **全生命周期市民互动**
    *   市民可通过 H5 端上报城市问题（如设施损坏、环境脏乱）。
    *   管理员在仪表盘处理工单时，可调用 AI 生成回复建议。
    *   基于 WebSocket 实现处理进度的实时推送。

## 技术架构概览

*   **前端**：Vue 3 + TypeScript + Vite
*   **后端**：Java 17 + Spring Boot 3 + MyBatis-Plus
*   **AI 服务**：Python 3.10 + FastAPI + PyTorch
*   **数据库**：MySQL (关系数据) + PostGIS (空间数据)
*   **中间件**：Redis (缓存/会话) + RabbitMQ/Kafka (消息队列，可扩展)
*   **地图服务**：Cesium (3D/2.5D) + 高德地图 API

## 快速启动

### 环境准备
*   JDK 17+
*   Maven 3.8+
*   Node.js 18+
*   Python 3.10+
*   MySQL 8.0+

### 部署步骤

1.  **数据库初始化**
    *   创建数据库 `Urban_twin`（或与 `application.yml` 中配置一致）。
    *   执行表结构：参考 `city-digital-twin/数据库.md`。
    *   导入演示数据（大连软件园活力/POI）：
        ```bash
        mysql -u root -p Urban_twin < city-digital-twin/src/main/resources/sql/demo_data.sql
        ```
    *   批量扩数据可用：`tools/import_vitality/import_vitality.py`。

2.  **启动后端服务**
    ```bash
    cd city-digital-twin
    mvn clean spring-boot:run
    ```

3.  **启动 AI 分析服务**
    ```bash
    cd city-digital-twin-analysis
    # 安装依赖
    pip install -r requirements.txt
    # 启动服务
    python run.py
    ```

4.  **启动管理端**
    ```bash
    cd city-digital-twin-dashboard
    npm install
    npm run dev
    ```

5.  **启动公众端**
    ```bash
    cd city-digital-twin-h5
    npm install
    npm run dev
    ```

## License

本项目基于 [LICENSE_NAME] 许可证开源。