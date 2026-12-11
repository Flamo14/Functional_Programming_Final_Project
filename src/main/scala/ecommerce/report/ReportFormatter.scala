package ecommerce.report

import ecommerce.domain.*

/**
 * Pure report formatting service that transforms a SalesAnalyticsReport into
 * human-readable console output, structured Markdown reports, or CSV summary tables.
 *
 * Because formatting is strictly a transformation from immutable data structures to `String`
 * (`SalesAnalyticsReport => String`), this entire layer remains 100% pure and side-effect-free.
 */
object ReportFormatter:

  private val DividerWidth = 84
  private val HeavyDivider = "=" * DividerWidth
  private val LightDivider = "-" * DividerWidth

  /**
   * Formats the complete SalesAnalyticsReport as a structured, aligned console/text report.
   */
  def formatConsoleReport(report: SalesAnalyticsReport): String =
    val sections: List[String] = List(
      formatBanner(),
      formatDataQualitySection(report.dataQuality),
      formatFinancialsSection(report.financials),
      formatCategorySection(report.byCategory),
      formatRegionSection(report.byRegion),
      formatTopProductsSection(report.topProductsByRevenue),
      formatTopCustomersSection(report.topCustomersBySpend),
      formatPaymentMethodSection(report.byPaymentMethod),
      formatMonthlyTrendsSection(report.monthlyTrends),
      formatIsolatedErrorsSection(report.isolatedErrors)
    )

    sections.mkString("\n\n") + s"\n$HeavyDivider\n"

  /**
   * Formats the complete SalesAnalyticsReport as a clean Markdown document suitable for saving to disk.
   */
  def formatMarkdownReport(report: SalesAnalyticsReport): String =
    val dq  = report.dataQuality
    val fin = report.financials
    val aovStr = fin.averageOrderValue.map(v => s"$$$v").getOrElse("N/A")

    val errorBreakdownMd =
      if dq.errorBreakdown.isEmpty then "_No validation errors encountered._"
      else
        dq.errorBreakdown.toList
          .sortBy { case (name, count) => (-count, name) }
          .map { case (errType, count) => s"- **$errType**: $count occurrence(s)" }
          .mkString("\n")

    val categoryRows = report.byCategory
      .map(c =>
        s"| ${c.category.displayName} | ${c.orderCount} | ${c.unitsSold} | $$${c.grossRevenue} | $$${c.netRevenue} | ${c.revenueSharePercent}% |"
      )
      .mkString("\n")

    val regionRows = report.byRegion
      .map(r =>
        s"| ${r.region.displayName} | ${r.orderCount} | ${r.unitsSold} | $$${r.netRevenue} | $$${r.averageOrderValue} | ${r.revenueSharePercent}% |"
      )
      .mkString("\n")

    val productRows = report.topProductsByRevenue.zipWithIndex
      .map { case (p, idx) =>
        s"| ${idx + 1} | `${p.productId}` | ${p.productName} | ${p.category.displayName} | ${p.orderCount} | ${p.unitsSold} | $$${p.netRevenue} |"
      }
      .mkString("\n")

    val customerRows = report.topCustomersBySpend.zipWithIndex
      .map { case (c, idx) =>
        s"| ${idx + 1} | `${c.customerId}` | ${c.orderCount} | ${c.totalUnitsBought} | $$${c.totalSpent} |"
      }
      .mkString("\n")

    val paymentRows = report.byPaymentMethod
      .map(pm =>
        s"| ${pm.paymentMethod.displayName} | ${pm.orderCount} | $$${pm.netRevenue} | ${pm.usageSharePercent}% |"
      )
      .mkString("\n")

    val monthlyRows = report.monthlyTrends
      .map(m => s"| ${m.yearMonth} | ${m.orderCount} | ${m.unitsSold} | $$${m.netRevenue} |")
      .mkString("\n")

    val isolatedErrorsMd =
      if report.isolatedErrors.isEmpty then "_All CSV rows were valid._"
      else
        report.isolatedErrors
          .map(err => s"- **${err.formattedMessage}**")
          .mkString("\n")

    s"""# E-Commerce Sales Analytics Report
       |
       |## 1. Data Quality & Ingestion Summary
       |- **Total Rows Processed**: ${dq.totalRowsProcessed}
       |- **Valid Records**: ${dq.validRowCount} (${dq.validRatePercent}%)
       |- **Isolated Corrupted Records**: ${dq.invalidRowCount}
       |
       |### Error Type Breakdown
       |$errorBreakdownMd
       |
       |---
       |
       |## 2. Overall Financial Metrics
       |- **Total Valid Orders**: ${fin.totalOrders}
       |- **Unique Customers**: ${fin.uniqueCustomers}
       |- **Total Units Sold**: ${fin.totalUnitsSold}
       |- **Gross Revenue**: $$${fin.totalGrossRevenue}
       |- **Total Discounts Given**: $$${fin.totalDiscountGiven}
       |- **Net Revenue**: **$$${fin.totalNetRevenue}**
       |- **Average Order Value (AOV)**: $aovStr
       |
       |---
       |
       |## 3. Performance by Product Category
       || Category | Orders | Units Sold | Gross Revenue | Net Revenue | Revenue Share |
       || :--- | :---: | :---: | ---: | ---: | ---: |
       |$categoryRows
       |
       |---
       |
       |## 4. Performance by Geographical Region
       || Region | Orders | Units Sold | Net Revenue | Avg Order Value | Revenue Share |
       || :--- | :---: | :---: | ---: | ---: | ---: |
       |$regionRows
       |
       |---
       |
       |## 5. Top Selling Products (by Net Revenue)
       || Rank | Product ID | Product Name | Category | Orders | Units Sold | Net Revenue |
       || :---: | :--- | :--- | :--- | :---: | :---: | ---: |
       |$productRows
       |
       |---
       |
       |## 6. Top Customers (by Total Spend)
       || Rank | Customer ID | Orders | Total Units | Total Spent |
       || :---: | :--- | :---: | :---: | ---: |
       |$customerRows
       |
       |---
       |
       |## 7. Payment Method Distribution
       || Payment Method | Orders | Net Revenue | Order Share |
       || :--- | :---: | ---: | ---: |
       |$paymentRows
       |
       |---
       |
       |## 8. Monthly Revenue Trends
       || Month | Orders | Units Sold | Net Revenue |
       || :--- | :---: | :---: | ---: |
       |$monthlyRows
       |
       |---
       |
       |## 9. Isolated Corrupted Records (Quarantine Log)
       |$isolatedErrorsMd
       |""".stripMargin

  /**
   * Formats the category breakdown metrics as a clean CSV string for downstream data export.
   */
  def formatCategoryMetricsCsv(categories: List[CategoryMetrics]): String =
    val header = "category,order_count,units_sold,gross_revenue,net_revenue,revenue_share_percent"
    val rows = categories.map { c =>
      s"${c.category.displayName},${c.orderCount},${c.unitsSold},${c.grossRevenue},${c.netRevenue},${c.revenueSharePercent}"
    }
    (header :: rows).mkString("\n")

  private def formatBanner(): String =
    List(
      HeavyDivider,
      "           FUNCTIONAL E-COMMERCE SALES DATA PROCESSING & ANALYTICS REPORT           ",
      HeavyDivider
    ).mkString("\n")

  private def formatDataQualitySection(dq: DataQualitySummary): String =
    val breakdownLines =
      if dq.errorBreakdown.isEmpty then List("  No validation errors found.")
      else
        dq.errorBreakdown.toList
          .sortBy { case (name, count) => (-count, name) }
          .map { case (errName, count) => f"    - $errName%-22s : $count%d" }

    val baseLines = List(
      "[1] DATA QUALITY & INGESTION SUMMARY",
      LightDivider,
      f"  Total Data Rows Processed : ${dq.totalRowsProcessed}%d",
      f"  Valid Sale Records        : ${dq.validRowCount}%d (${dq.validRatePercent}%%)",
      f"  Isolated Corrupted Rows   : ${dq.invalidRowCount}%d",
      "  Error Breakdown by Type   :"
    )

    (baseLines ++ breakdownLines).mkString("\n")

  private def formatFinancialsSection(fin: OverallFinancialMetrics): String =
    val aovFormatted = fin.averageOrderValue.map(v => s"$$${v.setScale(2)}").getOrElse("N/A")
    List(
      "[2] OVERALL FINANCIAL METRICS",
      LightDivider,
      f"  Total Valid Orders        : ${fin.totalOrders}%d",
      f"  Unique Customers          : ${fin.uniqueCustomers}%d",
      f"  Total Units Sold          : ${fin.totalUnitsSold}%d",
      s"  Total Gross Revenue       : $$${fin.totalGrossRevenue.setScale(2)}",
      s"  Total Discounts Given     : $$${fin.totalDiscountGiven.setScale(2)}",
      s"  Total Net Revenue         : $$${fin.totalNetRevenue.setScale(2)}",
      s"  Average Order Value (AOV) : $aovFormatted"
    ).mkString("\n")

  private def formatCategorySection(categories: List[CategoryMetrics]): String =
    val header = f"  ${"Category"}%-16s | ${"Orders"}%6s | ${"Units"}%6s | ${"Gross Rev"}%12s | ${"Net Rev"}%12s | ${"Share"}%7s"
    val rows = categories.map { c =>
      val grossStr = s"$$${c.grossRevenue.setScale(2)}"
      val netStr   = s"$$${c.netRevenue.setScale(2)}"
      val shareStr = s"${c.revenueSharePercent.setScale(2)}%"
      f"  ${c.category.displayName}%-16s | ${c.orderCount}%6d | ${c.unitsSold}%6d | $grossStr%12s | $netStr%12s | $shareStr%7s"
    }
    (List("[3] PERFORMANCE BY PRODUCT CATEGORY", LightDivider, header, LightDivider) ++ rows).mkString("\n")

  private def formatRegionSection(regions: List[RegionMetrics]): String =
    val header = f"  ${"Region"}%-16s | ${"Orders"}%6s | ${"Units"}%6s | ${"Net Rev"}%12s | ${"Avg Order"}%12s | ${"Share"}%7s"
    val rows = regions.map { r =>
      val netStr   = s"$$${r.netRevenue.setScale(2)}"
      val aovStr   = s"$$${r.averageOrderValue.setScale(2)}"
      val shareStr = s"${r.revenueSharePercent.setScale(2)}%"
      f"  ${r.region.displayName}%-16s | ${r.orderCount}%6d | ${r.unitsSold}%6d | $netStr%12s | $aovStr%12s | $shareStr%7s"
    }
    (List("[4] PERFORMANCE BY GEOGRAPHICAL REGION", LightDivider, header, LightDivider) ++ rows).mkString("\n")

  private def formatTopProductsSection(products: List[ProductMetrics]): String =
    val header = f"  ${"Rank"}%-4s | ${"Product ID"}%-10s | ${"Product Name"}%-32s | ${"Units"}%5s | ${"Net Rev"}%11s"
    val rows = products.zipWithIndex.map { case (p, idx) =>
      val truncatedName =
        if p.productName.length > 32 then p.productName.take(29) + "..." else p.productName
      val netStr = s"$$${p.netRevenue.setScale(2)}"
      f"  #${idx + 1}%-3d | ${p.productId}%-10s | $truncatedName%-32s | ${p.unitsSold}%5d | $netStr%11s"
    }
    (List("[5] TOP SELLING PRODUCTS (BY NET REVENUE)", LightDivider, header, LightDivider) ++ rows).mkString("\n")

  private def formatTopCustomersSection(customers: List[CustomerMetrics]): String =
    val header = f"  ${"Rank"}%-4s | ${"Customer ID"}%-14s | ${"Orders"}%8s | ${"Total Units"}%12s | ${"Total Spent"}%14s"
    val rows = customers.zipWithIndex.map { case (c, idx) =>
      val spentStr = s"$$${c.totalSpent.setScale(2)}"
      f"  #${idx + 1}%-3d | ${c.customerId}%-14s | ${c.orderCount}%8d | ${c.totalUnitsBought}%12d | $spentStr%14s"
    }
    (List("[6] TOP CUSTOMERS (BY TOTAL SPEND)", LightDivider, header, LightDivider) ++ rows).mkString("\n")

  private def formatPaymentMethodSection(methods: List[PaymentMethodMetrics]): String =
    val header = f"  ${"Payment Method"}%-18s | ${"Orders"}%8s | ${"Net Revenue"}%14s | ${"Order Share"}%12s"
    val rows = methods.map { pm =>
      val netStr   = s"$$${pm.netRevenue.setScale(2)}"
      val shareStr = s"${pm.usageSharePercent.setScale(2)}%"
      f"  ${pm.paymentMethod.displayName}%-18s | ${pm.orderCount}%8d | $netStr%14s | $shareStr%12s"
    }
    (List("[7] PAYMENT METHOD DISTRIBUTION", LightDivider, header, LightDivider) ++ rows).mkString("\n")

  private def formatMonthlyTrendsSection(months: List[MonthlySalesMetrics]): String =
    val header = f"  ${"Year-Month"}%-14s | ${"Orders"}%8s | ${"Units Sold"}%12s | ${"Net Revenue"}%14s"
    val rows = months.map { m =>
      val netStr = s"$$${m.netRevenue.setScale(2)}"
      f"  ${m.yearMonth.toString}%-14s | ${m.orderCount}%8d | ${m.unitsSold}%12d | $netStr%14s"
    }
    (List("[8] MONTHLY REVENUE TRENDS", LightDivider, header, LightDivider) ++ rows).mkString("\n")

  private def formatIsolatedErrorsSection(errors: List[ValidationError]): String =
    val rows =
      if errors.isEmpty then List("  No corrupted records detected.")
      else errors.map(err => s"  - ${err.formattedMessage}")

    (List(s"[9] ISOLATED CORRUPTED RECORDS (${errors.size} REJECTED ROWS)", LightDivider) ++ rows).mkString("\n")
