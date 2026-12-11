package ecommerce.parser

import ecommerce.domain.{FieldError, SaleRecord, ValidationError}

/**
 * Pure functional CSV parser and validator for E-Commerce Sales datasets.
 *
 * Implements Applicative-style error accumulation so that all field errors within a single
 * corrupted CSV row are collected and reported together, while isolating invalid rows from
 * valid SaleRecord instances without interrupting execution.
 */
object CsvSaleParser:

  /** Expected number of columns in the e-commerce sales CSV schema. */
  val ExpectedColumnCount: Int = 11

  /** Expected header column names in exact order. */
  val ExpectedHeader: List[String] = List(
    "order_id",
    "order_date",
    "customer_id",
    "product_id",
    "product_name",
    "category",
    "quantity",
    "unit_price",
    "discount",
    "region",
    "payment_method"
  )

  /**
   * Purely splits a single CSV line into fields, respecting double-quoted values that may contain commas.
   * Implemented via an immutable foldLeft state machine (zero mutable variables or loops).
   *
   * @param line Raw CSV row string
   * @return Immutable list of extracted column strings
   */
  def splitCsvLine(line: String): List[String] =
    // Using an immutable Tuple3 (currentField: Vector[Char], completedFields: Vector[String], inQuotes: Boolean)
    // to guarantee 100% pure immutable data structures throughout character folding.
    val (lastField, accumulatedFields, _) =
      line.foldLeft((Vector.empty[Char], Vector.empty[String], false)) {
        case ((currentChars, fields, inQuotes), char) =>
          char match
            case '"' =>
              (currentChars, fields, !inQuotes)
            case ',' if !inQuotes =>
              (Vector.empty[Char], fields :+ currentChars.mkString, inQuotes)
            case c =>
              (currentChars :+ c, fields, inQuotes)
      }

    (accumulatedFields :+ lastField.mkString).toList

  /**
   * Parses and validates a single CSV data row into Either a ValidationError or a valid SaleRecord.
   *
   * If the row has the expected 11 columns, all 11 fields are validated independently.
   * If one or more fields fail validation, all FieldErrors are accumulated into ValidationError.InvalidFields.
   *
   * @param lineNumber 1-based line number in the CSV file (used for accurate error reporting)
   * @param rawLine    Raw text of the CSV line
   * @return Right(SaleRecord) if all validations pass, or Left(ValidationError) otherwise
   */
  def parseRow(lineNumber: Int, rawLine: String): Either[ValidationError, SaleRecord] =
    if rawLine.trim.isEmpty then Left(ValidationError.EmptyRow(lineNumber))
    else
      val columns = splitCsvLine(rawLine)
      if columns.length != ExpectedColumnCount then
        Left(
          ValidationError.InvalidColumnCount(
            lineNumber = lineNumber,
            expectedColumns = ExpectedColumnCount,
            actualColumns = columns.length,
            rawLine = rawLine
          )
        )
      else
        validateColumns(lineNumber, rawLine, columns)

  /**
   * Validates all 11 extracted columns independently and accumulates any FieldErrors.
   */
  private def validateColumns(
      lineNumber: Int,
      rawLine: String,
      columns: List[String]
  ): Either[ValidationError, SaleRecord] =
    val orderIdRes       = FieldValidators.validateNonEmpty("order_id", columns(0))
    val orderDateRes     = FieldValidators.validateIsoDate("order_date", columns(1))
    val customerIdRes    = FieldValidators.validateNonEmpty("customer_id", columns(2))
    val productIdRes     = FieldValidators.validateNonEmpty("product_id", columns(3))
    val productNameRes   = FieldValidators.validateNonEmpty("product_name", columns(4))
    val categoryRes      = FieldValidators.validateCategory("category", columns(5))
    val quantityRes      = FieldValidators.validatePositiveInt("quantity", columns(6))
    val unitPriceRes     = FieldValidators.validatePositiveDecimal("unit_price", columns(7))
    val discountRes      = FieldValidators.validateDiscount("discount", columns(8))
    val regionRes        = FieldValidators.validateRegion("region", columns(9))
    val paymentMethodRes = FieldValidators.validatePaymentMethod("payment_method", columns(10))

    // Collect all Left(FieldError) results across all 11 validations to accumulate every error in the row
    val allResults: List[Either[FieldError, Any]] = List(
      orderIdRes,
      orderDateRes,
      customerIdRes,
      productIdRes,
      productNameRes,
      categoryRes,
      quantityRes,
      unitPriceRes,
      discountRes,
      regionRes,
      paymentMethodRes
    )

    val fieldErrors: List[FieldError] = allResults.collect { case Left(err) => err }

    if fieldErrors.nonEmpty then
      Left(ValidationError.InvalidFields(lineNumber, rawLine, fieldErrors))
    else
      // When fieldErrors is empty, all 11 Either values are guaranteed to be Right;
      // we still compose them purely via a for-comprehension without any unsafe .get calls.
      val recordEither: Either[FieldError, SaleRecord] =
        for
          orderId       <- orderIdRes
          orderDate     <- orderDateRes
          customerId    <- customerIdRes
          productId     <- productIdRes
          productName   <- productNameRes
          category      <- categoryRes
          quantity      <- quantityRes
          unitPrice     <- unitPriceRes
          discount      <- discountRes
          region        <- regionRes
          paymentMethod <- paymentMethodRes
        yield SaleRecord(
          orderId = orderId,
          orderDate = orderDate,
          customerId = customerId,
          productId = productId,
          productName = productName,
          category = category,
          quantity = quantity,
          unitPrice = unitPrice,
          discount = discount,
          region = region,
          paymentMethod = paymentMethod
        )

      recordEither.left.map(err => ValidationError.InvalidFields(lineNumber, rawLine, List(err)))

  /**
   * Parses an entire CSV dataset (list of raw lines), automatically skipping the header row
   * if present, and isolates all invalid rows from valid SaleRecord instances.
   *
   * Uses `partitionMap(identity)` to split `List[Either[ValidationError, SaleRecord]]`
   * into `(List[ValidationError], List[SaleRecord])` in a single pure functional pass.
   *
   * @param rawLines All lines read from the CSV file
   * @return A tuple of (isolated validation errors, valid sale records)
   */
  def parseDataset(rawLines: List[String]): (List[ValidationError], List[SaleRecord]) =
    val indexedNonBlankLines: List[(String, Int)] =
      rawLines.zipWithIndex
        .map { case (line, idx) => (line, idx + 1) } // 1-based line numbers
        .filterNot { case (line, _) => line.trim.isEmpty }

    val dataLines: List[(String, Int)] = indexedNonBlankLines match
      case (firstLine, _) :: tail if isHeaderRow(firstLine) => tail
      case other                                            => other

    dataLines
      .map { case (line, lineNum) => parseRow(lineNum, line) }
      .partitionMap(identity)

  /**
   * Pure predicate checking whether the first non-empty line is a CSV header row.
   */
  def isHeaderRow(line: String): Boolean =
    val normalizedColumns = splitCsvLine(line).map(_.trim.toLowerCase)
    normalizedColumns.headOption.contains("order_id") || normalizedColumns == ExpectedHeader
