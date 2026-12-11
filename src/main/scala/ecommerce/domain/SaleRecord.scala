package ecommerce.domain

import java.time.LocalDate
import scala.math.BigDecimal.RoundingMode

/**
 * Product category represented as an Algebraic Data Type (Sum Type).
 * Using an enum instead of raw Strings makes invalid categories unrepresentable in the domain.
 */
enum Category(val displayName: String):
  case Electronics extends Category("Electronics")
  case Furniture   extends Category("Furniture")
  case Sports      extends Category("Sports")
  case Books       extends Category("Books")
  case Apparel     extends Category("Apparel")

object Category:
  /**
   * Pure lookup function that safely converts a raw string into an Option[Category].
   * Case-insensitive matching after trimming whitespace.
   */
  def fromString(raw: String): Option[Category] =
    val normalized = raw.trim.toLowerCase
    Category.values.find(_.displayName.toLowerCase == normalized)

  /** List of all supported category names for error reporting. */
  val supportedNames: List[String] = Category.values.map(_.displayName).toList

/**
 * Geographical shipping region represented as an Algebraic Data Type (Sum Type).
 */
enum Region(val displayName: String):
  case Europe       extends Region("Europe")
  case NorthAmerica extends Region("North America")
  case Asia         extends Region("Asia")
  case SouthAmerica extends Region("South America")

object Region:
  /**
   * Pure lookup function that safely converts a raw string into an Option[Region].
   */
  def fromString(raw: String): Option[Region] =
    val normalized = raw.trim.toLowerCase
    Region.values.find(_.displayName.toLowerCase == normalized)

  /** List of all supported region names for error reporting. */
  val supportedNames: List[String] = Region.values.map(_.displayName).toList

/**
 * Supported payment channel represented as an Algebraic Data Type (Sum Type).
 */
enum PaymentMethod(val displayName: String):
  case CreditCard   extends PaymentMethod("CreditCard")
  case DebitCard    extends PaymentMethod("DebitCard")
  case PayPal       extends PaymentMethod("PayPal")
  case ApplePay     extends PaymentMethod("ApplePay")
  case BankTransfer extends PaymentMethod("BankTransfer")

object PaymentMethod:
  /**
   * Pure lookup function that safely converts a raw string into an Option[PaymentMethod].
   */
  def fromString(raw: String): Option[PaymentMethod] =
    val normalized = raw.trim.toLowerCase
    PaymentMethod.values.find(_.displayName.toLowerCase == normalized)

  /** List of all supported payment method names for error reporting. */
  val supportedNames: List[String] = PaymentMethod.values.map(_.displayName).toList

/**
 * Immutable domain model (Product Type) representing a single validated e-commerce sale record.
 *
 * Once an instance of SaleRecord is constructed by the parser, all business invariants
 * (non-empty IDs, quantity > 0, unitPrice > 0, discount in [0.0, 1.0]) are guaranteed to hold.
 *
 * @param orderId       Unique identifier of the order (e.g., "ORD-1001")
 * @param orderDate     Validated calendar date of the order
 * @param customerId    Unique identifier of the customer (e.g., "CUST-101")
 * @param productId     Unique SKU/identifier of the product (e.g., "PROD-01")
 * @param productName   Human-readable product title
 * @param category      Validated product category ADT
 * @param quantity      Number of units purchased (strictly positive: > 0)
 * @param unitPrice     Price per single unit before discount (strictly positive: > 0.0)
 * @param discount      Discount rate as a fraction between 0.00 and 1.00 inclusive
 * @param region        Validated geographical region ADT
 * @param paymentMethod Validated payment method ADT
 */
final case class SaleRecord(
    orderId: String,
    orderDate: LocalDate,
    customerId: String,
    productId: String,
    productName: String,
    category: Category,
    quantity: Int,
    unitPrice: BigDecimal,
    discount: BigDecimal,
    region: Region,
    paymentMethod: PaymentMethod
):
  /**
   * Pure derived calculation: Gross revenue before applying discounts.
   * Formula: quantity * unitPrice
   */
  def grossRevenue: BigDecimal =
    (unitPrice * BigDecimal(quantity)).setScale(2, RoundingMode.HALF_UP)

  /**
   * Pure derived calculation: Monetary value of the discount applied to this order line.
   * Formula: grossRevenue * discount
   */
  def discountAmount: BigDecimal =
    (grossRevenue * discount).setScale(2, RoundingMode.HALF_UP)

  /**
   * Pure derived calculation: Net revenue after subtracting the discount amount.
   * Formula: grossRevenue - discountAmount
   */
  def netRevenue: BigDecimal =
    (grossRevenue - discountAmount).setScale(2, RoundingMode.HALF_UP)
