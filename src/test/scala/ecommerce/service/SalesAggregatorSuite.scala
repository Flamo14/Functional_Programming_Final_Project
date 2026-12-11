package ecommerce.service

import ecommerce.domain.*
import ecommerce.report.ReportFormatter
import munit.FunSuite
import java.time.{LocalDate, YearMonth}

/**
 * Unit tests for pure aggregation, filtering, and report formatting logic
 * (`ecommerce.service` and `ecommerce.report`).
 */
class SalesAggregatorSuite extends FunSuite:

  private val sampleRecords: List[SaleRecord] = List(
    SaleRecord(
      orderId = "ORD-1",
      orderDate = LocalDate.of(2026, 1, 10),
      customerId = "CUST-1",
      productId = "PROD-1",
      productName = "Keyboard",
      category = Category.Electronics,
      quantity = 2,
      unitPrice = BigDecimal("100.00"),
      discount = BigDecimal("0.10"), // gross = 200.00, discount = 20.00, net = 180.00
      region = Region.Europe,
      paymentMethod = PaymentMethod.CreditCard
    ),
    SaleRecord(
      orderId = "ORD-2",
      orderDate = LocalDate.of(2026, 1, 20),
      customerId = "CUST-2",
      productId = "PROD-2",
      productName = "Desk Chair",
      category = Category.Furniture,
      quantity = 1,
      unitPrice = BigDecimal("300.00"),
      discount = BigDecimal("0.00"), // gross = 300.00, discount = 0.00, net = 300.00
      region = Region.NorthAmerica,
      paymentMethod = PaymentMethod.PayPal
    ),
    SaleRecord(
      orderId = "ORD-3",
      orderDate = LocalDate.of(2026, 2, 5),
      customerId = "CUST-1",
      productId = "PROD-1",
      productName = "Keyboard",
      category = Category.Electronics,
      quantity = 1,
      unitPrice = BigDecimal("100.00"),
      discount = BigDecimal("0.20"), // gross = 100.00, discount = 20.00, net = 80.00
      region = Region.Europe,
      paymentMethod = PaymentMethod.CreditCard
    )
  )

  test("computeOverallFinancials calculates exact totals and Average Order Value") {
    val financials = SalesAggregator.computeOverallFinancials(sampleRecords)

    assertEquals(financials.totalOrders, 3)
    assertEquals(financials.uniqueCustomers, 2)
    assertEquals(financials.totalUnitsSold, 4)
    assertEquals(financials.totalGrossRevenue, BigDecimal("600.00"))
    assertEquals(financials.totalDiscountGiven, BigDecimal("40.00"))
    assertEquals(financials.totalNetRevenue, BigDecimal("560.00"))
    // 560.00 / 3 = 186.67 (rounded HALF_UP)
    assertEquals(financials.averageOrderValue, Some(BigDecimal("186.67")))
  }

  test("computeOverallFinancials handles an empty list safely without division by zero") {
    val financials = SalesAggregator.computeOverallFinancials(Nil)

    assertEquals(financials.totalOrders, 0)
    assertEquals(financials.uniqueCustomers, 0)
    assertEquals(financials.totalNetRevenue, BigDecimal("0.00"))
    assertEquals(financials.averageOrderValue, None)
  }

  test("computeCategoryMetrics groups by Category and sorts by descending net revenue") {
    val totalNet   = BigDecimal("560.00")
    val categories = SalesAggregator.computeCategoryMetrics(sampleRecords, totalNet)

    assertEquals(categories.map(_.category), List(Category.Furniture, Category.Electronics))
    assertEquals(categories.head.netRevenue, BigDecimal("300.00"))
    assertEquals(categories(1).netRevenue, BigDecimal("260.00"))
  }

  test("computeMonthlyTrends aggregates sales chronologically by YearMonth") {
    val trends = SalesAggregator.computeMonthlyTrends(sampleRecords)

    assertEquals(trends.size, 2)
    assertEquals(trends.head.yearMonth, YearMonth.of(2026, 1))
    assertEquals(trends.head.netRevenue, BigDecimal("480.00"))
    assertEquals(trends(1).yearMonth, YearMonth.of(2026, 2))
    assertEquals(trends(1).netRevenue, BigDecimal("80.00"))
  }

  test("SalesFilterService composes multiple pure predicates accurately") {
    val predicate = SalesFilterService.combinePredicates(
      List(
        SalesFilterService.byCategory(Category.Electronics),
        SalesFilterService.byRegion(Region.Europe),
        SalesFilterService.byMinNetRevenue(BigDecimal("100.00"))
      )
    )

    val filtered = SalesFilterService.filterSales(sampleRecords)(predicate)
    assertEquals(filtered.map(_.orderId), List("ORD-1"))
  }

  test("ReportFormatter produces deterministic console and markdown reports") {
    val sampleErrors = List(ValidationError.EmptyRow(4))
    val report       = SalesAggregator.buildReport(sampleErrors, sampleRecords, topLimit = 5)

    val consoleText  = ReportFormatter.formatConsoleReport(report)
    val markdownText = ReportFormatter.formatMarkdownReport(report)

    assert(consoleText.contains("Total Net Revenue         : $560.00"))
    assert(consoleText.contains("Line 4: Row is empty"))
    assert(markdownText.contains("**$560.00**"))
  }
