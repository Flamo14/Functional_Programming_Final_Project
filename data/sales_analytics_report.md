# E-Commerce Sales Analytics Report

## 1. Data Quality & Ingestion Summary
- **Total Rows Processed**: 42
- **Valid Records**: 29 (69.05%)
- **Isolated Corrupted Records**: 13

### Error Type Breakdown
- **OutOfRange**: 6 occurrence(s)
- **EmptyField**: 3 occurrence(s)
- **InvalidDate**: 3 occurrence(s)
- **UnknownEnumValue**: 3 occurrence(s)
- **InvalidDecimal**: 2 occurrence(s)
- **InvalidColumnCount**: 1 occurrence(s)
- **InvalidInteger**: 1 occurrence(s)

---

## 2. Overall Financial Metrics
- **Total Valid Orders**: 29
- **Unique Customers**: 16
- **Total Units Sold**: 58
- **Gross Revenue**: $8253.47
- **Total Discounts Given**: $696.75
- **Net Revenue**: **$7556.72**
- **Average Order Value (AOV)**: $260.58

---

## 3. Performance by Product Category
| Category | Orders | Units Sold | Gross Revenue | Net Revenue | Revenue Share |
| :--- | :---: | :---: | ---: | ---: | ---: |
| Electronics | 12 | 19 | $4644.47 | $4263.62 | 56.42% |
 Furniture | 5 | 7 | $1495.00 | $1409.25 | 18.65% |
 Apparel | 5 | 12 | $987.00 | $853.30 | 11.29% |
 Sports | 4 | 10 | $665.00 | $616.55 | 8.16% |
 Books | 3 | 10 | $462.00 | $414.00 | 5.48% |

---

## 4. Performance by Geographical Region
| Region | Orders | Units Sold | Net Revenue | Avg Order Value | Revenue Share |
| :--- | :---: | :---: | ---: | ---: | ---: |
| North America | 10 | 17 | $2974.80 | $297.48 | 39.37% |
 Europe | 12 | 24 | $2914.89 | $242.91 | 38.57% |
 Asia | 5 | 13 | $1401.03 | $280.21 | 18.54% |
 South America | 2 | 4 | $266.00 | $133.00 | 3.52% |

---

## 5. Top Selling Products (by Net Revenue)
| Rank | Product ID | Product Name | Category | Orders | Units Sold | Net Revenue |
| :---: | :--- | :--- | :--- | :---: | :---: | ---: |
| 1 | `PROD-07` | 27-inch 4K Monitor | Electronics | 3 | 4 | $1687.50 |
 2 | `PROD-04` | Noise Cancelling Headphones | Electronics | 2 | 3 | $809.97 |
 3 | `PROD-03` | USB-C Docking Station | Electronics | 2 | 4 | $639.00 |
 4 | `PROD-01` | Mechanical Keyboard RGB | Electronics | 3 | 5 | $589.85 |
 5 | `PROD-06` | Standing Desk Converter | Furniture | 2 | 3 | $588.00 |

---

## 6. Top Customers (by Total Spend)
| Rank | Customer ID | Orders | Total Units | Total Spent |
| :---: | :--- | :---: | :---: | ---: |
| 1 | `CUST-115` | 2 | 5 | $1269.00 |
 2 | `CUST-101` | 4 | 5 | $1103.39 |
 3 | `CUST-102` | 3 | 3 | $664.50 |
 4 | `CUST-105` | 2 | 5 | $648.28 |
 5 | `CUST-104` | 3 | 8 | $589.25 |

---

## 7. Payment Method Distribution
| Payment Method | Orders | Net Revenue | Order Share |
| :--- | :---: | ---: | ---: |
| CreditCard | 12 | $3298.14 | 41.38% |
 PayPal | 5 | $836.50 | 17.24% |
 BankTransfer | 4 | $1669.25 | 13.79% |
 DebitCard | 4 | $987.58 | 13.79% |
 ApplePay | 4 | $765.25 | 13.79% |

---

## 8. Monthly Revenue Trends
| Month | Orders | Units Sold | Net Revenue |
| :--- | :---: | :---: | ---: |
| 2026-01 | 14 | 29 | $3552.24 |
 2026-02 | 15 | 29 | $4004.48 |

---

## 9. Isolated Corrupted Records (Quarantine Log)
- **Line 4: [1 field error(s)] Field 'order_id' cannot be empty**
- **Line 7: [1 field error(s)] Field 'order_date' has invalid calendar date '2026/01/10' (expected YYYY-MM-DD)**
- **Line 10: [1 field error(s)] Field 'quantity' value '-2' violates constraint: must be strictly greater than 0**
- **Line 13: [1 field error(s)] Field 'quantity' expects an integer, but got 'two'**
- **Line 16: [1 field error(s)] Field 'unit_price' value '-340.00' violates constraint: must be strictly greater than 0.00**
- **Line 19: [1 field error(s)] Field 'unit_price' expects a decimal number, but got 'free'**
- **Line 22: [1 field error(s)] Field 'discount' value '1.25' violates constraint: must be between 0.00 and 1.00 inclusive**
- **Line 25: Invalid column count (expected 11 columns, found 6)**
- **Line 28: [1 field error(s)] Field 'payment_method' has unsupported value 'Bitcoin' (allowed: CreditCard, DebitCard, PayPal, ApplePay, BankTransfer)**
- **Line 31: [1 field error(s)] Field 'quantity' value '0' violates constraint: must be strictly greater than 0**
- **Line 34: [1 field error(s)] Field 'order_date' has invalid calendar date '2026-02-30' (expected YYYY-MM-DD)**
- **Line 37: [1 field error(s)] Field 'customer_id' cannot be empty**
- **Line 41: [7 field error(s)] Field 'order_date' has invalid calendar date 'not-a-date' (expected YYYY-MM-DD); Field 'product_name' cannot be empty; Field 'quantity' value '-1' violates constraint: must be strictly greater than 0; Field 'unit_price' expects a decimal number, but got 'abc'; Field 'discount' value '2.00' violates constraint: must be between 0.00 and 1.00 inclusive; Field 'region' has unsupported value 'Mars' (allowed: Europe, North America, Asia, South America); Field 'payment_method' has unsupported value 'Cash' (allowed: CreditCard, DebitCard, PayPal, ApplePay, BankTransfer)**
