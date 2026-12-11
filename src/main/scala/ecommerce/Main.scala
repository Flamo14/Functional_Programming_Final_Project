package ecommerce

import ecommerce.domain.{Category, SalesAnalyticsReport}
import ecommerce.io.{FileIo, IoError}
import ecommerce.parser.CsvSaleParser
import ecommerce.report.ReportFormatter
import ecommerce.service.{SalesAggregator, SalesFilterService}

/**
 * Application entry point (Imperative Shell) that wires the I/O boundaries
 * with the Pure Functional Core pipeline.
 *
 * Data Flow:
 *   Read Raw CSV (Edge I/O)
 *     -> Parse & Isolate Errors (Pure)
 *     -> Aggregate Analytics (Pure)
 *     -> Format Console, Markdown & CSV Reports (Pure)
 *     -> Print to Console & Save Report Files (Edge I/O)
 */
object Main:

  private val DefaultInputCsvPath       = "data/ecommerce_sales.csv"
  private val DefaultMarkdownReportPath = "data/sales_analytics_report.md"
  private val DefaultCategoryCsvPath    = "data/category_summary.csv"

  def main(args: Array[String]): Unit =
    val inputPath          = args.headOption.getOrElse(DefaultInputCsvPath)
    val markdownOutputPath = args.lift(1).getOrElse(DefaultMarkdownReportPath)
    val csvSummaryPath     = args.lift(2).getOrElse(DefaultCategoryCsvPath)

    // Execute the end-to-end pipeline composed via Either
    val pipelineResult: Either[IoError, String] =
      for
        rawLines <- FileIo.readLines(inputPath)
        // --- PURE FUNCTIONAL CORE START ---
        (isolatedErrors, validRecords) = CsvSaleParser.parseDataset(rawLines)
        analyticsReport: SalesAnalyticsReport = SalesAggregator.buildReport(
          errors = isolatedErrors,
          validRecords = validRecords
        )
        consoleReport  = ReportFormatter.formatConsoleReport(analyticsReport)
        markdownReport = ReportFormatter.formatMarkdownReport(analyticsReport)
        categoryCsv    = ReportFormatter.formatCategoryMetricsCsv(analyticsReport.byCategory)
        discountedElectronicsSummary = buildFilteredSliceSummary(validRecords)
        // --- PURE FUNCTIONAL CORE END ---
        _ <- FileIo.writeTextFile(markdownOutputPath, markdownReport)
        _ <- FileIo.writeTextFile(csvSummaryPath, categoryCsv)
      yield s"""$consoleReport
               |$discountedElectronicsSummary
               |Output Artifacts Successfully Written:
               |  - Markdown Report : $markdownOutputPath
               |  - Category CSV    : $csvSummaryPath""".stripMargin

    // Perform console output at the very end of the application boundary
    pipelineResult match
      case Right(finalConsoleOutput) =>
        println(finalConsoleOutput)
      case Left(ioError) =>
        Console.err.println(ioError.formattedMessage)

  /**
   * Demonstrates pure predicate composition using `SalesFilterService`:
   * filters valid records for discounted Electronics orders and computes their net revenue.
   */
  private def buildFilteredSliceSummary(validRecords: List[ecommerce.domain.SaleRecord]): String =
    val composedPredicate = SalesFilterService.combinePredicates(
      List(
        SalesFilterService.byCategory(Category.Electronics),
        SalesFilterService.discountedOnly
      )
    )
    val discountedElectronics = SalesFilterService.filterSales(validRecords)(composedPredicate)
    val sliceFinancials       = SalesAggregator.computeOverallFinancials(discountedElectronics)

    s"""[BONUS FILTER SLICE] Discounted Electronics Orders Only:
       |  Matching Orders : ${sliceFinancials.totalOrders}
       |  Units Sold      : ${sliceFinancials.totalUnitsSold}
       |  Net Revenue     : $$${sliceFinancials.totalNetRevenue}
       |""".stripMargin
