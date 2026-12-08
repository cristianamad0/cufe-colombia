package io.github.cristianamad0.cufe;

/**
 * Type of electronic payroll XML ("TipoXML", table 5.5.7 of the DIAN payroll technical annex) that
 * goes into the CUNE.
 */
public enum PayrollDocumentType {

  /** Payroll support document ({@code NominaIndividual}): code {@code 102}. */
  PAYROLL("102"),

  /**
   * Adjustment note of a payroll support document ({@code NominaIndividualDeAjuste}): code {@code
   * 103}.
   */
  ADJUSTMENT("103");

  private final String code;

  PayrollDocumentType(String code) {
    this.code = code;
  }

  /**
   * Returns the code used in the CUNE.
   *
   * @return {@code "102"} or {@code "103"}
   */
  public String code() {
    return code;
  }
}
