# cufe-colombia

[![CI](https://github.com/cristianamad0/cufe-colombia/actions/workflows/ci.yml/badge.svg)](https://github.com/cristianamad0/cufe-colombia/actions/workflows/ci.yml) [![Maven Central](https://img.shields.io/maven-central/v/io.github.cristianamad0/cufe-colombia)](https://central.sonatype.com/artifact/io.github.cristianamad0/cufe-colombia)

**CUFE** y **CUDE** de la facturación electrónica de Colombia (DIAN), con SHA-384, y el código de seguridad del software. Java 17+, **sin dependencias**.

- Reproduce exactamente el ejemplo del anexo técnico de la DIAN (está en las pruebas).
- Formatea los campos como los pide la DIAN: valores con dos decimales y punto, fecha `AAAA-MM-DD`, hora `HH:mm:ss-05:00`, impuestos 01 (IVA), 04 (INC) y 03 (ICA).
- Rechaza montos con más de dos decimales en vez de redondearlos: el CUFE solo coincide si los valores son idénticos a los del XML.

## Instalación

```xml
<dependency>
  <groupId>io.github.cristianamad0</groupId>
  <artifactId>cufe-colombia</artifactId>
  <version>0.1.1</version>
</dependency>
```

Gradle: `implementation("io.github.cristianamad0:cufe-colombia:0.1.1")`

## Uso

```java
InvoiceData factura = new InvoiceData(
    "323200000129",                    // NumFac: número con prefijo
    LocalDate.of(2019, 1, 16),         // FecFac
    LocalTime.of(10, 53, 10),          // HorFac (hora de Colombia)
    new BigDecimal("1500000.00"),      // ValFac: valor antes de impuestos
    new BigDecimal("285000.00"),       // IVA (01)
    BigDecimal.ZERO,                   // INC (04)
    BigDecimal.ZERO,                   // ICA (03)
    new BigDecimal("1785000.00"),      // ValTot: total a pagar
    "700085371",                       // NIT del emisor, sin DV
    "800199436",                       // identificación del adquiriente, sin DV
    Environment.PRODUCTION);           // 1 = producción, 2 = pruebas

String cufe = Cufe.cufe(factura, claveTecnica);
// "8bb918b19ba22a694f1da11c643b5e9de39adf60311cf179179e9b33381030bcd4c3c3f156c506ed5908f9276f5bd9b4"

String cude = Cufe.cude(notaCredito, pinDelSoftware);
String codigo = Cufe.softwareSecurityCode(softwareId, pinDelSoftware, "SETP990000002");

Cufe.isWellFormed(cufe);   // true: 96 caracteres hexadecimales
```

`factura.concatenate(claveTecnica)` devuelve la cadena antes del hash, útil para comparar con la que arma otro sistema cuando la DIAN rechaza un documento por CUFE inválido.

## Fórmula

```
CUFE = SHA-384(NumFac + FecFac + HorFac + ValFac + "01" + ValImp1 + "04" + ValImp2
               + "03" + ValImp3 + ValTot + NitOFE + NumAdq + ClTec + TipoAmbiente)
```

- **ClTec**: clave técnica del rango de numeración, la entrega la DIAN al autorizar la numeración.
- **CUDE** (notas crédito y débito, documento soporte, etc.): los mismos campos, con el **PIN del software** en lugar de la clave técnica.
- **SoftwareSecurityCode** = SHA-384(Id del software + PIN + número del documento).

## Antes de usarlo en producción

- El CUFE solo prueba que los datos no se alteraron. La factura es válida cuando la DIAN la valida.
- El CUFE tiene una prueba con el ejemplo oficial de la DIAN. El CUDE y el código de seguridad se prueban con la misma fórmula calculada de forma independiente, porque no hay un ejemplo oficial. Revisa el anexo técnico vigente para tu tipo de documento.
- Para consultar un documento: [catálogo de la DIAN](https://catalogo-vpfe.dian.gov.co/User/SearchDocument).
- Esto no es asesoría tributaria.

## Seguridad

[![OpenSSF Scorecard](https://api.scorecard.dev/projects/github.com/cristianamad0/cufe-colombia/badge)](https://scorecard.dev/viewer/?uri=github.com/cristianamad0/cufe-colombia)

Cada semana y en cada cambio a `main`, [OpenSSF Scorecard](https://scorecard.dev) revisa las prácticas de seguridad del repositorio: permisos de los workflows, acciones fijadas, dependencias al día y política de seguridad, entre otras. El detalle queda en la pestaña *Security* de GitHub.

## Contribuir

Mira [CONTRIBUTING.md](CONTRIBUTING.md). Ideas: CUDS del documento soporte, CUDE de nómina electrónica, armar `InvoiceData` leyendo el XML UBL.

## Licencia

[MIT](LICENSE)
