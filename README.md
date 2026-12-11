# Functional E-Commerce Sales Data Processing Application

A strictly functional console application written in **Scala 3** for safely reading, validating, isolating corrupted records, and aggregating e-commerce sales data from CSV files.

---

## 1. Project Vision & Goal

Modern data pipelines frequently encounter malformed, incomplete, or corrupted records in raw CSV exports. Traditional imperative approaches often rely on mutable accumulators, null references, or throwing exceptions that prematurely halt batch processing.

The goal of this project is to demonstrate how **Functional Programming (FP)** principles solve data engineering challenges cleanly and predictably:
- **Total Functions**: Every function handles all possible inputs without throwing runtime exceptions.
- **Algebraic Data Types (ADTs)**: Domain entities and validation errors are modeled explicitly using immutable `case class` and `enum` / `sealed trait` hierarchies.
- **Error Isolation via `Either` / `Validated`**: Corrupted CSV rows are captured as structured domain errors and separated from valid records without interrupting the pipeline.
- **Functional Core, Imperative Shell**: All parsing, validation, filtering, and aggregation logic resides in pure, side-effect-free functions. File and console I/O operations are strictly isolated at the edges of the application.

---

## 2. Core Features

1. **Raw CSV Ingestion (Edge I/O)**:
   - Safely read raw text lines from local CSV files using resource-safe management (`scala.util.Using`).
2. **Pure Parsing & Validation**:
   - Transform raw CSV lines into strongly-typed E-Commerce Sales domain models (`SaleRecord`).
   - Validate business rules (non-negative prices, positive quantities, valid dates, non-empty identifiers, valid discount ranges).
3. **Fault-Tolerant Error Isolation**:
   - Partition processed records into valid domain instances and detailed validation reports (`RowValidationError`) without throwing exceptions.
4. **Pure Functional Aggregations**:
   - Compute revenue metrics, category breakdowns, regional performance, top-selling products, customer statistics, and error summaries using immutable higher-order functions (`foldLeft`, `groupMapReduce`, `map`, `filter`, `sortBy`).
5. **Report Generation (Edge I/O)**:
   - Format the aggregated statistics into human-readable console summaries and/or export structured report files.

---

## 3. Technical Constraints & FP Compliance

| Constraint | Implementation Strategy |
| :--- | :--- |
| **Language** | Scala 3 (`3.3.4`) |
| **Immutability** | 100% `val` bindings, `case class` models, and `scala.collection.immutable` structures. Zero `var` or mutable collections. |
| **Error Handling** | Zero `try/catch` in core logic. All fallible operations return `Option[A]`, `Either[ValidationError, A]`, or accumulated error lists. |
| **Pure Functions** | Deterministic transformations (`String => Either[Error, SaleRecord]`, `List[SaleRecord] => SalesAnalyticsReport`). |
| **Side Effects** | Pushed strictly to the application entry point (`Main`) and `io` package. |

---

## 4. Project Directory Structure

```text
Functional_Programming_Final_Project/
├── build.sbt                        # SBT build definition (Scala 3)
├── project/
│   └── build.properties             # SBT version specification
├── data/                            # Input CSV datasets & output reports
├── docs/
│   ├── ARCHITECTURE.md              # Functional architecture & data flow diagrams
│   ├── DOMAIN_AND_VALIDATION.md     # E-Commerce CSV schema, ADTs & validation rules
│   └── ROADMAP.md                   # Step-by-step development plan
└── src/
    ├── main/
    │   └── scala/
    │       └── ecommerce/
    │           ├── domain/          # Immutable case classes & error ADTs
    │           ├── parser/          # Pure CSV tokenizer & field validators
    │           ├── service/         # Pure functional aggregation & analytics
    │           ├── report/          # Pure report formatting (text/CSV/markdown)
    │           ├── io/              # Impure I/O shell (reading/writing files)
    │           └── Main.scala       # Application entry point wiring Pure Core & I/O
    └── test/
        └── scala/
            └── ecommerce/           # Unit tests for pure parsing & aggregation logic
```

---

## 5. Documentation Index

- [Architecture & Functional Design](docs/ARCHITECTURE.md)
- [Domain Model & Validation Specification](docs/DOMAIN_AND_VALIDATION.md)
- [Step-by-Step Implementation Roadmap](docs/ROADMAP.md)
