package io.github.cristianamad0.cufe;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

/**
 * CUFE and CUDE of Colombian electronic invoicing (DIAN), CUNE of electronic payroll, and the
 * software security code.
 *
 * <p>CUFE = SHA-384(NumFac + FecFac + HorFac + ValFac + "01" + ValImp1 + "04" + ValImp2 + "03" +
 * ValImp3 + ValTot + NitOFE + NumAdq + ClTec + TipoAmbiente). The tests reproduce the DIAN annex
 * example exactly.
 *
 * <p>CUNE = SHA-384(NumNE + FecNE + HorNE + ValDev + ValDed + ValTolNE + NitNE + DocEmp + TipoXML +
 * Software-Pin + TipAmb), from the payroll technical annex (Resolución 000013 de 2021, numeral
 * 8.1).
 *
 * <pre>{@code
 * InvoiceData data = new InvoiceData(
 *     "323200000129", LocalDate.of(2019, 1, 16), LocalTime.of(10, 53, 10),
 *     new BigDecimal("1500000.00"), new BigDecimal("285000.00"), BigDecimal.ZERO, BigDecimal.ZERO,
 *     new BigDecimal("1785000.00"), "700085371", "800199436", Environment.PRODUCTION);
 * String cufe = Cufe.cufe(data, technicalKey);   // 96 hexadecimal characters
 * }</pre>
 *
 * <p>The CUFE only proves the data was not altered; the invoice is valid only once the DIAN
 * validates it.
 */
public final class Cufe {

  /** Public page of the DIAN to look up a document by its CUFE. */
  public static final String DIAN_SEARCH_PAGE = "https://catalogo-vpfe.dian.gov.co/User/SearchDocument";

  private Cufe() {}

  /**
   * Computes the CUFE of an electronic sales invoice.
   *
   * @param data the invoice fields
   * @param technicalKey technical key ("clave técnica") of the numbering range, given by the DIAN
   * @return the CUFE: 96 lowercase hexadecimal characters
   */
  public static String cufe(InvoiceData data, String technicalKey) {
    Objects.requireNonNull(data, "data");
    return sha384(data.concatenate(technicalKey));
  }

  /**
   * Computes the CUDE of a credit or debit note: same fields and order as the CUFE, with the
   * software PIN in place of the technical key.
   *
   * <p>Check this against the current DIAN technical annex for your document type; there is no
   * official worked example of a CUDE in the tests.
   *
   * @param data the note fields (number, totals and taxes of the note)
   * @param softwarePin PIN of the invoicing software registered with the DIAN
   * @return the CUDE: 96 lowercase hexadecimal characters
   */
  public static String cude(InvoiceData data, String softwarePin) {
    Objects.requireNonNull(data, "data");
    return sha384(data.concatenate(softwarePin));
  }

  /**
   * Computes the CUNE of an electronic payroll support document or of its adjustment note.
   *
   * <pre>{@code
   * PayrollData nomina = new PayrollData(
   *     "N00001", LocalDate.of(2020, 1, 16), LocalTime.of(10, 53, 10),
   *     new BigDecimal("3500000.00"), new BigDecimal("1000000.00"),
   *     "700085371", "800199436", PayrollDocumentType.PAYROLL, Environment.PRODUCTION);
   * String cune = Cufe.cune(nomina, softwarePin);   // 96 hexadecimal characters
   * }</pre>
   *
   * @param data the payroll fields
   * @param softwarePin PIN of the payroll software registered with the DIAN
   * @return the CUNE: 96 lowercase hexadecimal characters
   */
  public static String cune(PayrollData data, String softwarePin) {
    Objects.requireNonNull(data, "data");
    return sha384(data.concatenate(softwarePin));
  }

  /**
   * Computes the software security code ({@code sts:SoftwareSecurityCode}): SHA-384 of the software
   * id + PIN + document number.
   *
   * @param softwareId software identifier given by the DIAN
   * @param softwarePin PIN of the software
   * @param documentNumber document number with prefix
   * @return 96 lowercase hexadecimal characters
   */
  public static String softwareSecurityCode(
      String softwareId, String softwarePin, String documentNumber) {
    return sha384(require(softwareId, "softwareId") + require(softwarePin, "softwarePin")
        + require(documentNumber, "documentNumber"));
  }

  /**
   * Tells whether a text looks like a CUFE, CUDE or CUNE: 96 hexadecimal characters.
   *
   * @param text the text to check
   * @return true if it has the right shape; this does not prove the document exists
   */
  public static boolean isWellFormed(String text) {
    return text != null && text.matches("[0-9a-fA-F]{96}");
  }

  static String sha384(String text) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-384");
      return HexFormat.of().formatHex(digest.digest(text.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-384 is not available", e);
    }
  }

  private static String require(String value, String name) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(name + " must not be empty");
    }
    return value.trim();
  }
}
