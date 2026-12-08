package io.github.cristianamad0.cufe;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * The fields of an electronic payroll support document ("documento soporte de pago de nómina
 * electrónica") or of its adjustment note that go into its CUNE, as the DIAN technical annex
 * defines them (Resolución 000013 de 2021, numeral 8.1).
 *
 * <p>Amounts are written with a dot and two decimals, without thousands separators ({@code
 * 3500000.00}); the annex asks to truncate any further decimals, and this record does so. The total
 * ({@code ValTolNE}) is the accrued minus the deductions, as rule NIE189 requires.
 *
 * <p>For an adjustment note that deletes a document ("Eliminar"), use {@link #deletion}: the annex
 * fixes its amounts at {@code 0.00} and the employee document at {@code 0}.
 *
 * @param number document number with its prefix ({@code NumNE}, {@code NumeroSecuenciaXML/@Numero})
 * @param generationDate generation date in Colombia ({@code FecNE}, {@code @FechaGen})
 * @param generationTime generation time in Colombia ({@code HorNE}, {@code @HoraGen}, written {@code
 *     HH:mm:ss-05:00})
 * @param accrued total accrued ({@code ValDev}, {@code DevengadosTotal})
 * @param deductions total deductions ({@code ValDed}, {@code DeduccionesTotal})
 * @param employerNit NIT of the employer without check digit, dots or hyphen ({@code NitNE})
 * @param employeeId identification of the employee without dots or hyphens ({@code DocEmp})
 * @param type payroll document or adjustment note ({@code TipoXML})
 * @param environment production or testing ({@code TipAmb})
 */
public record PayrollData(
    String number,
    LocalDate generationDate,
    LocalTime generationTime,
    BigDecimal accrued,
    BigDecimal deductions,
    String employerNit,
    String employeeId,
    PayrollDocumentType type,
    Environment environment) {

  private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

  /**
   * Creates the data and checks it.
   *
   * @param number document number with prefix
   * @param generationDate generation date in Colombia
   * @param generationTime generation time in Colombia
   * @param accrued total accrued
   * @param deductions total deductions
   * @param employerNit employer NIT without check digit
   * @param employeeId employee identification without dots or hyphens
   * @param type payroll document or adjustment note
   * @param environment production or testing
   * @throws IllegalArgumentException if a field is blank, an amount is negative, the deductions
   *     exceed the accrued, the NIT has something other than digits or the employee identification
   *     has something other than letters and digits
   */
  public PayrollData {
    number = requireText(number, "number");
    Objects.requireNonNull(generationDate, "generationDate");
    Objects.requireNonNull(generationTime, "generationTime");
    accrued = amount(accrued, "accrued");
    deductions = amount(deductions, "deductions");
    if (deductions.compareTo(accrued) > 0) {
      throw new IllegalArgumentException(
          "deductions (" + deductions + ") must not exceed the accrued (" + accrued + ")");
    }
    employerNit = requireDigits(employerNit, "employerNit");
    employeeId = requireAlphanumeric(employeeId, "employeeId");
    Objects.requireNonNull(type, "type");
    Objects.requireNonNull(environment, "environment");
  }

  /**
   * Creates the data of an adjustment note that deletes a payroll document ("Eliminar"): amounts
   * {@code 0.00}, employee document {@code 0} and type 103.
   *
   * @param number number of the adjustment note, with prefix
   * @param generationDate generation date in Colombia
   * @param generationTime generation time in Colombia
   * @param employerNit employer NIT without check digit
   * @param environment production or testing
   * @return the data of the note
   */
  public static PayrollData deletion(
      String number,
      LocalDate generationDate,
      LocalTime generationTime,
      String employerNit,
      Environment environment) {
    return new PayrollData(number, generationDate, generationTime, BigDecimal.ZERO,
        BigDecimal.ZERO, employerNit, "0", PayrollDocumentType.ADJUSTMENT, environment);
  }

  /**
   * Returns the total paid ({@code ValTolNE}, {@code ComprobanteTotal}): accrued minus deductions.
   *
   * @return the total with two decimals
   */
  public BigDecimal total() {
    return accrued.subtract(deductions);
  }

  /**
   * Builds the string the DIAN hashes: NumNE + FecNE + HorNE + ValDev + ValDed + ValTolNE + NitNE +
   * DocEmp + TipoXML + Software-Pin + TipAmb.
   *
   * @param softwarePin PIN of the payroll software registered with the DIAN
   * @return the concatenated string, before hashing
   */
  public String concatenate(String softwarePin) {
    return number
        + generationDate
        + generationTime.withNano(0).format(TIME)
        + "-05:00"
        + accrued.toPlainString()
        + deductions.toPlainString()
        + total().toPlainString()
        + employerNit
        + employeeId
        + type.code()
        + requireText(softwarePin, "softwarePin")
        + environment.code();
  }

  /** Two decimals, truncating any others as the annex asks. */
  private static BigDecimal amount(BigDecimal value, String name) {
    Objects.requireNonNull(value, name);
    if (value.signum() < 0) {
      throw new IllegalArgumentException(name + " must not be negative");
    }
    return value.setScale(2, RoundingMode.DOWN);
  }

  private static String requireText(String value, String name) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(name + " must not be empty");
    }
    return value.trim();
  }

  private static String requireDigits(String value, String name) {
    String text = requireText(value, name);
    if (!text.chars().allMatch(c -> c >= '0' && c <= '9')) {
      throw new IllegalArgumentException(name + " must contain only digits, without check digit");
    }
    return text;
  }

  /** Passports and foreign documents can have letters; dots, hyphens and spaces are not allowed. */
  private static String requireAlphanumeric(String value, String name) {
    String text = requireText(value, name);
    boolean ok = text.chars().allMatch(c -> (c >= '0' && c <= '9') || (c >= 'A' && c <= 'Z')
        || (c >= 'a' && c <= 'z'));
    if (!ok) {
      throw new IllegalArgumentException(
          name + " must contain only letters and digits, without dots, hyphens or spaces");
    }
    return text;
  }
}
