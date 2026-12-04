package io.github.cristianamad0.cufe;

/** DIAN environment code ("TipoAmbiente") that goes at the end of the CUFE string. */
public enum Environment {

  /** Production ("Producción"): code {@code 1}. */
  PRODUCTION("1"),

  /** Enablement / testing ("Habilitación"): code {@code 2}. */
  TESTING("2");

  private final String code;

  Environment(String code) {
    this.code = code;
  }

  /**
   * Returns the code used in the CUFE.
   *
   * @return {@code "1"} or {@code "2"}
   */
  public String code() {
    return code;
  }
}
