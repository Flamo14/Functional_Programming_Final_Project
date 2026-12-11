# Step-by-Step Development Roadmap

This document outlines the structured phases for building the **Functional E-Commerce Sales Data Processing Application** in Scala 3.

---

## Phase 1: Project Initialization & Documentation (Completed)
- [x] Configure `build.sbt` with Scala 3 (`3.3.4`), strict compiler flags, and `MUnit` for testing.
- [x] Establish standard directory structure (`src/main/scala`, `src/test/scala`, `data/`, `docs/`).
- [x] Create architectural and domain documentation (`README.md`, `ARCHITECTURE.md`, `DOMAIN_AND_VALIDATION.md`, `ROADMAP.md`).

---

## Phase 2: CSV Dataset Inspection & Schema Alignment (Next Step)
- [ ] Add the E-Commerce Sales CSV file(s) into the `data/` directory (including both clean rows and intentionally corrupted/edge-case rows to showcase error isolation).
- [ ] Inspect the exact CSV header columns, delimiter, date formats, and domain rules.
- [ ] Finalize the fields of `SaleRecord` to match the CSV structure 1-to-1.

---

## Phase 3: Domain Layer (`ecommerce.domain`)
- [ ] Define immutable domain case classes (`SaleRecord`, `Category`, `PaymentMethod`, etc.) with pure derived properties (e.g., `grossAmount`, `discountAmount`, `netAmount`).
- [ ] Define the `ValidationError` ADT (`enum`) to represent all syntax and business-rule errors with line numbers and human-readable descriptions.
- [ ] Define immutable report models (`SalesAnalyticsReport`, `CategoryMetrics`, `ProductMetrics`, `RegionMetrics`, `ProcessingSummary`).

---

## Phase 4: Pure CSV Parser & Validator (`ecommerce.parser`)
- [ ] Implement a pure CSV line splitter that handles commas, trimming, and quoted fields safely without mutable state.
- [ ] Implement small, composable field validators (`validateNonEmpty`, `validatePositiveInt`, `validateNonNegativeDecimal`, `validateDiscountRange`, `validateDate`).
- [ ] Combine field validators using functional error accumulation (collecting all errors per row or short-circuiting cleanly via `Either`) so that a row produces `Either[ValidationError, SaleRecord]`.
- [ ] Implement dataset parsing that skips the header, attaches 1-based line numbers via `zipWithIndex`, and uses `partitionMap( identity )` to cleanly separate `(List[ValidationError], List[SaleRecord])`.

---

## Phase 5: Pure Aggregation & Analytics Engine (`ecommerce.service`)
- [ ] Implement pure filtering functions (e.g., filter by date range, category, or minimum order value).
- [ ] Implement revenue, quantity, and order aggregations using `foldLeft` and `groupMapReduce`.
- [ ] Implement ranking functions for Top-N products and categories using immutable `sortBy`.
- [ ] Ensure total safety on empty inputs (returning `Option` or `BigDecimal(0)` without division-by-zero exceptions).

---

## Phase 6: Pure Report Formatter (`ecommerce.report`)
- [ ] Implement pure formatting functions that convert `SalesAnalyticsReport` and isolated `List[ValidationError]` into:
  - A clean, aligned ASCII console report.
  - A structured summary file (CSV or Markdown report) for export.

---

## Phase 7: Imperative Shell / I/O Edge (`ecommerce.io` & `Main`)
- [ ] Implement safe file reading using `scala.util.Using(Source.fromFile(...))(_.getLines().toList).toEither`.
- [ ] Implement safe file writing for exporting the final statistics report.
- [ ] Wire everything together in `Main.scala`:
  1. Read input CSV path.
  2. Pass raw lines into the pure pipeline.
  3. Print the formatted report to console and save the report file.

---

## Phase 8: Unit Testing & Verification (`src/test/scala`)
- [ ] Write unit tests for valid and invalid CSV rows (verifying every `ValidationError` case).
- [ ] Write unit tests for pure aggregation functions to prove mathematical accuracy and immutability.
- [ ] Verify zero `var`, zero mutable collections, and zero `try/catch` in core packages.
