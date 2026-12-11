package ecommerce.domain

import java.time.YearMonth

/**
 * Summary of the CSV ingestion and validation phase.
 *
 * @param totalRowsProcessed Total data rows read from the CSV (excluding the header)
 * @param validRowCount      Number of rows successfully mapped to SaleRecord
 * @param invalidRowCount    Number of corrupted/invalid rows isolated during parsing
 * @param validRatePercent   Percentage of valid rows (0.00 to 100.00)
 * @param errorBreakdown     Count of individual error types encountered across all invalid rows
 */
final case class DataQualitySummary(
    totalRowsProcessed: Int,
    validRowCount: Int,
    invalidRowCount: Int,
    validRatePercent: BigDecimal,
    errorBreakdown: Map[String, Int]
)

/**
 * Global financial and volume metrics aggregated across all valid sale records.
 *
 * @param totalOrders         Count of valid order records
 * @param uniqueCustomers     Count of distinct customers who placed orders
 * @param totalUnitsSold      Total quantity of items sold across all orders
 * @param totalGrossRevenue   Sum of gross revenue before discounts
 * @param totalDiscountGiven  Sum of all monetary discounts applied
 * @param totalNetRevenue     Sum of net revenue after discounts
 * @param averageOrderValue   Average net revenue per order (None if there are 0 valid orders)
 */
final case class OverallFinancialMetrics(
    totalOrders: Int,
    uniqueCustomers: Int,
    totalUnitsSold: Int,
    totalGrossRevenue: BigDecimal,
    totalDiscountGiven: BigDecimal,
    totalNetRevenue: BigDecimal,
    averageOrderValue: Option[BigDecimal]
)

/**
 * Aggregated metrics for a specific product category.
 */
final case class CategoryMetrics(
    category: Category,
    orderCount: Int,
    unitsSold: Int,
    grossRevenue: BigDecimal,
    netRevenue: BigDecimal,
    revenueSharePercent: BigDecimal
)

/**
 * Aggregated metrics for a geographical shipping region.
 */
final case class RegionMetrics(
    region: Region,
    orderCount: Int,
    unitsSold: Int,
    netRevenue: BigDecimal,
    averageOrderValue: BigDecimal,
    revenueSharePercent: BigDecimal
)

/**
 * Aggregated metrics for an individual product (used for Top-N rankings).
 */
final case class ProductMetrics(
    productId: String,
    productName: String,
    category: Category,
    orderCount: Int,
    unitsSold: Int,
    netRevenue: BigDecimal
)

/**
 * Aggregated metrics for an individual customer (used for Top-N rankings).
 */
final case class CustomerMetrics(
    customerId: String,
    orderCount: Int,
    totalUnitsBought: Int,
    totalSpent: BigDecimal
)

/**
 * Aggregated metrics for a specific payment method.
 */
final case class PaymentMethodMetrics(
    paymentMethod: PaymentMethod,
    orderCount: Int,
    netRevenue: BigDecimal,
    usageSharePercent: BigDecimal
)

/**
 * Chronological monthly sales trend metrics.
 */
final case class MonthlySalesMetrics(
    yearMonth: YearMonth,
    orderCount: Int,
    unitsSold: Int,
    netRevenue: BigDecimal
)

/**
 * Top-level immutable aggregate root holding the complete output of the Functional Core.
 * Contains both the business analytics from valid records and the isolated validation errors.
 */
final case class SalesAnalyticsReport(
    dataQuality: DataQualitySummary,
    financials: OverallFinancialMetrics,
    byCategory: List[CategoryMetrics],
    byRegion: List[RegionMetrics],
    topProductsByRevenue: List[ProductMetrics],
    topCustomersBySpend: List[CustomerMetrics],
    byPaymentMethod: List[PaymentMethodMetrics],
    monthlyTrends: List[MonthlySalesMetrics],
    isolatedErrors: List[ValidationError]
)
