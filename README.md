<h1 align="center">⚡ WattFlow — Smart Electricity Bill Estimator</h1>

<p align="center">
  <strong>Track • Calculate • Predict • Save</strong><br/>
  An Android application built with <strong>Java</strong> and <strong>Material Design 3</strong> that helps households estimate upcoming electricity bills, break down appliance-wise power usage, predict month-end costs, compare monthly history, export PDF reports, and stay within budget.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Platform Android" />
  <img src="https://img.shields.io/badge/Language-Java%2011-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 11" />
  <img src="https://img.shields.io/badge/UI-Material%20Design%203-0D7A5F?style=for-the-badge&logo=materialdesign&logoColor=white" alt="Material 3" />
  <img src="https://img.shields.io/badge/Min%20SDK-24%20(Android%207.0)-0F766E?style=for-the-badge" alt="Min SDK 24" />
  <img src="https://img.shields.io/badge/Target%20SDK-37-064E3B?style=for-the-badge" alt="Target SDK 37" />
</p>

---

## 📖 Overview

**WattFlow** lets users estimate their electricity bill *before* receiving the actual utility statement. For example, entering **250 units (kWh)** at **₹6 per unit** computes:

$$\text{Estimated Bill} = 250 \times 6 = \text{₹1,500}$$

> **Note:** Estimates represent **energy charges only**. Actual utility bills may be higher due to fixed meter charges, taxes, and other applicable fees.

---

## ✨ Key Features

### 1. 🚀 Branded Splash & Authentication Flow
- **Splash Screen (`SplashActivity`)**: Dark emerald eco-city launch screen with the custom **WattFlow** logo and loading indicator.
- **Login & Sign Up (`LoginActivity`)**: Clean Material 3 email/password authentication screen with password visibility toggle, **Sign Up / Login** mode switch, and a **Continue as Guest** option.

### 2. 🧮 Bill Calculator & Energy-Saving "What-If" Simulator
- **Instant Calculation**: Enter consumed units (`kWh`) and electricity tariff (`₹/unit`), or tap quick-select chips (`100`, `250`, `400`, `600 kWh`).
- **Budget Awareness**: Displays a real-time color-coded banner (Safe / Approaching / Exceeded) against your monthly budget.
- **Save to Month**: Save any calculated estimate directly into your monthly history for comparison.
- **What-If Savings Simulator**: Interactive slider (`0.5 – 5.0 kWh/day`) showing exact monthly `kWh`, monthly `₹`, and yearly `₹` savings alongside personalized energy-saving tips.

### 3. 🔌 Appliance-Wise Usage Estimator
- **Household Breakdown**: Add appliances with **power rating (Watts)**, **quantity**, and **hours/day** — or pick quick presets (`AC 1500W`, `Fridge 180W`, `Fan 75W`, `Geyser 2000W`, `Washer 500W`).
- **Share & Top Consumer**: Highlights the **Top Consumer** badge and displays each appliance's monthly `kWh`, estimated cost (`₹`), and `%` share bar.
- **One-Tap Sync**: Tap **Use Total in Calculator** to transfer total appliance `kWh` straight into the Bill Calculator.

### 4. 📈 Future Bill Prediction
- **Month-End Projection**: Enter units consumed so far, days elapsed, total days in the billing cycle, and tariff rate.
- **Daily Insights**: Calculates daily average consumption (`kWh/day` and `₹/day`), projected month-end units, projected bill, and budget impact.

### 5. 📊 Monthly Comparison & PDF Report Export
- **Visual Comparison**: Custom `MonthlyBarChartView` plotting up to the last 6 months with a **`₹` / `kWh`** toggle.
- **Analytics & History**: Shows average monthly bill, average units, month-over-month `%` change, and an editable monthly history list.
- **PDF Report Generation**: Tap **Export PDF** to generate and share a formatted A4 PDF report (`Electricity_Bill_Report.pdf`) via Android's `PdfDocument` and `FileProvider` — including summary metrics, monthly comparison table, and appliance-wise breakdown.

### 6. 🔔 Budget Alerts & Light/Dark Mode
- **Configurable Budget**: Set your monthly budget (`₹`), default tariff rate (`₹/unit`), and warning threshold slider (`50% – 95%`, default `80%`).
- **Local Notifications**: Sends Android notifications (`POST_NOTIFICATIONS` supported on Android 13+) when estimated or projected costs approach or exceed your budget, plus a **Test Alert** button.
- **Theme Switching**: Access **App Settings** from the top toolbar to switch between **System Default**, **Light Mode**, and **Dark Mode** (with full `values-night` contrast support), or **Log Out**.

