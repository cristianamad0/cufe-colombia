# Changelog

## Sin publicar

- Pruebas de propiedades con miles de casos al azar y semilla fija, piso de cobertura que hace fallar el build si baja, y una tabla de promesas y cómo se comprueban en el README. No cambia el código publicado.

## 0.2.0

- `Cufe.cune`: CUNE del documento soporte de pago de nómina electrónica y de sus notas de ajuste, según el anexo técnico de la Resolución DIAN 000013 de 2021 (numeral 8.1).
- `PayrollData`: campos con el formato del anexo. Trunca los valores a dos decimales, calcula ValTolNE como devengado menos deducido y valida NIT y documento del trabajador.
- `PayrollData.deletion(...)`: nota de ajuste que elimina un documento, con valores en 0.00 y documento del trabajador 0.
- `PayrollDocumentType`: 102 (nómina) y 103 (nota de ajuste).

## 0.1.1

- El NIT del emisor solo acepta dígitos ASCII (0-9). Antes también aceptaba dígitos de otros alfabetos, como los arábigos orientales, que daban un CUFE que la DIAN nunca reconoce.

## 0.1.0

Primera versión.

- `Cufe.cufe`: CUFE de la factura electrónica, verificado con el ejemplo del anexo técnico de la DIAN.
- `Cufe.cude`: CUDE con el PIN del software.
- `Cufe.softwareSecurityCode` e `isWellFormed`.
- `InvoiceData`: campos con el formato de la DIAN; rechaza montos con más de dos decimales.
