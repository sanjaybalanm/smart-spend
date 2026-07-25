# SmartSpend – AI Powered Student Expense Tracker 🚀

SmartSpend is a comprehensive, production-ready Android application designed specifically for students to manage their expenses, budgets, and savings goals efficiently. Built with modern Android development practices and a robust FastAPI backend.

## 🌟 Features

### 1. Advanced Expense Management
* Add, edit, and delete daily expenses with custom categories.
* Detailed dashboard with today's, weekly, and monthly spending.
* Track budget limits and remaining savings.

### 2. AI Receipt Scanner (Coming Soon)
* Scan receipts using your camera or gallery.
* Automatically extract Merchant, Amount, Date, and Category using Google ML Kit OCR and Gemini API.

### 3. Voice Expense Entry (Coming Soon)
* Speak your expenses naturally! (e.g., "Spent 120 on lunch").
* Automatic natural language processing to log expenses.

### 4. Smart Financial Assistant
* Ask questions and get AI-powered spending insights.
* Receive weekly/monthly summaries and overspending alerts.

### 5. Cloud Sync & Offline Support
* Real-time sync with PostgreSQL backend via REST APIs.
* Fully functional offline mode with Room Database background syncing.

## 🛠️ Technology Stack
* **Android:** Kotlin, Jetpack Compose, MVVM + Clean Architecture, Hilt, Room, Retrofit, Datastore.
* **Backend:** Python, FastAPI, PostgreSQL, SQLAlchemy, JWT Authentication.
* **AI & Machine Learning:** Google Gemini API, ML Kit OCR.

---

## 📱 How to Run the App in an Android Emulator

Follow these steps to run the frontend application on your machine:

### Prerequisites
* **Android Studio**: Ensure you have the latest stable version installed ([Download Here](https://developer.android.com/studio)).
* **Android Emulator**: Set up a virtual device (AVD) within Android Studio (Pixel 6 or higher recommended).

### Steps
1. **Open the Project:**
   * Launch Android Studio.
   * Click on **Open** and select the `android/` directory from this repository.
   
2. **Fix Firewall/TLS Issues (If Applicable):**
   * If your Gradle Sync fails with a `Tag mismatch!` or `AEADBadTagException` error due to a strict network firewall:
   * Go to **File -> Settings** -> **Build, Execution, Deployment** -> **Build Tools** -> **Gradle**.
   * Change "Gradle wrapper" to **"Local installation"** and point it to a locally downloaded Gradle path (e.g., `C:\Gradle\gradle-8.4`).
   
3. **Gradle Sync:**
   * Click **Sync Project with Gradle Files** (the elephant icon). It will automatically download Jetpack Compose, Room, Hilt, and other dependencies.
   
4. **Start the Emulator:**
   * Go to the **Device Manager** in Android Studio.
   * Click the **Play** button next to your virtual device to launch the emulator.

5. **Run the App:**
   * Select `app` in the run configurations dropdown at the top toolbar.
   * Click the **Run** button (green play icon) or press `Shift + F10`.
   * The app will compile, install onto the emulator, and launch automatically.

---

## 🖥️ How to Run the Backend (Locally)

To utilize cloud sync and authentication, you need the backend running:

1. Navigate to the backend directory:
   ```bash
   cd backend
   ```
2. Start the PostgreSQL Database using Docker Compose:
   ```bash
   docker-compose up -d
   ```
3. Install dependencies:
   ```bash
   pip install -r requirements.txt
   ```
4. Start the FastAPI server:
   ```bash
   uvicorn main:app --reload
   ```
   *The API will be available at `http://127.0.0.1:8000/docs`.*

---

## 🗺️ Project Roadmap & Status

- [x] **Phase 1:** Project Scaffolding & Architecture (Backend & Android Base)
- [x] **Phase 2:** Core Backend Setup (PostgreSQL, DB Models, JWT Authentication)
- [x] **Phase 3:** Core Android App (Jetpack Compose UI, Splash Screen, Login/Registration)
- [x] **Phase 4:** Expense Management & Budgeting (Backend APIs + Android UI)
- [x] **Phase 5:** AI Integration & Receipts (Google ML Kit OCR, Gemini AI, Voice Entry)
- [x] **Phase 6:** Cloud Sync & Offline Support (Room Database Sync)
- [x] **Phase 7:** Analytics, Notifications, Reports, and Final Polish
