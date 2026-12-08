package io.github.cristianamad0.cufe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;

/**
 * Expected hashes were computed independently with Python's hashlib over the strings below.
 *
 * <p>The example of the payroll technical annex (Resolución 000013 de 2021, numeral 8.1.1.3)
 * prints a CUNE, 16560dc8...3bac2, that is not the SHA-384 of its own string: it does not match
 * with the time written either as 10:53:10 or, as printed, 1053:10. So the test checks the string
 * of that example and the hash of that string, not the printed value.
 */
class CuneTest {

  private static final String EXAMPLE_STRING =
      "N000012020-01-1610:53:10-05:003500000.001000000.002500000.007000853718001994361026931";

  private static BigDecimal n(String value) {
    return new BigDecimal(value);
  }

  private static PayrollData annexExample() {
    return new PayrollData(
        "N00001",
        LocalDate.of(2020, 1, 16),
        LocalTime.of(10, 53, 10),
        n("3500000.00"),
        n("1000000.00"),
        "700085371",
        "800199436",
        PayrollDocumentType.PAYROLL,
        Environment.PRODUCTION);
  }

  @Test
  void buildsTheStringOfTheAnnexExample() {
    assertEquals(EXAMPLE_STRING, annexExample().concatenate("693"));
    assertEquals(n("2500000.00"), annexExample().total());
  }

  @Test
  void hashesTheAnnexExample() {
    assertEquals(
        "dae35b4dfdf10939502c96278feb97be1af6cd5653bd662ca29b5c9cdf2729464b51d272ba0008586cf153b46f87a2bd",
        Cufe.cune(annexExample(), "693"));
    assertTrue(Cufe.isWellFormed(Cufe.cune(annexExample(), "693")));
  }

  @Test
  void deletionNoteUsesZerosAndType103() {
    PayrollData note = PayrollData.deletion(
        "NAE1", LocalDate.of(2021, 6, 30), LocalTime.of(8, 0), "700085371", Environment.TESTING);
    assertEquals("NAE12021-06-3008:00:00-05:000.000.000.007000853710103123452",
        note.concatenate("12345"));
    assertEquals(
        "0e3fd29a55a0d2bc8e899340f560155adef75a6c86ecc7916d9ebc3f1cfba88d8739cf9610cf44c35c32143258b7bb2c",
        Cufe.cune(note, "12345"));
  }

  @Test
  void replacementNoteWithAPassport() {
    PayrollData note = new PayrollData(
        "NA23", LocalDate.of(2021, 7, 1), LocalTime.of(23, 59, 59),
        n("2750905.5"), n("310000"), "900123456", "AB12345",
        PayrollDocumentType.ADJUSTMENT, Environment.TESTING);
    assertEquals("NA232021-07-0123:59:59-05:002750905.50310000.002440905.50900123456AB12345103pin-xyz2",
        note.concatenate("pin-xyz"));
    assertEquals(
        "567fe4084d66afef49a96c4d6e3fffe3365b87af325ecaa6c6bddf48d8e5d0f2631bd855dcf93fb19043911d831593a3",
        Cufe.cune(note, "pin-xyz"));
  }

  @Test
  void extraDecimalsAreTruncatedAsTheAnnexAsks() {
    PayrollData data = new PayrollData(
        "N00", LocalDate.of(2026, 12, 1), LocalTime.of(7, 5, 9, 999_000_000),
        n("1000000.009"), BigDecimal.ZERO, "900123456", "101000000",
        PayrollDocumentType.PAYROLL, Environment.PRODUCTION);
    assertEquals(n("1000000.00"), data.accrued());
    assertEquals("N002026-12-0107:05:09-05:001000000.000.001000000.00900123456101000000102abc1",
        data.concatenate("abc"));
    assertEquals(
        "418a11d0ded0a21a5aea89aed4942b413b12ab2dd23d8ba42703a1a074b8fdd0377e09ab9633f388fb46947fe3edd827",
        Cufe.cune(data, "abc"));
  }

  @Test
  void rejectsBadData() {
    LocalDate day = LocalDate.of(2026, 1, 31);
    LocalTime time = LocalTime.NOON;
    assertThrows(IllegalArgumentException.class, () -> new PayrollData("N1", day, time,
        n("100"), n("200"), "900123456", "123", PayrollDocumentType.PAYROLL,
        Environment.PRODUCTION));
    assertThrows(IllegalArgumentException.class, () -> new PayrollData("N1", day, time,
        n("100"), BigDecimal.ZERO, "900.123.456", "123", PayrollDocumentType.PAYROLL,
        Environment.PRODUCTION));
    assertThrows(IllegalArgumentException.class, () -> new PayrollData("N1", day, time,
        n("100"), BigDecimal.ZERO, "900123456", "1.234.567", PayrollDocumentType.PAYROLL,
        Environment.PRODUCTION));
    assertThrows(IllegalArgumentException.class, () -> new PayrollData("N1", day, time,
        n("-1"), BigDecimal.ZERO, "900123456", "123", PayrollDocumentType.PAYROLL,
        Environment.PRODUCTION));
    assertThrows(IllegalArgumentException.class, () -> new PayrollData(" ", day, time,
        n("100"), BigDecimal.ZERO, "900123456", "123", PayrollDocumentType.PAYROLL,
        Environment.PRODUCTION));
    assertThrows(IllegalArgumentException.class, () -> annexExample().concatenate(" "));
  }
}
