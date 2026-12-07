# Changelog

## 0.1.1

- El NIT del emisor solo acepta dígitos ASCII (0-9). Antes también aceptaba dígitos de otros alfabetos, como los arábigos orientales, que daban un CUFE que la DIAN nunca reconoce.

## 0.1.0

Primera versión.

- `Cufe.cufe`: CUFE de la factura electrónica, verificado con el ejemplo del anexo técnico de la DIAN.
- `Cufe.cude`: CUDE con el PIN del software.
- `Cufe.softwareSecurityCode` e `isWellFormed`.
- `InvoiceData`: campos con el formato de la DIAN; rechaza montos con más de dos decimales.
