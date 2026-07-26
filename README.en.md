# City Digital Twin Platform

## Project Introduction

The City Digital Twin Platform is an integrated digital system that combines urban street view visual analysis, urban vitality assessment, safety and equity analysis, and citizen interaction functions. By integrating backend services, an AI analysis engine, visualization dashboards, and a public mobile client, the platform achieves refined perception and scientific management of urban spaces.

## Project Structure

This project adopts a multi-module design, mainly comprising the following four core components:

### 1. Backend Service (`city-digital-twin`)
The core business logic layer built on **Java (Spring Boot)**, providing RESTful APIs and WebSocket communication.
*   **Main Functions**: User authentication, data management, urban indicator calculation (vitality, safety, fairness), simulation prediction, and ticket processing.
*   **Tech Stack**: Spring Boot, MyBatis-Plus, JWT, Redis, WebSocket (STOMP).
*   **Key Services**:
    *   `VitalityService`: Calculates street vitality indices.
    *   `SafetyService`: Evaluates regional safety scores.
    *   `FairnessService`: Analyzes the accessibility and fairness of public facilities (such as the 15-Minute Life Circle).
    *   `SimulationService`: Provides urban scenario modification and simulation prediction functionalities.

### 2. AI Analysis Engine (`city-digital-twin-analysis`)
A standalone visual analysis service based on **Python**, responsible for deep learning inference on street panoramic images.
*   **Main Functions**: Image segmentation, greening rate calculation, openness and enclosure analysis.
*   **Tech Stack**: FastAPI, PyTorch, NumPy.
*   **Core Module**:
    *   `StreetSceneAnalyzer`: Uses neural network models to perform pixel-level segmentation on sky, vegetation, buildings, road surfaces, etc., in images, calculating the urban Comfort Score.

### 3. Admin Dashboard (`city-digital-twin-dashboard`)
A visualization dashboard and management system for urban administrators.
*   **Main Functions**: City data overview, map interaction, parameter configuration, user feedback management, and simulation result visualization.
*   **Tech Stack**: Vue 3, Vite, Element Plus, Cesium (Map Engine).
*   **Interface Style**: Data Cockpit Style (Cockpit UI), featuring rich statistical charts and dynamic map components.

### 4. Public Client H5 (`city-digital-twin-h5`)
A mobile application for citizens supporting Location-Based Services (LBS).
*   **Main Functions**: Location positioning, street view browsing, reporting urban issues, participating in voting, and AI Q&A assistant.
*   **Tech Stack**: Vue 3, Vant (UI Components), WebSocket (Real-time Notifications), Gaode Map API.
*   **Special Features**:
    *   Real-time feedback on urban environmental issues.
    *   Access to surrounding life facility (POI) information and accessibility suggestions.
    *   AI smart assistant provides city guidance and Q&A services.

## Core Functional Features

1.  **Intelligent Street Scene Analysis**
    *   Utilizes deep learning technology to automatically analyze street scene photos uploaded by citizens or collection vehicles, extracting physical environment indicators such as greening rate, openness, and enclosure to quantitatively evaluate urban space quality.

2.  **Urban Vitality and Equity Assessment**
    *   Calculates regional vitality indices based on road network data and POI (Point of Interest) data.
    *   Uses graph algorithms (Graph Service) to analyze the shortest distance and accessibility for residents reaching public facilities such as schools, hospitals, and parks, generating urban equity reports (e.g., Gini Coefficient, Blind Spot Analysis).

3.  **Scenario Simulation and Deduction**
    *   Supports "virtual renovation" of specific areas (e.g., adding green belts, installing signage), predicting the impact on traffic, vitality scores, and comfort after renovation through algorithms to assist urban planning decisions.

4.  **Full-Lifecycle Citizen Interaction**
    *   Citizens can report urban issues (e.g., facility damage, environmental dirtiness) via the H5 client.
    *   Administrators handling tickets on the dashboard can call AI to generate reply suggestions.
    *   Real-time progress pushing is implemented based on WebSocket.

## Technical Architecture Overview

*   **Frontend**: Vue 3 + TypeScript + Vite
*   **Backend**: Java 17 + Spring Boot 3 + MyBatis-Plus
*   **AI Service**: Python 3.10 + FastAPI + PyTorch
*   **Database**: MySQL (Relational Data) + PostGIS (Spatial Data)
*   **Middleware**: Redis (Cache/Session) + RabbitMQ/Kafka (Message Queue, Scalable)
*   **Map Service**: Cesium (3D/2.5D) + Gaode Map API

## Quick Start

### Environment Preparation
*   JDK 17+
*   Maven 3.8+
*   Node.js 18+
*   Python 3.10+
*   MySQL 8.0+

### Deployment Steps

1.  **Database Initialization**
    *   Create database `city_digital_twin`.
    *   Execute initialization scripts under `city-digital-twin/src/main/resources/sql/` (Please adjust according to actual project files).

2.  **Start Backend Service**
    ```bash
    cd city-digital-twin
    mvn clean spring-boot:run
    ```

3.  **Start AI Analysis Service**
    ```bash
    cd city-digital-twin-analysis
    # Install dependencies
    pip install -r requirements.txt
    # Start service
    python run.py
    ```

4.  **Start Admin Dashboard**
    ```bash
    cd city-digital-twin-dashboard
    npm install
    npm run dev
    ```

5.  **Start Public Client**
    ```bash
    cd city-digital-twin-h5
    npm install
    npm run dev
    ```

## License

This project is open source under the [LICENSE_NAME] license.