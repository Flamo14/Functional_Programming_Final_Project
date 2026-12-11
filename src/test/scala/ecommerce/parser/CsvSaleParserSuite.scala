package ecommerce.parser

import ecommerce.domain.*
import munit.FunSuite
import java.time.LocalDate

/**
 * Unit tests for the pure CSV parser and field validation logic (`ecommerce.parser`).
 * Verifies that valid records are parsed accurately and corrupted records are isolated
 * into structured ADTs without throwing runtime exceptions.
 */
class CsvSaleParserSuite extends FunSuite:

  test("parseRow succeeds on a valid CSV sale line and computes exact revenue properties") {
    val rawLine =
      "ORD-1001,2026-01-05,CUST-101,PROD-01,Mechanical Keyboard RGB,Electronics,2,125.50,0.10,Europe,CreditCard"

    val result = CsvSaleParser.parseRow(2, rawLine)
    assert(result.isRight, s"Expected Right(SaleRecord), but got $result")

    result.foreach { record =>
      assertEquals(record.orderId, "ORD-1001")
      assertEquals(record.orderDate, LocalDate.of(2026, 1, 5))
      assertEquals(record.customerId, "CUST-101")
      assertEquals(record.productId, "PROD-01")
      assertEquals(record.productName, "Mechanical Keyboard RGB")
      assertEquals(record.category, Category.Electronics)
      assertEquals(record.quantity, 2)
      assertEquals(record.unitPrice, BigDecimal("125.50"))
      assertEquals(record.discount, BigDecimal("0.10"))
      assertEquals(record.region, Region.Europe)
      assertEquals(record.paymentMethod, PaymentMethod.CreditCard)

      // Verify pure derived revenue properties on SaleRecord
      assertEquals(record.grossRevenue, BigDecimal("251.00"))
      assertEquals(record.discountAmount, BigDecimal("25.10"))
      assertEquals(record.netRevenue, BigDecimal("225.90"))
    }
  }

  test("parseRow returns EmptyRow on blank or whitespace-only input") {
    val result = CsvSaleParser.parseRow(5, "   ")
    assertEquals(result, Left(ValidationError.EmptyRow(5)))
  }

  test("parseRow returns InvalidColumnCount when columns are missing") {
    val truncatedLine = "ORD-1024,2026-02-03,CUST-118,PROD-08,Running Shoes Pro,Sports"
    val result        = CsvSaleParser.parseRow(25, truncatedLine)

    assertEquals(
      result,
      Left(
        ValidationError.InvalidColumnCount(
          lineNumber = 25,
          expectedColumns = 11,
          actualColumns = 6,
          rawLine = truncatedLine
        )
      )
    )
  }

  test("parseRow rejects non-existent calendar dates such as February 30 without throwing exceptions") {
    val invalidDateLine =
      "ORD-1033,2026-02-30,CUST-123,PROD-10,Domain Modeling Made Functional,Books,1,42.00,0.00,North America,PayPal"

    val result = CsvSaleParser.parseRow(34, invalidDateLine)
    assertEquals(
      result,
      Left(
        ValidationError.InvalidFields(
          lineNumber = 34,
          rawLine = invalidDateLine,
          fieldErrors = List(FieldError.InvalidDate("order_date", "2026-02-30", "YYYY-MM-DD"))
        )
      )
    )
  }

  test("parseRow accumulates ALL field errors when multiple columns in a single row are corrupted") {
    val multiErrorLine = "ORD-1040,not-a-date,CUST-126,PROD-05,,Furniture,-1,abc,2.00,Mars,Cash"
    val result         = CsvSaleParser.parseRow(41, multiErrorLine)

    result match
      case Left(ValidationError.InvalidFields(lineNum, _, errors)) =>
        assertEquals(lineNum, 41)
        // Should accumulate all 7 corrupted fields in a single pass
        assertEquals(errors.size, 7)
        assert(errors.exists(_.isInstanceOf[FieldError.InvalidDate]))
        assert(errors.exists(_.isInstanceOf[FieldError.EmptyField]))
        assert(errors.exists(_.isInstanceOf[FieldError.InvalidDecimal]))
        assertEquals(errors.count(_.isInstanceOf[FieldError.OutOfRange]), 2)
        assertEquals(errors.count(_.isInstanceOf[FieldError.UnknownEnumValue]), 2)
      case other =>
        fail(s"Expected Left(InvalidFields) with 7 accumulated errors, but got: $other")
  }

  test("parseDataset skips the CSV header and partitions valid rows from isolated errors") {
    val rawLines = List(
      "order_id,order_date,customer_id,product_id,product_name,category,quantity,unit_price,discount,region,payment_method",
      "ORD-1001,2026-01-05,CUST-101,PROD-01,Mechanical Keyboard RGB,Electronics,2,125.50,0.10,Europe,CreditCard",
      ",2026-01-07,CUST-103,PROD-02,Wireless Gaming Mouse,Electronics,1,65.00,0.05,Europe,CreditCard",
      "ORD-1002,2026-01-06,CUST-102,PROD-05,Ergonomic Office Chair,Furniture,1,340.00,0.00,North America,PayPal"
    )

    val (errors, validRecords) = CsvSaleParser.parseDataset(rawLines)

    assertEquals(validRecords.size, 2)
    assertEquals(errors.size, 1)
    assertEquals(errors.head.lineNumber, 3)
  }