---

## 🛠️ Tech Stack & Architecture

| Category | Technology |
| :--- | :--- |
| **Language** | Java 11 |
| **UI Toolkit** | Android XML Views, Material Components (`1.10.0`), ConstraintLayout |
| **Architecture** | Activity + 5-Tab Fragment Navigation (`BottomNavigationView`), Utility Logic Layer, `SharedPreferences` Repository |
| **Graphics & Export** | Custom Canvas `View` (`MonthlyBarChartView`), Android `PdfDocument`, `FileProvider` |
| **Notifications** | `NotificationCompat` & `NotificationManagerCompat` |
| **Testing** | JUnit 4 (`BillCalculatorTest`) |
| **Build System** | Gradle Kotlin DSL (`build.gradle.kts`) with Version Catalog (`libs.versions.toml`), AGP `9.5.3` |

---

## 📂 Project Structure

```text
app/src/
├── main/
│   ├── java/com/kush/ecosphere/
│   │   ├── MainActivity.java                 # 5-tab host, edge-to-edge insets, App Settings dialog
│   │   ├── data/
│   │   │   └── BillPreferences.java          # SharedPreferences persistence (rates, budget, theme, records, appliances)
│   │   ├── logic/
│   │   │   └── BillCalculator.java           # Energy charge, prediction, budget evaluation, savings math & formatting
│   │   ├── model/
│   │   │   ├── ApplianceItem.java            # Household appliance consumption model
│   │   │   └── MonthlyBillRecord.java        # Monthly bill/estimate record model
│   │   ├── ui/
│   │   │   ├── SplashActivity.java           # Branded WattFlow launcher splash screen
│   │   │   ├── LoginActivity.java            # Email/password login, sign-up toggle & guest mode
│   │   │   ├── CalculatorFragment.java       # Bill Calculator + What-If Simulator & tips
│   │   │   ├── AppliancesFragment.java       # Appliance-wise breakdown & presets
│   │   │   ├── ApplianceAdapter.java         # RecyclerView adapter for appliances
│   │   │   ├── PredictionFragment.java       # Month-end consumption & bill predictor
│   │   │   ├── ComparisonFragment.java       # Monthly comparison chart, history & PDF export
│   │   │   ├── MonthlyBarChartView.java      # Custom Canvas 6-month bar chart (₹ / kWh)
│   │   │   ├── MonthlyBillAdapter.java       # RecyclerView adapter for monthly records
│   │   │   └── BudgetFragment.java           # Budget limit, threshold slider & notification controls
│   │   └── util/
│   │       ├── BudgetNotificationHelper.java # Budget alert notification channel & dispatcher
│   │       └── PdfReportGenerator.java       # A4 PDF monthly & appliance report generator
│   └── res/
│       ├── drawable/                         # WattFlow logo, gradient hero cards, eco illustrations & vector icons
│       ├── layout/                           # Activity, fragment, item, and dialog XML layouts
│       ├── menu/                             # Bottom navigation & top app bar menus
│       ├── values/ & values-night/           # Light & Dark mode Material 3 color palettes and themes
│       └── xml/file_paths.xml                # FileProvider paths for generated PDF reports
└── test/java/com/kush/ecosphere/
    └── BillCalculatorTest.java               # Unit tests for calculator, prediction, budget, appliances & savings
```

---

## 🚀 Getting Started

### Prerequisites
- **Android Studio** (latest stable version supporting AGP `9.5.3` / SDK 37)
- **JDK 11** or higher
- Android Emulator or physical device running **Android 7.0 (API 24)+**

### Build & Run
1. **Clone the repository**
   ```bash
   git clone https://github.com/<your-username>/wattflow-electricity-bill-estimator.git
   ```
2. **Open in Android Studio**
   - Select **File → Open** and choose the `Electricity Bill Estimator` project folder.
   - Allow Gradle sync to finish.
3. **Run the app**
   - Select the `app` configuration and press **Run** (`Shift + F10`).

### Run Unit Tests
Execute the unit test suite from the terminal or Android Studio:
```bash
./gradlew :app:testDebugUnitTest
```
On Windows PowerShell:
```powershell
.\gradlew.bat :app:testDebugUnitTest
```

---

## 📄 Disclaimer

WattFlow calculates **estimated energy charges** based on user-entered units (`kWh`) and tariff rates (`₹/unit`). Actual electricity utility bills may include additional slab variations, fixed/demand charges, fuel surcharges, and government taxes.

---

<p align="center">
  Built with ⚡ for smarter energy tracking and household savings.
</p>
