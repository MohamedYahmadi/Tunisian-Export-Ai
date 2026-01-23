# 🇹🇳 Tunisian Agricultural Export AI System

## Project Overview
An AI-powered Tunisian Agricultural Export Price Prediction and Market Intelligence System (Java 21). The application predicts future agricultural export prices, analyzes trends, and generates AI-driven market reports via ONNX Runtime (invoked through a Python prediction file) and LLM-based reporting, packaged in a Swing dashboard.

## Objectives
- Predict future export prices for Tunisian products
- Analyze market trends with statistical indicators
- Generate intelligent market reports using LLMs
- Demonstrate clean Java OOP and architectural patterns
- Integrate modern AI libraries without heavyweight frameworks

## Key Features
- **AI & Prediction**: ONNX Runtime-powered price forecasts (run from a Python inference file), batch predictions; confidence display and counts per product.
- **Market Intelligence (LLM)**: Automated narrative reports; executive summary and detailed insights; French-oriented prompts (via `LLMReportService`).
- **Dashboard & Analytics**: Swing UI with metrics (avg/max price, confidence, counts); table with filters; bar/line/historical charts; per-product navigation (Prev/Next); manual "Run Predictions" trigger; CSV export; report generation/download.
- **Java OOP & Architecture**: Records/enums for domain, interfaces/abstractions for AI, annotations, stream-based data processing, exception handling, and modular package layout.

## Architecture
```
tn.isg.economics
├── Main.java                 # Application entry point (launches dashboard)
├── ai/                       # ONNX + LLM services
├── dashboard/                # UI, charts, services, components
├── models/                   # Domain records/enums
├── services/                 # Business logic
├── exceptions/               # Custom exceptions
└── Utils/                    # Data mappers/loaders
```
Design patterns: MVC (dashboard), Strategy (charts), Factory (chart creation), observer-like updates, command-style UI actions.

## Dataset
- Located at `src/main/resources/Data/mixed_exports.csv`
- Contains multiple records per product across dates (price per ton, volume, season flags, etc.)
- Used for both historical display and AI-driven predictions

## Requirements
- JDK 21+
- (Optional) Maven for packaging: `mvn -DskipTests package`

## Running
- Main class: `tn.isg.economics.Main`
- Prediction path: the ONNX model inference is executed from a Python file that wraps ONNX Runtime and is orchestrated by the Java dashboard.
- From IDE: run `Main`
- From shell (PowerShell example):
```powershell
mvn -DskipTests package
java -cp target/tunisian-export-ai-1.0-SNAPSHOT.jar tn.isg.economics.Main
```
(Adjust jar name/version per your build output.)

## Usage Guide
1) Start the app (runs `Main` → opens dashboard).
2) Click **Run Predictions** to generate AI forecasts from the CSV data.
3) Use **Chart Type** to switch between Bar / Line / Historical.
   - Bar: "All Products" summary; per-product pages show all CSV values over time.
   - Line: Predicted evolution per product.
   - Historical: Historical CSV evolution per product.
4) Navigate products with **Previous/Next**; metrics (avg/max price, confidence, counts) update per context.
5) Generate AI reports with **Generate AI Report**, then **Download Report** (PDF/HTML/Markdown).
6) Export predictions with **Export CSV**.

## Notable Classes
- `tn.isg.economics.Main` — entry point (sets L&F, launches dashboard)
- `dashboard.MainDashboard` — Swing UI, charts, stats, actions
- `ai.ONNXRuntimeService` — model loading/inference
- `ai.LLMReportService` — LLM-based report generation
- `services.EconomicIntelligenceService` — orchestrates predictions and reporting
- `dashboard.view.components.ChartPanel` — custom rendering for bar/line/pie
- `dashboard.services.ChartService` — chart data assembly

## Testing & Validation
- Use Maven’s default lifecycle for compilation/tests (`mvn test`, if tests are added).
- Manual: run the app, click **Run Predictions**, verify charts/tables/metrics populate and navigation works.

## Notes
- Predictions are manually triggered (not auto-run on startup).
- Bar charts show all CSV records per product (multiple dates), plus an "All Products" summary page.
- Historical vs. predicted views are separated via the chart-type selector.
