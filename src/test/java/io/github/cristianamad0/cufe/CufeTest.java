package io.github.cristianamad0.cufe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class CufeTest {

  /** Worked example of the DIAN technical annex for electronic invoicing. */
  private static final String DIAN_TECHNICAL_KEY = "693ff6f2a553c3646a063436fd4dd9ded0311471";

  private static final String DIAN_CUFE =
      "8bb918b19ba22a694f1da11c643b5e9de39adf60311cf179179e9b33381030bc"
          + "d4c3c3f156c506ed5908f9276f5bd9b4";

  private static InvoiceData dianExample(Environment environment) {
    return new InvoiceData(
        "323200000129",
        LocalDate.of(2019, 1, 16),
        LocalTime.of(10, 53, 10),
        new BigDecimal("1500000.00"),
        new BigDecimal("285000.00"),
        BigDecimal.ZERO,
        BigDecimal.ZERO,
        new BigDecimal("1785000.00"),
        "700085371",
        "800199436",
        environment);
  }

  @Test
  void reproducesTheDianExample() {
    assertEquals(DIAN_CUFE, Cufe.cufe(dianExample(Environment.PRODUCTION), DIAN_TECHNICAL_KEY));
  }

  @Test
  void concatenatesTheFieldsInTheDianOrder() {
    assertEquals(
        "3232000001292019-01-1610:53:10-05:001500000.0001285000.00040.00030.00"
            + "1785000.00700085371800199436"
            + DIAN_TECHNICAL_KEY
            + "1",
        dianExample(Environment.PRODUCTION).concatenate(DIAN_TECHNICAL_KEY));
  }

  @Test
  void writesAmountsWithTwoDecimalsWhateverTheirScale() {
    InvoiceData data = new InvoiceData(
        "323200000129", LocalDate.of(2019, 1, 16), LocalTime.of(10, 53, 10, 999_000_000),
        new BigDecimal("1500000"), new BigDecimal("285000.0"), new BigDecimal("0"),
        new BigDecimal("0.000"), new BigDecimal("1785000"), "700085371", "800199436",
        Environment.PRODUCTION);
    assertEquals(DIAN_CUFE, Cufe.cufe(data, DIAN_TECHNICAL_KEY));
  }

  @Test
  void cudeUsesTheSoftwarePinAndTheEnvironment() {
    // Same formula with the PIN in place of the technical key; computed independently.
    assertEquals(
        "f58bc678898a1b26c4c3e385234e0c30480a7e8b190039fde3a68333f33ea26e"
            + "c678512b711c8c995b4ebbb21a2be953",
        Cufe.cude(dianExample(Environment.TESTING), "12345"));
  }

  @Test
  void softwareSecurityCode() {
    assertEquals(
        "8b43343acb54783065a8c4ac44d6592aca359bfdf0b78113c0793663ca39be7a"
            + "9a383d4743b8185d62bff81fecc17f29",
        Cufe.softwareSecurityCode(
            "0d2e2883-eb8e-4e48-9d89-9e1a87a9e413", "12345", "SETP990000002"));
  }

  @Test
  void rejectsAmountsThatWouldBeRounded() {
    IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () ->
        new InvoiceData(
            "SETP990000002", LocalDate.of(2026, 12, 4), LocalTime.NOON,
            new BigDecimal("100.005"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
            new BigDecimal("100.01"), "900123456", "222222222222", Environment.TESTING));
    assertTrue(e.getMessage().contains("subtotal"));
  }

  @Test
  void rejectsInvalidFields() {
    assertThrows(IllegalArgumentException.class, () -> new InvoiceData(
        "SETP990000002", LocalDate.of(2026, 12, 4), LocalTime.NOON,
        BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
        BigDecimal.TEN, "900123456-7", "222222222222", Environment.TESTING));
    assertThrows(IllegalArgumentException.class, () -> new InvoiceData(
        "SETP990000002", LocalDate.of(2026, 12, 4), LocalTime.NOON,
        BigDecimal.TEN.negate(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
        BigDecimal.TEN, "900123456", "222222222222", Environment.TESTING));
    assertThrows(IllegalArgumentException.class, () -> new InvoiceData(
        " ", LocalDate.of(2026, 12, 4), LocalTime.NOON,
        BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
        BigDecimal.TEN, "900123456", "222222222222", Environment.TESTING));
    assertThrows(IllegalArgumentException.class, () ->
        Cufe.cufe(dianExample(Environment.PRODUCTION), ""));
    // Digits of other scripts look like numbers but are not what the DIAN hashes.
    assertThrows(IllegalArgumentException.class, () -> new InvoiceData(
        "SETP990000002", LocalDate.of(2026, 12, 4), LocalTime.NOON,
        BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
        BigDecimal.TEN, "\u0669\u0660\u0660\u0661\u0662\u0663", "222222222222", Environment.TESTING));
  }

  @Test
  void checksTheShapeOfACufe() {
    assertTrue(Cufe.isWellFormed(DIAN_CUFE));
    assertTrue(Cufe.isWellFormed(DIAN_CUFE.toUpperCase()));
    assertFalse(Cufe.isWellFormed(DIAN_CUFE.substring(1)));
    assertFalse(Cufe.isWellFormed(DIAN_CUFE.replace('a', 'g')));
    assertFalse(Cufe.isWellFormed(null));
  }
}
