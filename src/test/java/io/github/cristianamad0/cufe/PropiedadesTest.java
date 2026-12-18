package io.github.cristianamad0.cufe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HexFormat;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de propiedades: cada regla se revisa con miles de facturas generadas al azar, con una
 * semilla fija para que cualquier falla se pueda repetir.
 */
class PropiedadesTest {

  private static final long SEMILLA = 20261218L;
  private static final int CASOS = 5_000;

  private static BigDecimal valor(SplittableRandom azar) {
    return BigDecimal.valueOf(azar.nextLong(0, 10_000_000_000L), 2);
  }

  private static String cifras(SplittableRandom azar, int largo) {
    StringBuilder texto = new StringBuilder();
    for (int i = 0; i < largo; i++) {
      texto.append((char) ('0' + azar.nextInt(10)));
    }
    return texto.toString();
  }

  private static InvoiceData factura(SplittableRandom azar) {
    BigDecimal subtotal = valor(azar);
    BigDecimal iva = valor(azar);
    BigDecimal consumo = azar.nextBoolean() ? BigDecimal.ZERO : valor(azar);
    BigDecimal ica = azar.nextBoolean() ? BigDecimal.ZERO : valor(azar);
    return new InvoiceData(
        "SETP" + cifras(azar, azar.nextInt(1, 10)),
        LocalDate.of(2019, 1, 1).plusDays(azar.nextInt(4000)),
        LocalTime.ofSecondOfDay(azar.nextInt(86_400)),
        subtotal,
        iva,
        consumo,
        ica,
        subtotal.add(iva).add(consumo),
        cifras(azar, azar.nextInt(6, 11)),
        cifras(azar, azar.nextInt(6, 11)),
        azar.nextBoolean() ? Environment.PRODUCTION : Environment.TESTING);
  }

  private static String sha384(String texto) throws Exception {
    MessageDigest digest = MessageDigest.getInstance("SHA-384");
    return HexFormat.of().formatHex(digest.digest(texto.getBytes(StandardCharsets.UTF_8)));
  }

  @Test
  void elCufeEsElSha384DeLaCadenaDeLaDian() throws Exception {
    SplittableRandom azar = new SplittableRandom(SEMILLA);
    for (int i = 0; i < CASOS; i++) {
      InvoiceData datos = factura(azar);
      String clave = HexFormat.of().formatHex(new byte[] {(byte) azar.nextInt(), (byte) azar.nextInt()}) + "fc8eac422eba16e22ffd8c6f94b3f40a6e38162c";
      String cufe = Cufe.cufe(datos, clave);
      assertEquals(sha384(datos.concatenate(clave)), cufe, () -> datos.toString());
      assertTrue(Cufe.isWellFormed(cufe), () -> cufe);
    }
  }

  @Test
  void cambiarUnSoloDatoCambiaElCufe() {
    SplittableRandom azar = new SplittableRandom(SEMILLA + 1);
    for (int i = 0; i < CASOS; i++) {
      InvoiceData d = factura(azar);
      String clave = "clave-tecnica-" + azar.nextInt(1000);
      String original = Cufe.cufe(d, clave);
      BigDecimal centavo = new BigDecimal("0.01");
      InvoiceData otroTotal = new InvoiceData(d.number(), d.issueDate(), d.issueTime(), d.subtotal(), d.vat(),
          d.consumptionTax(), d.icaTax(), d.total().add(centavo), d.issuerNit(), d.buyerId(), d.environment());
      InvoiceData otroNumero = new InvoiceData(d.number() + "1", d.issueDate(), d.issueTime(), d.subtotal(), d.vat(),
          d.consumptionTax(), d.icaTax(), d.total(), d.issuerNit(), d.buyerId(), d.environment());
      InvoiceData otroDia = new InvoiceData(d.number(), d.issueDate().plusDays(1), d.issueTime(), d.subtotal(), d.vat(),
          d.consumptionTax(), d.icaTax(), d.total(), d.issuerNit(), d.buyerId(), d.environment());
      assertNotEquals(original, Cufe.cufe(otroTotal, clave), () -> "un centavo en " + d);
      assertNotEquals(original, Cufe.cufe(otroNumero, clave), () -> "el número en " + d);
      assertNotEquals(original, Cufe.cufe(otroDia, clave), () -> "la fecha en " + d);
      assertNotEquals(original, Cufe.cufe(d, clave + "x"), () -> "la clave en " + d);
    }
  }

  @Test
  void laFormaDeEscribirLosValoresNoCambiaElCufe() {
    SplittableRandom azar = new SplittableRandom(SEMILLA + 2);
    for (int i = 0; i < CASOS; i++) {
      InvoiceData d = factura(azar);
      InvoiceData sinCeros = new InvoiceData(d.number(), d.issueDate(), d.issueTime(),
          d.subtotal().stripTrailingZeros(), d.vat().stripTrailingZeros(),
          d.consumptionTax().stripTrailingZeros(), d.icaTax().stripTrailingZeros(),
          d.total().stripTrailingZeros(), d.issuerNit(), d.buyerId(), d.environment());
      assertEquals(Cufe.cufe(d, "k"), Cufe.cufe(sinCeros, "k"), () -> d.toString());
    }
  }
}
