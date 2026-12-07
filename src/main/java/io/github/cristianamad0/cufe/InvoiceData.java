package io.github.cristianamad0.cufe;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * The fields of an electronic invoice (or note) that go into its CUFE or CUDE, in the same terms as
 * the XML.
 *
 * <p>Amounts must have at most two decimals and match the XML exactly; they are written with two
 * decimals and a dot ({@code 1500000.00}). Taxes that do not apply are zero.
 *
 * @param number document number with its prefix ({@code NumFac}), for example {@code SETP990000002}
 * @param issueDate issue date ({@code FecFac}, {@code cbc:IssueDate})
 * @param issueTime issue time in Colombian time ({@code HorFac}, written {@code HH:mm:ss-05:00})
 * @param subtotal value before taxes ({@code ValFac}, {@code cac:LegalMonetaryTotal/cbc:LineExtensionAmount})
 * @param vat total VAT, tax code 01 ({@code ValImp1})
 * @param consumptionTax total consumption tax (INC), tax code 04 ({@code ValImp2})
 * @param icaTax total ICA, tax code 03 ({@code ValImp3})
 * @param total amount payable ({@code ValTot}, {@code cbc:PayableAmount})
 * @param issuerNit NIT of the issuer without check digit, dots or hyphen ({@code NitOFE})
 * @param buyerId identification of the buyer without check digit ({@code NumAdq})
 * @param environment production or testing ({@code TipoAmbiente})
 */
public record InvoiceData(
    String number,
    LocalDate issueDate,
    LocalTime issueTime,
    BigDecimal subtotal,
    BigDecimal vat,
    BigDecimal consumptionTax,
    BigDecimal icaTax,
    BigDecimal total,
    String issuerNit,
    String buyerId,
    Environment environment) {

  private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

  /**
   * Creates the data and checks it.
   *
   * @param number document number with prefix
   * @param issueDate issue date
   * @param issueTime issue time in Colombian time
   * @param subtotal value before taxes
   * @param vat VAT (code 01)
   * @param consumptionTax INC (code 04)
   * @param icaTax ICA (code 03)
   * @param total amount payable
   * @param issuerNit issuer NIT without check digit
   * @param buyerId buyer identification without check digit
   * @param environment production or testing
   * @throws IllegalArgumentException if a field is blank, an amount is negative or has more than
   *     two decimals
   */
  public InvoiceData {
    number = requireText(number, "number");
    Objects.requireNonNull(issueDate, "issueDate");
    Objects.requireNonNull(issueTime, "issueTime");
    subtotal = amount(subtotal, "subtotal");
    vat = amount(vat, "vat");
    consumptionTax = amount(consumptionTax, "consumptionTax");
    icaTax = amount(icaTax, "icaTax");
    total = amount(total, "total");
    issuerNit = requireDigits(issuerNit, "issuerNit");
    buyerId = requireText(buyerId, "buyerId");
    Objects.requireNonNull(environment, "environment");
  }

  /**
   * Builds the string the DIAN hashes, with a key at the place of the technical key: NumFac + FecFac
   * + HorFac + ValFac + "01" + ValImp1 + "04" + ValImp2 + "03" + ValImp3 + ValTot + NitOFE + NumAdq +
   * key + TipoAmbiente.
   *
   * @param key technical key for a CUFE, or software PIN for a CUDE
   * @return the concatenated string, before hashing
   */
  public String concatenate(String key) {
    return number
        + issueDate
        + issueTime.withNano(0).format(TIME)
        + "-05:00"
        + subtotal.toPlainString()
        + "01"
        + vat.toPlainString()
        + "04"
        + consumptionTax.toPlainString()
        + "03"
        + icaTax.toPlainString()
        + total.toPlainString()
        + issuerNit
        + buyerId
        + requireText(key, "key")
        + environment.code();
  }

  private static BigDecimal amount(BigDecimal value, String name) {
    Objects.requireNonNull(value, name);
    if (value.signum() < 0) {
      throw new IllegalArgumentException(name + " must not be negative");
    }
    try {
      return value.setScale(2, RoundingMode.UNNECESSARY);
    } catch (ArithmeticException e) {
      throw new IllegalArgumentException(
          name + " must have at most two decimals, as in the XML: " + value, e);
    }
  }

  private static String requireText(String value, String name) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(name + " must not be empty");
    }
    return value.trim();
  }

  private static String requireDigits(String value, String name) {
    String text = requireText(value, name);
    // Only ASCII digits: Character.isDigit also accepts other scripts (for example U+0669), which
    // would give a CUFE the DIAN never matches.
    if (!text.chars().allMatch(c -> c >= '0' && c <= '9')) {
      throw new IllegalArgumentException(name + " must contain only digits, without check digit");
    }
    return text;
  }
}
