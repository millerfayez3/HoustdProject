# Houstd Project Technology Stack

 The project is divided into three main components: the Mobile Application, the Backend API, the Artificial Intelligence Engine.

## 1. Mobile Application (`Houstd`)
The primary user interface for students and landlords is built as a native Android application.

*   **Language:** Kotlin
*   **Platform:** Android SDK
*   **UI/Layouts:** XML
*   **Build System:** Gradle
*   **IDE:** Android Studio / IntelliJ IDEA

## 2. Backend API (`Houstd_API`)
The core backend system that handles data processing, business logic, user authentication, and database management.

*   **Language:** PHP
*   **Framework:** Laravel
*   **Database:** MySQL (managed via Laravel Migrations)
*   **Dependency Manager:** Composer
*   **Testing:** PHPUnit
*   **API Documentation:** Postman Collection

## 3. Artificial Intelligence Engine (`Houstd_AI`)
A dedicated microservice for advanced AI features, such as semantic search, recommendations, or data processing.

*   **Language:** Python
*   **Framework:** FastAPI
*   **Server:** Uvicorn (ASGI Server)
*   **Machine Learning/NLP:** 
    *   `sentence-transformers` (for NLP and text embeddings)
    *   `scikit-learn` (for machine learning algorithms)
*   **Data Validation:** Pydantic

---
*This stack represents a modern, service-oriented architecture, splitting the heavy ML/AI workloads into a specialized Python service while keeping the core business logic in a robust PHP/Laravel environment, served to a native Android frontend.*
