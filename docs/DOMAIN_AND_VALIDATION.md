# Domain Model & Validation Specification (E-Commerce Sales)

> **Note:** The exact CSV columns will be finalized and adapted once the actual CSV dataset is placed into the project in the next step. Below is the baseline domain design for E-Commerce Sales Data Processing.

---

## 1. Expected E-Commerce Sales Domain Concepts

An e-commerce sales dataset typically records individual order items or transactions. Our domain model (`SaleRecord`) is designed to represent the following core attributes:

| Field | Scala Type | Description | Validation Rules |
| :--- | :--- | :--- | :--- |
| `orderId` | `String` | Unique transaction/order identifier | Non-empty trimmed string |
| `orderDate` | `LocalDate` | Date of the transaction | Valid ISO date (`YYYY-MM-DD`) or dataset-specific format |
| `customerId` | `String` | Customer identifier | Non-empty trimmed string |
| `productId` | `String` | Product SKU or ID | Non-empty trimmed string |
| `productName` | `String` | Name of the purchased item | Non-empty trimmed string |
| `category` | `String` / `Category` | Product category (e.g., Electronics, Apparel) | Non-empty string or known enum variant |
| `quantity` | `Int` | Units purchased | Integer `> 0` |
| `unitPrice` | `BigDecimal` | Price per single unit | Decimal `>= 0.0` |
| `discount` | `BigDecimal` | Discount rate applied (`0.0` to `1.0`) | Decimal between `0.0` and `1.0` inclusive |
| `region` / `country` | `String` | Customer shipping region or country | Non-empty trimmed string |
| `paymentMethod` | `PaymentMethod` | Payment channel (Card, PayPal, etc.) | Non-empty / valid payment type |

---

## 2. Error Handling via Algebraic Data Types (ADTs)

No exceptions (`NumberFormatException`, `DateTimeParseException`, `IndexOutOfBoundsException`) are allowed to escape during parsing. Instead, every validation rule returns an `Either[ValidationError, T]`.

### Validation Error Hierarchy

```scala
// Conceptual ADT for CSV Row Validation Errors
enum ValidationError:
  case EmptyRow(lineNumber: Int)
  case InvalidColumnCount(lineNumber: Int, expected: Int, actual: Int)
  case EmptyField(lineNumber: Int, fieldName: String)
  case InvalidInteger(lineNumber: Int, fieldName: String, rawValue: String)
  case InvalidDecimal(lineNumber: Int, fieldName: String, rawValue: String)
  case InvalidDate(lineNumber: Int, fieldName: String, rawValue: String)
  case OutOfRangeValue(lineNumber: Int, fieldName: String, details: String)
  case MultipleErrors(lineNumber: Int, errors: List[ValidationError])
```

### Safe Primitive Parsers
Instead of throwing exceptions, primitive conversions wrap standard parsing in `Option` / `Either`:
- `String.toIntOption.toRight(InvalidInteger(...))`
- `String.toDoubleOption` / safe `BigDecimal` parsing
- Safe date parsing returning `Either[ValidationError, LocalDate]`

---

## 3. Planned Functional Aggregations

Once raw lines are partitioned via `lines.partitionMap(parseRow)` into `(errors: List[ValidationError], validRecords: List[SaleRecord])`, the pure aggregation service computes:

1. **Dataset Health Summary**:
   - Total rows processed, valid rows count, corrupted rows count, and error breakdown by error type.
2. **Global Financial Metrics**:
   - Gross Revenue: $\sum (\text{quantity} \times \text{unitPrice})$
   - Net Revenue (after discounts): $\sum (\text{quantity} \times \text{unitPrice} \times (1 - \text{discount}))$
   - Total Units Sold & Average Order Value (AOV).
3. **Category Analytics**:
   - Net revenue, total units sold, and average item price grouped by `category`.
4. **Regional / Country Breakdown**:
   - Revenue distribution and order volume grouped by `region` / `country`.
5. **Top Performers**:
   - Top $N$ best-selling products by net revenue and by quantity sold.
   - Top customers by total spend.
6. **Temporal Trends**:
   - Daily or monthly revenue aggregation sorted chronologically.
