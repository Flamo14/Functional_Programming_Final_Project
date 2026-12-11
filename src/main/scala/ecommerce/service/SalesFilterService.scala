package ecommerce.service

import ecommerce.domain.{Category, PaymentMethod, Region, SaleRecord}
import java.time.LocalDate

/**
 * Pure functional filtering and querying utilities for E-Commerce SaleRecords.
 *
 * Demonstrates Higher-Order Functions (HOFs), predicate composition, and immutable collection
 * transformations without side effects or mutable state.
 */
object SalesFilterService:

  /**
   * Type alias for a pure predicate over a SaleRecord.
   */
  type SalePredicate = SaleRecord => Boolean

  /**
   * Composes multiple SalePredicates into a single conjunction predicate (logical AND)
   * using foldLeft over an immutable list of predicates.
   */
  def combinePredicates(predicates: List[SalePredicate]): SalePredicate =
    record => predicates.foldLeft(true)((acc, predicate) => acc && predicate(record))

  /**
   * Filters a list of sales using a custom predicate function.
   */
  def filterSales(records: List[SaleRecord])(predicate: SalePredicate): List[SaleRecord] =
    records.filter(predicate)

  /**
   * Filters sales belonging to a specific product Category.
   */
  def byCategory(category: Category): SalePredicate =
    record => record.category == category

  /**
   * Filters sales belonging to a specific geographical Region.
   */
  def byRegion(region: Region): SalePredicate =
    record => record.region == region

  /**
   * Filters sales by a specific PaymentMethod.
   */
  def byPaymentMethod(method: PaymentMethod): SalePredicate =
    record => record.paymentMethod == method

  /**
   * Filters sales occurring within an inclusive calendar date range [from, to].
   */
  def byDateRange(from: LocalDate, to: LocalDate): SalePredicate =
    record => !record.orderDate.isBefore(from) && !record.orderDate.isAfter(to)

  /**
   * Filters sales whose net revenue is at least the specified minimum threshold.
   */
  def byMinNetRevenue(minAmount: BigDecimal): SalePredicate =
    record => record.netRevenue >= minAmount

  /**
   * Filters sales that received a discount strictly greater than 0.
   */
  val discountedOnly: SalePredicate =
    record => record.discount > BigDecimal(0)
