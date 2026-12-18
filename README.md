# cufe-colombia

[![CI](https://github.com/cristianamad0/cufe-colombia/actions/workflows/ci.yml/badge.svg)](https://github.com/cristianamad0/cufe-colombia/actions/workflows/ci.yml) [![Maven Central](https://img.shields.io/maven-central/v/io.github.cristianamad0/cufe-colombia)](https://central.sonatype.com/artifact/io.github.cristianamad0/cufe-colombia) [![Javadoc](https://www.javadoc.io/badge/io.github.cristianamad0/cufe-colombia.svg)](https://www.javadoc.io/doc/io.github.cristianamad0/cufe-colombia) [![OpenSSF Best Practices](https://www.bestpractices.dev/projects/18209/badge)](https://www.bestpractices.dev/projects/18209)

Español · [English](README.en.md)

**CUFE** y **CUDE** de la facturación electrónica de Colombia (DIAN), **CUNE** de la nómina electrónica, con SHA-384, y el código de seguridad del software. Java 17+, **sin dependencias**.

- Reproduce exactamente el ejemplo del anexo técnico de la DIAN (está en las pruebas).
- Formatea los campos como los pide la DIAN: valores con dos decimales y punto, fecha `AAAA-MM-DD`, hora `HH:mm:ss-05:00`, impuestos 01 (IVA), 04 (INC) y 03 (ICA).
- Rechaza montos con más de dos decimales en vez de redondearlos: el CUFE solo coincide si los valores son idénticos a los del XML.
- Arma el CUNE del documento soporte de pago de nómina electrónica y de sus notas de ajuste, incluida la de eliminar.

## Instalación

```xml
<dependency>
  <groupId>io.github.cristianamad0</groupId>
  <artifactId>cufe-colombia</artifactId>
  <version>0.2.0</version>
</dependency>
```

Gradle: `implementation("io.github.cristianamad0:cufe-colombia:0.2.0")`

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

### CUNE de nómina electrónica

```java
PayrollData nomina = new PayrollData(
    "N00001",                          // NumNE: número con prefijo
    LocalDate.of(2020, 1, 16),         // FecNE (fecha de Colombia)
    LocalTime.of(10, 53, 10),          // HorNE (hora de Colombia)
    new BigDecimal("3500000.00"),      // ValDev: total devengado
    new BigDecimal("1000000.00"),      // ValDed: total deducido
    "700085371",                       // NIT del empleador, sin DV
    "800199436",                       // documento del trabajador
    PayrollDocumentType.PAYROLL,       // 102 = nómina, 103 = nota de ajuste
    Environment.PRODUCTION);           // 1 = producción, 2 = pruebas

String cune = Cufe.cune(nomina, pinDelSoftware);
nomina.total();                        // 2500000.00: ValTolNE = devengado - deducido

// Nota de ajuste que elimina un documento: valores en 0.00 y documento del trabajador 0
PayrollData eliminar = PayrollData.deletion("NAE1", fecha, hora, "700085371", Environment.PRODUCTION);
```

## Fórmula

```
CUFE = SHA-384(NumFac + FecFac + HorFac + ValFac + "01" + ValImp1 + "04" + ValImp2
               + "03" + ValImp3 + ValTot + NitOFE + NumAdq + ClTec + TipoAmbiente)
```

- **ClTec**: clave técnica del rango de numeración, la entrega la DIAN al autorizar la numeración.
- **CUDE** (notas crédito y débito, documento soporte, etc.): los mismos campos, con el **PIN del software** en lugar de la clave técnica.
- **SoftwareSecurityCode** = SHA-384(Id del software + PIN + número del documento).

```
CUNE = SHA-384(NumNE + FecNE + HorNE + ValDev + ValDed + ValTolNE + NitNE + DocEmp
               + TipoXML + Software-Pin + TipAmb)
```

Así lo define el anexo técnico de la nómina electrónica (Resolución DIAN 000013 de 2021, numeral 8.1):

- **FecNE** `AAAA-MM-DD` y **HorNE** `HH:mm:ss-05:00`, en hora de Colombia.
- **ValDev**, **ValDed** y **ValTolNE**: con punto decimal, truncados a dos decimales, sin separador de miles. ValTolNE es devengado menos deducido (regla NIE189).
- **NitNE**: NIT del empleador sin puntos, guiones ni dígito de verificación. **DocEmp**: documento del trabajador sin puntos ni guiones.
- **TipoXML** (tabla 5.5.7): 102 para `NominaIndividual`, 103 para `NominaIndividualDeAjuste`. **TipAmb** (tabla 5.1.1): 1 producción, 2 pruebas.
- **Software-Pin**: el PIN del software de nómina. No va en el XML.
- En la nota de ajuste tipo **Eliminar**, ValDev, ValDed y ValTolNE son `0.00` y DocEmp es `0` (numeral 8.1.1.4).

## Antes de usarlo en producción

- El CUFE solo prueba que los datos no se alteraron. La factura es válida cuando la DIAN la valida.
- El CUFE tiene una prueba con el ejemplo oficial de la DIAN. El CUDE y el código de seguridad se prueban con la misma fórmula calculada de forma independiente, porque no hay un ejemplo oficial. Revisa el anexo técnico vigente para tu tipo de documento.
- El CUNE se prueba con la cadena del ejemplo del anexo de nómina y con hashes calculados aparte. El valor que imprime ese ejemplo (numeral 8.1.1.3) no es el SHA-384 de su propia cadena: no coincide ni con la hora `10:53:10` ni con la `1053:10` que aparece impresa. Por eso la prueba no lo usa.
- Para consultar un documento: [catálogo de la DIAN](https://catalogo-vpfe.dian.gov.co/User/SearchDocument).
- Esto no es asesoría tributaria.

## Promesas y cómo se comprueban

Solo aparece aquí lo que una prueba o el build revisa. Las pruebas de propiedades generan miles de casos al azar con una semilla fija, así que si una falla, el mensaje trae el caso y se repite igual.

| Promesa | Cómo se comprueba |
| --- | --- |
| Reproduce el ejemplo del anexo técnico de la DIAN | `CufeTest`, con los datos del ejemplo publicado. |
| El CUFE es el SHA-384 de la cadena que define la DIAN | `PropiedadesTest` calcula el SHA-384 aparte y lo compara en 5.000 facturas al azar. |
| Un centavo de más en el total, otro número, otra fecha u otra clave técnica cambian el CUFE | `PropiedadesTest`, en las mismas facturas. |
| `1500` y `1500.00` dan el mismo CUFE | `PropiedadesTest`, con valores al azar. |
| No trae dependencias | Se ve en `pom.xml`: la única dependencia es JUnit, y solo para las pruebas. |
| Funciona en Java 17 y 21 | CI compila y corre todas las pruebas en ambas versiones en cada cambio. |
| La cobertura no baja | JaCoCo mide líneas y ramas cubiertas; el build falla si quedan por debajo del piso fijado en `pom.xml`. La cifra de cada ejecución aparece en el resumen del job de CI. |
| Los casos conocidos dan el resultado esperado | 14 pruebas de ejemplo con valores escritos a mano. |

No cubren: las pruebas no envían facturas a la DIAN; un CUFE correcto no dice que la factura haya sido validada.

## Seguridad

[![OpenSSF Scorecard](https://api.scorecard.dev/projects/github.com/cristianamad0/cufe-colombia/badge)](https://scorecard.dev/viewer/?uri=github.com/cristianamad0/cufe-colombia)

Cada semana y en cada cambio a `main`, [OpenSSF Scorecard](https://scorecard.dev) revisa las prácticas de seguridad del repositorio: permisos de los workflows, acciones fijadas, dependencias al día y política de seguridad, entre otras. El detalle queda en la pestaña *Security* de GitHub.

Además, [CodeQL](https://codeql.github.com) revisa el código y los workflows en cada pull request, las acciones están fijadas por SHA y [SECURITY.md](SECURITY.md) explica cómo reportar una vulnerabilidad.

## Contribuir

Mira [CONTRIBUTING.md](CONTRIBUTING.md). Ideas: CUDS del documento soporte, armar `InvoiceData` leyendo el XML UBL y `PayrollData` leyendo el XML de nómina.

## Licencia

[MIT](LICENSE)
