package ecommerce.parser

import ecommerce.domain.{Category, FieldError, PaymentMethod, Region}
import java.time.LocalDate

/**
 * Pure, exception-free field validators for individual CSV columns.
 *
 * Every function in this object is a Total Function: for any arbitrary String input,
 * it deterministically returns an Either[FieldError, A] without throwing runtime exceptions.
 */
object FieldValidators:

  /** Regex matching a valid signed or unsigned decimal literal (e.g., "125.50", "-340.00", "0"). */
  private val DecimalPattern = """^[+-]?\d+(\.\d+)?$""".r

  /**
   * Validates that a required string field is non-empty after trimming whitespace.
   */
  def validateNonEmpty(fieldName: String, raw: String): Either[FieldError, String] =
    val trimmed = raw.trim
    Either.cond(
      trimmed.nonEmpty,
      trimmed,
      FieldError.EmptyField(fieldName)
    )

  /**
   * Safely parses a string into an Int using Scala's built-in Option-based parser,
   * and verifies that the resulting integer is strictly positive (> 0).
   */
  def validatePositiveInt(fieldName: String, raw: String): Either[FieldError, Int] =
    val trimmed = raw.trim
    if trimmed.isEmpty then Left(FieldError.EmptyField(fieldName))
    else
      trimmed.toIntOption
        .toRight(FieldError.InvalidInteger(fieldName, trimmed))
        .flatMap { value =>
          Either.cond(
            value > 0,
            value,
            FieldError.OutOfRange(fieldName, trimmed, "must be strictly greater than 0")
          )
        }

  /**
   * Safely parses a string into a BigDecimal without try/catch by pre-validating
   * lexical syntax with a pure regular expression, then checks that the value is strictly positive (> 0.0).
   */
  def validatePositiveDecimal(fieldName: String, raw: String): Either[FieldError, BigDecimal] =
    parseSafeBigDecimal(fieldName, raw).flatMap { value =>
      Either.cond(
        value > BigDecimal(0),
        value,
        FieldError.OutOfRange(fieldName, raw.trim, "must be strictly greater than 0.00")
      )
    }

  /**
   * Safely parses a discount rate and validates that it lies within the closed interval [0.00, 1.00].
   */
  def validateDiscount(fieldName: String, raw: String): Either[FieldError, BigDecimal] =
    parseSafeBigDecimal(fieldName, raw).flatMap { value =>
      Either.cond(
        value >= BigDecimal(0) && value <= BigDecimal(1),
        value,
        FieldError.OutOfRange(fieldName, raw.trim, "must be between 0.00 and 1.00 inclusive")
      )
    }

  /**
   * Safely parses an ISO-8601 calendar date (YYYY-MM-DD) without throwing exceptions.
   * Uses Java Time's ParsePosition API to inspect parsing results purely as values,
   * and verifies calendar validity (e.g., rejecting 2026-02-30).
   */
  def validateIsoDate(fieldName: String, raw: String): Either[FieldError, LocalDate] =
    val trimmed = raw.trim
    if trimmed.isEmpty then Left(FieldError.EmptyField(fieldName))
    else
      parseIsoDatePure(trimmed).toRight(
        FieldError.InvalidDate(fieldName, trimmed, "YYYY-MM-DD")
      )

  /**
   * Validates that a raw string matches one of the known Category ADT variants.
   */
  def validateCategory(fieldName: String, raw: String): Either[FieldError, Category] =
    val trimmed = raw.trim
    if trimmed.isEmpty then Left(FieldError.EmptyField(fieldName))
    else
      Category
        .fromString(trimmed)
        .toRight(FieldError.UnknownEnumValue(fieldName, trimmed, Category.supportedNames))

  /**
   * Validates that a raw string matches one of the known Region ADT variants.
   */
  def validateRegion(fieldName: String, raw: String): Either[FieldError, Region] =
    val trimmed = raw.trim
    if trimmed.isEmpty then Left(FieldError.EmptyField(fieldName))
    else
      Region
        .fromString(trimmed)
        .toRight(FieldError.UnknownEnumValue(fieldName, trimmed, Region.supportedNames))

  /**
   * Validates that a raw string matches one of the known PaymentMethod ADT variants.
   */
  def validatePaymentMethod(fieldName: String, raw: String): Either[FieldError, PaymentMethod] =
    val trimmed = raw.trim
    if trimmed.isEmpty then Left(FieldError.EmptyField(fieldName))
    else
      PaymentMethod
        .fromString(trimmed)
        .toRight(FieldError.UnknownEnumValue(fieldName, trimmed, PaymentMethod.supportedNames))

  /**
   * Internal helper that converts a String to BigDecimal safely without try/catch.
   * Because DecimalPattern guarantees valid numeric characters, BigDecimal(trimmed) is total on matching strings.
   */
  private def parseSafeBigDecimal(fieldName: String, raw: String): Either[FieldError, BigDecimal] =
    val trimmed = raw.trim
    if trimmed.isEmpty then Left(FieldError.EmptyField(fieldName))
    else if DecimalPattern.matches(trimmed) then Right(BigDecimal(trimmed))
    else Left(FieldError.InvalidDecimal(fieldName, trimmed))

  /**
   * Pure calendar date parser that validates YYYY-MM-DD format and exact month-day bounds
   * (including leap year rules) using Option combinators instead of throwing DateTimeParseException.
   */
  private def parseIsoDatePure(trimmed: String): Option[LocalDate] =
    trimmed.split("-", -1).toList match
      case yearStr :: monthStr :: dayStr :: Nil
          if yearStr.length == 4 && monthStr.length == 2 && dayStr.length == 2 =>
        for
          year  <- yearStr.toIntOption
          month <- monthStr.toIntOption if month >= 1 && month <= 12
          day   <- dayStr.toIntOption if day >= 1 && day <= maxDaysInMonth(year, month)
        yield LocalDate.of(year, month, day)
      case _ => None

  /**
   * Pure helper returning the exact number of days in a given month and year.
   */
  private def maxDaysInMonth(year: Int, month: Int): Int =
    month match
      case 1 | 3 | 5 | 7 | 8 | 10 | 12 => 31
      case 4 | 6 | 9 | 11              => 30
      case 2                           => if isLeapYear(year) then 29 else 28
      case _                           => 0

  /**
   * Pure Gregorian leap year predicate.
   */
  private def isLeapYear(year: Int): Boolean =
    (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
