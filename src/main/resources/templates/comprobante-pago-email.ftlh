<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="UTF-8">
    <title>Comprobante de Pago</title>
</head>
<body style="font-family: Arial, Helvetica, sans-serif; background-color: #f4f6f8; margin: 0; padding: 24px;">
<table role="presentation" width="100%" style="max-width: 560px; margin: 0 auto; background: #ffffff; border-radius: 10px; overflow: hidden; border: 1px solid #e5e7eb;">
    <tr>
        <td style="background-color: ${colorEncabezado}; color: #ffffff; padding: 24px; text-align: center;">
            <p style="margin: 0 0 6px 0; font-size: 12px; letter-spacing: 1.5px; text-transform: uppercase; opacity: 0.85;">Comprobante Digital</p>
            <h2 style="margin: 0; font-size: 22px;">${tituloEstado}</h2>
            <p style="margin: 10px 0 0 0; font-size: 28px; font-weight: bold;">$${monto} MXN</p>
        </td>
    </tr>
    <tr>
        <td style="padding: 24px;">
            <p style="margin: 0 0 16px 0; color: #374151; font-size: 14px;">
                ${descripcionEstado}
            </p>
            <table role="presentation" width="100%" style="border-collapse: collapse; font-size: 14px;">
                <tr>
                    <td style="padding: 8px 0; color: #6b7280; border-bottom: 1px solid #f3f4f6;">Estatus</td>
                    <td style="padding: 8px 0; color: ${colorEncabezado}; font-weight: bold; text-align: right; border-bottom: 1px solid #f3f4f6;">${etiquetaEstado}</td>
                </tr>
                <tr>
                    <td style="padding: 8px 0; color: #6b7280; border-bottom: 1px solid #f3f4f6;">Producto / Servicio</td>
                    <td style="padding: 8px 0; color: #111827; font-weight: bold; text-align: right; border-bottom: 1px solid #f3f4f6;">${producto} (${servicio})</td>
                </tr>
                <tr>
                    <td style="padding: 8px 0; color: #6b7280; border-bottom: 1px solid #f3f4f6;">Teléfono</td>
                    <td style="padding: 8px 0; color: #111827; font-weight: bold; text-align: right; border-bottom: 1px solid #f3f4f6;">${referencia}</td>
                </tr>
                <tr>
                    <td style="padding: 8px 0; color: #6b7280; border-bottom: 1px solid #f3f4f6;">Cuenta de cargo</td>
                    <td style="padding: 8px 0; color: #111827; font-weight: bold; text-align: right; border-bottom: 1px solid #f3f4f6;">${numeroCuenta}</td>
                </tr>
                <tr>
                    <td style="padding: 8px 0; color: #6b7280; border-bottom: 1px solid #f3f4f6;">Folio / Autorización</td>
                    <td style="padding: 8px 0; color: #0b4f6c; font-weight: bold; text-align: right; border-bottom: 1px solid #f3f4f6;">${numAutorizacion}</td>
                </tr>
                <tr>
                    <td style="padding: 8px 0; color: #6b7280; border-bottom: 1px solid #f3f4f6;">IDDocumento (Idempotencia)</td>
                    <td style="padding: 8px 0; color: #111827; font-family: monospace; text-align: right; border-bottom: 1px solid #f3f4f6;">${idDocumento}</td>
                </tr>
                <tr>
                    <td style="padding: 8px 0; color: #6b7280; border-bottom: 1px solid #f3f4f6;">UPC</td>
                    <td style="padding: 8px 0; color: #111827; font-family: monospace; text-align: right; border-bottom: 1px solid #f3f4f6;">${upc}</td>
                </tr>
                <tr>
                    <td style="padding: 8px 0; color: #6b7280;">Fecha y hora</td>
                    <td style="padding: 8px 0; color: #111827; text-align: right;">${fecha}</td>
                </tr>
            </table>
            <#if leyenda?has_content>
            <div style="margin: 18px 0 0 0; padding: 12px 14px; background-color: #f8fafc; border-left: 4px solid ${colorEncabezado}; border-radius: 4px;">
                <p style="margin: 0 0 4px 0; color: #374151; font-size: 12px; font-weight: bold; text-transform: uppercase; letter-spacing: 0.5px;">Leyenda del producto</p>
                <p style="margin: 0; color: #4b5563; font-size: 13px; line-height: 1.5;">${leyenda}</p>
            </div>
            </#if>
            <p style="margin: 20px 0 0 0; color: #6b7280; font-size: 12px;">
                Conserva este comprobante para cualquier aclaración. Este mensaje se generó automáticamente.
            </p>
        </td>
    </tr>
</table>
</body>
</html>
