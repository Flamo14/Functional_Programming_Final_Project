package ecommerce.service

import ecommerce.domain.*
import java.time.YearMonth
import scala.math.BigDecimal.RoundingMode

/**
 * Pure functional analytics and aggregation engine for E-Commerce Sales data.
 *
 * All functions in this object are referentially transparent and side-effect-free.
 * Aggregations are implemented strictly using immutable data structures and higher-order
 * combinators (`foldLeft`, `groupMapReduce`, `map`, `sortBy`, `take`).
 */
object SalesAggregator:

  private val ZeroAmount: BigDecimal  = BigDecimal(0).setScale(2, RoundingMode.HALF_UP)
  private val Hundred: BigDecimal     = BigDecimal(100)
  private val DefaultTopLimit: Int    = 5

  /**
   * Builds the complete SalesAnalyticsReport from isolated validation errors and validated sale records.
   *
   * @param errors       List of isolated validation errors produced by the parser
   * @param validRecords List of validated SaleRecord instances
   * @param topLimit     Maximum number of items to include in Top-N product and customer rankings
   * @return Complete immutable SalesAnalyticsReport
   */
  def buildReport(
      errors: List[ValidationError],
      validRecords: List[SaleRecord],
      topLimit: Int = DefaultTopLimit
  ): SalesAnalyticsReport =
    val financials = computeOverallFinancials(validRecords)
    SalesAnalyticsReport(
      dataQuality = computeDataQuality(errors, validRecords),
      financials = financials,
      byCategory = computeCategoryMetrics(validRecords, financials.totalNetRevenue),
      byRegion = computeRegionMetrics(validRecords, financials.totalNetRevenue),
      topProductsByRevenue = computeTopProducts(validRecords, topLimit),
      topCustomersBySpend = computeTopCustomers(validRecords, topLimit),
      byPaymentMethod = computePaymentMethodMetrics(validRecords),
      monthlyTrends = computeMonthlyTrends(validRecords),
      isolatedErrors = errors
    )

  /**
   * Computes dataset health metrics and groups validation errors by their diagnostic category
   * using `groupMapReduce`.
   */
  def computeDataQuality(
      errors: List[ValidationError],
      validRecords: List[SaleRecord]
  ): DataQualitySummary =
    val validCount   = validRecords.size
    val invalidCount = errors.size
    val totalCount   = validCount + invalidCount

    val validRate: BigDecimal =
      if totalCount == 0 then ZeroAmount
      else (BigDecimal(validCount) * Hundred / BigDecimal(totalCount)).setScale(2, RoundingMode.HALF_UP)

    // Flatten row errors into individual error category labels and count occurrences via groupMapReduce
    val errorLabels: List[String] = errors.flatMap(classifyValidationError)
    val breakdown: Map[String, Int] =
      errorLabels.groupMapReduce(identity)(_ => 1)(_ + _)

    DataQualitySummary(
      totalRowsProcessed = totalCount,
      validRowCount = validCount,
      invalidRowCount = invalidCount,
      validRatePercent = validRate,
      errorBreakdown = breakdown
    )

  /**
   * Computes global financial metrics across all valid records in a single pass using `foldLeft`.
   * Safely handles empty record lists by returning `None` for `averageOrderValue`.
   */
  def computeOverallFinancials(records: List[SaleRecord]): OverallFinancialMetrics =
    final case class FinancialAcc(
        orders: Int,
        customers: Set[String],
        units: Int,
        gross: BigDecimal,
        discount: BigDecimal,
        net: BigDecimal
    )

    val initial = FinancialAcc(
      orders = 0,
      customers = Set.empty[String],
      units = 0,
      gross = ZeroAmount,
      discount = ZeroAmount,
      net = ZeroAmount
    )

    val accumulated = records.foldLeft(initial) { (acc, record) =>
      FinancialAcc(
        orders = acc.orders + 1,
        customers = acc.customers + record.customerId,
        units = acc.units + record.quantity,
        gross = acc.gross + record.grossRevenue,
        discount = acc.discount + record.discountAmount,
        net = acc.net + record.netRevenue
      )
    }

    val averageOrderVal: Option[BigDecimal] =
      if accumulated.orders == 0 then None
      else
        Some(
          (accumulated.net / BigDecimal(accumulated.orders)).setScale(2, RoundingMode.HALF_UP)
        )

    OverallFinancialMetrics(
      totalOrders = accumulated.orders,
      uniqueCustomers = accumulated.customers.size,
      totalUnitsSold = accumulated.units,
      totalGrossRevenue = accumulated.gross.setScale(2, RoundingMode.HALF_UP),
      totalDiscountGiven = accumulated.discount.setScale(2, RoundingMode.HALF_UP),
      totalNetRevenue = accumulated.net.setScale(2, RoundingMode.HALF_UP),
      averageOrderValue = averageOrderVal
    )

  /**
   * Aggregates sales performance by product Category using `groupMapReduce`,
   * sorted in descending order of net revenue.
   */
  def computeCategoryMetrics(
      records: List[SaleRecord],
      totalNetRevenue: BigDecimal
  ): List[CategoryMetrics] =
    final case class CatAcc(orders: Int, units: Int, gross: BigDecimal, net: BigDecimal)

    val grouped: Map[Category, CatAcc] = records.groupMapReduce(_.category)(rec =>
      CatAcc(1, rec.quantity, rec.grossRevenue, rec.netRevenue)
    )((a, b) =>
      CatAcc(
        orders = a.orders + b.orders,
        units = a.units + b.units,
        gross = a.gross + b.gross,
        net = a.net + b.net
      )
    )

    grouped.toList
      .map { case (category, acc) =>
        CategoryMetrics(
          category = category,
          orderCount = acc.orders,
          unitsSold = acc.units,
          grossRevenue = acc.gross.setScale(2, RoundingMode.HALF_UP),
          netRevenue = acc.net.setScale(2, RoundingMode.HALF_UP),
          revenueSharePercent = calculatePercentage(acc.net, totalNetRevenue)
        )
      }
      .sortBy(m => (-m.netRevenue, m.category.displayName))

  /**
   * Aggregates sales performance by geographical Region using `groupMapReduce`,
   * sorted in descending order of net revenue.
   */
  def computeRegionMetrics(
      records: List[SaleRecord],
      totalNetRevenue: BigDecimal
  ): List[RegionMetrics] =
    final case class RegAcc(orders: Int, units: Int, net: BigDecimal)

    val grouped: Map[Region, RegAcc] = records.groupMapReduce(_.region)(rec =>
      RegAcc(1, rec.quantity, rec.netRevenue)
    )((a, b) =>
      RegAcc(
        orders = a.orders + b.orders,
        units = a.units + b.units,
        net = a.net + b.net
      )
    )

    grouped.toList
      .map { case (region, acc) =>
        val aov =
          if acc.orders == 0 then ZeroAmount
          else (acc.net / BigDecimal(acc.orders)).setScale(2, RoundingMode.HALF_UP)

        RegionMetrics(
          region = region,
          orderCount = acc.orders,
          unitsSold = acc.units,
          netRevenue = acc.net.setScale(2, RoundingMode.HALF_UP),
          averageOrderValue = aov,
          revenueSharePercent = calculatePercentage(acc.net, totalNetRevenue)
        )
      }
      .sortBy(m => (-m.netRevenue, m.region.displayName))

  /**
   * Computes Top-N products ranked by net revenue (with units sold as tie-breaker).
   */
  def computeTopProducts(records: List[SaleRecord], topN: Int): List[ProductMetrics] =
    final case class ProdAcc(
        name: String,
        category: Category,
        orders: Int,
        units: Int,
        net: BigDecimal
    )

    val grouped: Map[String, ProdAcc] = records.groupMapReduce(_.productId)(rec =>
      ProdAcc(rec.productName, rec.category, 1, rec.quantity, rec.netRevenue)
    )((a, b) =>
      ProdAcc(
        name = a.name,
        category = a.category,
        orders = a.orders + b.orders,
        units = a.units + b.units,
        net = a.net + b.net
      )
    )

    grouped.toList
      .map { case (productId, acc) =>
        ProductMetrics(
          productId = productId,
          productName = acc.name,
          category = acc.category,
          orderCount = acc.orders,
          unitsSold = acc.units,
          netRevenue = acc.net.setScale(2, RoundingMode.HALF_UP)
        )
      }
      .sortBy(m => (-m.netRevenue, -m.unitsSold, m.productId))
      .take(topN.max(0))

  /**
   * Computes Top-N customers ranked by total net spend.
   */
  def computeTopCustomers(records: List[SaleRecord], topN: Int): List[CustomerMetrics] =
    final case class CustAcc(orders: Int, units: Int, spent: BigDecimal)

    val grouped: Map[String, CustAcc] = records.groupMapReduce(_.customerId)(rec =>
      CustAcc(1, rec.quantity, rec.netRevenue)
    )((a, b) =>
      CustAcc(
        orders = a.orders + b.orders,
        units = a.units + b.units,
        spent = a.spent + b.spent
      )
    )

    grouped.toList
      .map { case (customerId, acc) =>
        CustomerMetrics(
          customerId = customerId,
          orderCount = acc.orders,
          totalUnitsBought = acc.units,
          totalSpent = acc.spent.setScale(2, RoundingMode.HALF_UP)
        )
      }
      .sortBy(m => (-m.totalSpent, -m.orderCount, m.customerId))
      .take(topN.max(0))

  /**
   * Aggregates order count, net revenue, and usage share percentage by PaymentMethod.
   */
  def computePaymentMethodMetrics(records: List[SaleRecord]): List[PaymentMethodMetrics] =
    val totalOrders = records.size
    final case class PayAcc(orders: Int, net: BigDecimal)

    val grouped: Map[PaymentMethod, PayAcc] = records.groupMapReduce(_.paymentMethod)(rec =>
      PayAcc(1, rec.netRevenue)
    )((a, b) =>
      PayAcc(orders = a.orders + b.orders, net = a.net + b.net)
    )

    grouped.toList
      .map { case (method, acc) =>
        PaymentMethodMetrics(
          paymentMethod = method,
          orderCount = acc.orders,
          netRevenue = acc.net.setScale(2, RoundingMode.HALF_UP),
          usageSharePercent = calculatePercentage(BigDecimal(acc.orders), BigDecimal(totalOrders))
        )
      }
      .sortBy(m => (-m.orderCount, -m.netRevenue, m.paymentMethod.displayName))

  /**
   * Aggregates monthly sales trends sorted chronologically by YearMonth.
   */
  def computeMonthlyTrends(records: List[SaleRecord]): List[MonthlySalesMetrics] =
    final case class MonthAcc(orders: Int, units: Int, net: BigDecimal)

    val grouped: Map[YearMonth, MonthAcc] = records.groupMapReduce(rec =>
      YearMonth.from(rec.orderDate)
    )(rec => MonthAcc(1, rec.quantity, rec.netRevenue))((a, b) =>
      MonthAcc(
        orders = a.orders + b.orders,
        units = a.units + b.units,
        net = a.net + b.net
      )
    )

    grouped.toList
      .map { case (ym, acc) =>
        MonthlySalesMetrics(
          yearMonth = ym,
          orderCount = acc.orders,
          unitsSold = acc.units,
          netRevenue = acc.net.setScale(2, RoundingMode.HALF_UP)
        )
      }
      .sortBy(_.yearMonth)

  /**
   * Pure helper that computes `(part / total) * 100` safely without division-by-zero exceptions.
   */
  private def calculatePercentage(part: BigDecimal, total: BigDecimal): BigDecimal =
    if total <= BigDecimal(0) then ZeroAmount
    else ((part * Hundred) / total).setScale(2, RoundingMode.HALF_UP)

  /**
   * Pure helper mapping a ValidationError ADT into human-readable error category names for breakdown stats.
   */
  private def classifyValidationError(error: ValidationError): List[String] = error match
    case ValidationError.EmptyRow(_) =>
      List("EmptyRow")
    case ValidationError.InvalidColumnCount(_, _, _, _) =>
      List("InvalidColumnCount")
    case ValidationError.InvalidFields(_, _, fieldErrors) =>
      fieldErrors.map {
        case FieldError.EmptyField(_)             => "EmptyField"
        case FieldError.InvalidInteger(_, _)      => "InvalidInteger"
        case FieldError.InvalidDecimal(_, _)      => "InvalidDecimal"
        case FieldError.InvalidDate(_, _, _)      => "InvalidDate"
        case FieldError.OutOfRange(_, _, _)       => "OutOfRange"
        case FieldError.UnknownEnumValue(_, _, _) => "UnknownEnumValue"
      }
