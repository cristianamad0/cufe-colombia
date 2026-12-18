# cufe-colombia

[![CI](https://github.com/cristianamad0/cufe-colombia/actions/workflows/ci.yml/badge.svg)](https://github.com/cristianamad0/cufe-colombia/actions/workflows/ci.yml) [![Maven Central](https://img.shields.io/maven-central/v/io.github.cristianamad0/cufe-colombia)](https://central.sonatype.com/artifact/io.github.cristianamad0/cufe-colombia) [![Javadoc](https://www.javadoc.io/badge/io.github.cristianamad0/cufe-colombia.svg)](https://www.javadoc.io/doc/io.github.cristianamad0/cufe-colombia) [![OpenSSF Best Practices](https://www.bestpractices.dev/projects/18209/badge)](https://www.bestpractices.dev/projects/18209)

[Español](README.md) · English

**CUFE** and **CUDE** codes of Colombian electronic invoicing (DIAN), the **CUNE** of electronic payroll, using SHA-384, and the software security code. Java 17+, **no dependencies**.

- Reproduces the example in the DIAN technical annex exactly (it is in the tests).
- Formats the fields the way the DIAN expects them: amounts with two decimals and a dot, date `YYYY-MM-DD`, time `HH:mm:ss-05:00`, taxes 01 (VAT), 04 (INC) and 03 (ICA).
- Rejects amounts with more than two decimals instead of rounding them: the CUFE only matches if the values are identical to the ones in the XML.
- Builds the CUNE of the electronic payroll document and of its adjustment notes, including the deletion note.

## Installation

```xml
<dependency>
  <groupId>io.github.cristianamad0</groupId>
  <artifactId>cufe-colombia</artifactId>
  <version>0.2.0</version>
</dependency>
```

Gradle: `implementation("io.github.cristianamad0:cufe-colombia:0.2.0")`

## Usage

```java
InvoiceData invoice = new InvoiceData(
    "323200000129",                    // NumFac: number with prefix
    LocalDate.of(2019, 1, 16),         // FecFac
    LocalTime.of(10, 53, 10),          // HorFac (Colombian time)
    new BigDecimal("1500000.00"),      // ValFac: amount before taxes
    new BigDecimal("285000.00"),       // VAT (01)
    BigDecimal.ZERO,                   // INC (04)
    BigDecimal.ZERO,                   // ICA (03)
    new BigDecimal("1785000.00"),      // ValTot: total to pay
    "700085371",                       // issuer NIT, without check digit
    "800199436",                       // buyer ID, without check digit
    Environment.PRODUCTION);           // 1 = production, 2 = testing

String cufe = Cufe.cufe(invoice, technicalKey);
// "8bb918b19ba22a694f1da11c643b5e9de39adf60311cf179179e9b33381030bcd4c3c3f156c506ed5908f9276f5bd9b4"

String cude = Cufe.cude(creditNote, softwarePin);
String code = Cufe.softwareSecurityCode(softwareId, softwarePin, "SETP990000002");

Cufe.isWellFormed(cufe);   // true: 96 hexadecimal characters
```

`invoice.concatenate(technicalKey)` returns the string before hashing. It helps to compare it with the one another system builds when the DIAN rejects a document for an invalid CUFE.

### Electronic payroll CUNE

```java
PayrollData payroll = new PayrollData(
    "N00001",                          // NumNE: number with prefix
    LocalDate.of(2020, 1, 16),         // FecNE (Colombian date)
    LocalTime.of(10, 53, 10),          // HorNE (Colombian time)
    new BigDecimal("3500000.00"),      // ValDev: total earnings
    new BigDecimal("1000000.00"),      // ValDed: total deductions
    "700085371",                       // employer NIT, without check digit
    "800199436",                       // employee ID
    PayrollDocumentType.PAYROLL,       // 102 = payroll, 103 = adjustment note
    Environment.PRODUCTION);           // 1 = production, 2 = testing

String cune = Cufe.cune(payroll, softwarePin);
payroll.total();                       // 2500000.00: ValTolNE = earnings - deductions

// Adjustment note that deletes a document: amounts 0.00 and employee ID 0
PayrollData deletion = PayrollData.deletion("NAE1", date, time, "700085371", Environment.PRODUCTION);
```

## Formula

```
CUFE = SHA-384(NumFac + FecFac + HorFac + ValFac + "01" + ValImp1 + "04" + ValImp2
               + "03" + ValImp3 + ValTot + NitOFE + NumAdq + ClTec + TipoAmbiente)
```

- **ClTec**: the technical key of the numbering range, issued by the DIAN when it authorizes the numbering.
- **CUDE** (credit and debit notes, support documents, etc.): the same fields, with the **software PIN** instead of the technical key.
- **SoftwareSecurityCode** = SHA-384(software ID + PIN + document number).

```
CUNE = SHA-384(NumNE + FecNE + HorNE + ValDev + ValDed + ValTolNE + NitNE + DocEmp
               + TipoXML + Software-Pin + TipAmb)
```

As defined in the electronic payroll technical annex (DIAN Resolution 000013 of 2021, section 8.1):

- **FecNE** `YYYY-MM-DD` and **HorNE** `HH:mm:ss-05:00`, in Colombian time.
- **ValDev**, **ValDed** and **ValTolNE**: with a decimal dot, truncated to two decimals, without thousands separators. ValTolNE is earnings minus deductions (rule NIE189).
- **NitNE**: employer NIT without dots, dashes or check digit. **DocEmp**: employee ID without dots or dashes.
- **TipoXML** (table 5.5.7): 102 for `NominaIndividual`, 103 for `NominaIndividualDeAjuste`. **TipAmb** (table 5.1.1): 1 production, 2 testing.
- **Software-Pin**: the PIN of the payroll software. It is not in the XML.
- In the **Eliminar** (deletion) adjustment note, ValDev, ValDed and ValTolNE are `0.00` and DocEmp is `0` (section 8.1.1.4).

## Before using it in production

- The CUFE only proves that the data was not altered. The invoice is valid once the DIAN validates it.
- The CUFE is tested with the official DIAN example. The CUDE and the security code are tested against the same formula computed independently, because there is no official example. Check the current technical annex for your document type.
- The CUNE is tested with the string from the payroll annex example and with independently computed hashes. The value printed in that example (section 8.1.1.3) is not the SHA-384 of its own string: it matches neither the time `10:53:10` nor the `1053:10` printed there, so the test does not use it.
- To look up a document: [DIAN catalog](https://catalogo-vpfe.dian.gov.co/User/SearchDocument).
- This is not tax advice.

## What is tested

Only what a test or the build checks:

- The worked example of the DIAN technical annex is reproduced exactly (`CufeTest`).
- The CUFE is the SHA-384 of the DIAN string, computed separately in `PropiedadesTest` for 5,000 random invoices.
- One more cent in the total, another number, another date or another technical key changes the CUFE; `1500` and `1500.00` give the same CUFE.
- CI builds and runs every test on Java 17 and 21, and JaCoCo fails the build if line or branch coverage drops below the floor set in `pom.xml`.

Not covered: the tests do not send invoices to the DIAN, so a correct CUFE does not mean the invoice was accepted.

## Security

[![OpenSSF Scorecard](https://api.scorecard.dev/projects/github.com/cristianamad0/cufe-colombia/badge)](https://scorecard.dev/viewer/?uri=github.com/cristianamad0/cufe-colombia)

CodeQL analyzes the code on every change, and [OpenSSF Scorecard](https://scorecard.dev) checks the repository's security practices every week and on every change to `main`. To report a vulnerability, see [SECURITY.md](SECURITY.md) (in Spanish; reports in English are welcome).

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) (it has an English section). Ideas: the CUDS of the support document, building `InvoiceData` from the UBL XML and `PayrollData` from the payroll XML.

## License

[MIT](LICENSE)
