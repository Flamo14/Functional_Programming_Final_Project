package ecommerce.domain

/**
 * Algebraic Data Type (Sum Type) representing a single field-level validation failure.
 * Used to model business rule and parsing errors as pure values without throwing exceptions.
 */
enum FieldError:
  case EmptyField(fieldName: String)
  case InvalidInteger(fieldName: String, rawValue: String)
  case InvalidDecimal(fieldName: String, rawValue: String)
  case InvalidDate(fieldName: String, rawValue: String, expectedFormat: String)
  case OutOfRange(fieldName: String, rawValue: String, constraint: String)
  case UnknownEnumValue(fieldName: String, rawValue: String, allowedValues: List[String])

  /**
   * Pure function returning a human-readable description of the field error.
   * Uses exhaustive pattern matching over the FieldError ADT.
   */
  def message: String = this match
    case EmptyField(field) =>
      s"Field '$field' cannot be empty"
    case InvalidInteger(field, raw) =>
      s"Field '$field' expects an integer, but got '$raw'"
    case InvalidDecimal(field, raw) =>
      s"Field '$field' expects a decimal number, but got '$raw'"
    case InvalidDate(field, raw, fmt) =>
      s"Field '$field' has invalid calendar date '$raw' (expected $fmt)"
    case OutOfRange(field, raw, constraint) =>
      s"Field '$field' value '$raw' violates constraint: $constraint"
    case UnknownEnumValue(field, raw, allowed) =>
      s"Field '$field' has unsupported value '$raw' (allowed: ${allowed.mkString(", ")})"

/**
 * Algebraic Data Type (Sum Type) representing a row-level validation failure in a CSV dataset.
 * Associates the 1-based CSV line number and raw line text with the specific reason(s) for rejection.
 */
enum ValidationError:
  /** The row was completely blank or contained only whitespace. */
  case EmptyRow(lineNumber: Int)

  /** The row did not contain the expected number of CSV columns. */
  case InvalidColumnCount(
      lineNumber: Int,
      expectedColumns: Int,
      actualColumns: Int,
      rawLine: String
  )

  /**
   * The row had the correct number of columns, but one or more fields failed validation.
   * Stores a non-empty list of all accumulated field errors for that row.
   */
  case InvalidFields(
      lineNumber: Int,
      rawLine: String,
      fieldErrors: List[FieldError]
  )

  /** Extracts the 1-based line number in the source CSV file where the error occurred. */
  def lineNumber: Int

  /**
   * Pure formatting function producing a detailed diagnostic message for logs and reports.
   */
  def formattedMessage: String = this match
    case EmptyRow(line) =>
      s"Line $line: Row is empty"
    case InvalidColumnCount(line, expected, actual, _) =>
      s"Line $line: Invalid column count (expected $expected columns, found $actual)"
    case InvalidFields(line, _, errors) =>
      val details = errors.map(_.message).mkString("; ")
      s"Line $line: [${errors.size} field error(s)] $details"
