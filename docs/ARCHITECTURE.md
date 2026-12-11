# Functional Architecture & Data Flow

## 1. Architectural Pattern: Functional Core, Imperative Shell

To strictly satisfy the requirement that **all aggregation and filtering logic must be implemented as pure functions** while **side effects are pushed to the edges**, the application follows the **Functional Core, Imperative Shell** pattern.

```mermaid
flowchart LR
    subgraph Imperative_Shell_In ["Imperative Shell (Input Edge)"]
        CSV[("Local CSV File(s)")] --> Reader["FileReader (Using / Either)"]
    end

    subgraph Functional_Core ["Functional Core (100% Pure Functions & Immutable ADTs)"]
        Reader -->|List of Raw Lines| Parser["CsvParser & Validator"]
        Parser -->|List of Either Error SaleRecord| Partitioner["PartitionMap (Isolate Errors)"]
        Partitioner -->|List of SaleRecord| Aggregator["SalesAggregator (groupMapReduce / foldLeft)"]
        Partitioner -->|List of ValidationError| ErrorSummary["ErrorAggregator"]
        Aggregator --> Formatter["ReportFormatter (Pure String Builder)"]
        ErrorSummary --> Formatter
    end

    subgraph Imperative_Shell_Out ["Imperative Shell (Output Edge)"]
        Formatter -->|Formatted Report String| Console["Console Output"]
        Formatter -->|Formatted Report String| FileOut[("Output Report File")]
    end
```

---

## 2. Layer Responsibilities

### 2.1. `ecommerce.domain` (Pure Data & ADTs)
Contains no external dependencies or side effects. Defines:
- **Domain Entities**: Immutable `case class` representations of e-commerce sales transactions, monetary values, categories, and payment methods.
- **Validation Error ADT**: An exhaustive `enum` / `sealed trait` hierarchy representing every possible reason a CSV row might be invalid (e.g., `WrongColumnCount`, `InvalidNumberFormat`, `NegativeAmount`, `InvalidDateFormat`, `EmptyRequiredField`).
- **Analytics Result Models**: Immutable data structures holding aggregated metrics (total revenue, average order value, revenue by category, top products, etc.).

### 2.2. `ecommerce.parser` (Pure Parsing & Validation)
Responsible for transforming raw CSV strings into validated domain models:
- Splits CSV lines safely while handling whitespace and quoting.
- Applies combinators over `Option` and `Either` to validate individual fields without throwing exceptions.
- Accumulates or reports specific column errors along with the original line number so corrupted rows can be audited.

### 2.3. `ecommerce.service` (Pure Aggregations & Filtering)
Contains pure higher-order transformations over `List[SaleRecord]`:
- Uses `foldLeft`, `groupMapReduce`, `filter`, `map`, and `sortBy`.
- Computes metrics in a composable, referentially transparent manner.
- Handles edge cases (e.g., empty valid record lists, division by zero when computing averages) via `Option[BigDecimal]`.

### 2.4. `ecommerce.report` (Pure Formatting)
Transforms the `SalesAnalyticsReport` and `List[RowValidationError]` into formatted strings (console tables or CSV/Markdown summaries). Because formatting is just `Report => String`, it remains 100% pure and easily testable.

### 2.5. `ecommerce.io` & `Main` (Imperative Shell / Edge)
The **only** place where side effects (`scala.io.Source`, `java.nio.file.Files`, `println`) occur:
1. Reads CLI arguments or configuration paths.
2. Safely opens and reads the CSV file using `scala.util.Using`, converting any I/O failure into `Either[IoError, List[String]]`.
3. Invokes the **Functional Core** pipeline.
4. Prints the resulting report to `stdout` and optionally writes it to disk.

---

## 3. Key Functional Programming Concepts Demonstrated

1. **Referential Transparency**: Calling any function in `parser`, `service`, or `report` with the same input always yields the exact same output with zero side effects.
2. **Algebraic Data Types (Sum & Product Types)**:
   - *Product types* (`case class`) model structured domain records.
   - *Sum types* (`enum` / `sealed trait`) model closed sets of domain states and validation failures, enabling exhaustive pattern matching.
3. **Monadic & Applicative Error Handling**:
   - Using `for`-comprehensions over `Either` for sequential validation or error-accumulating combinators to collect all field errors in a single corrupted CSV row.
4. **Higher-Order Functions & Combinators**:
   - Replacing imperative loops and mutable counters with `partitionMap`, `groupMapReduce`, and `foldLeft`.
