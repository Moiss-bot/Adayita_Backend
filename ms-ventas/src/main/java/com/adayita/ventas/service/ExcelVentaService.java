package com.adayita.ventas.service;

import com.adayita.ventas.dto.VentaResponse;
import com.adayita.ventas.dto.VentaDetalleResponse;
import com.adayita.ventas.model.EstadoPago;
import com.adayita.ventas.model.MetodoPago;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ExcelVentaService {

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final String[] ENCABEZADOS = {
            "Código de venta",
            "Fecha de venta",
            "Cliente",
            "Producto",
            "Cantidad",
            "Vendedor",
            "Total venta",
            "Efectivo",
            "Yape",
            "Deuda",
            "Estado"
    };

    private final HistorialVentaService historialService;

    public ExcelVentaService(
            HistorialVentaService historialService
    ) {
        this.historialService = historialService;
    }

    // EXPORTAR REPORTE DE VENTAS

    public byte[] exportarVentas(
            LocalDate desde,
            LocalDate hasta,
            Long clienteId,
            Long usuarioId,
            Long productoId,
            MetodoPago metodoPago,
            EstadoPago estadoPago
    ) {

        List<VentaResponse> ventas =
                historialService.consultarVentas(
                        desde,
                        hasta,
                        clienteId,
                        usuarioId,
                        productoId,
                        metodoPago,
                        estadoPago
                );

        try (
                Workbook workbook = new XSSFWorkbook();
                ByteArrayOutputStream output =
                        new ByteArrayOutputStream()
        ) {

            crearHojaResumen(
                    workbook,
                    ventas,
                    desde,
                    hasta
            );

            crearHojaVentas(
                    workbook,
                    ventas
            );

            workbook.write(output);

            return output.toByteArray();

        } catch (IOException ex) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se pudo generar el reporte Excel",
                    ex
            );
        }
    }

    // CREAR HOJA RESUMEN

    private void crearHojaResumen(
            Workbook workbook,
            List<VentaResponse> ventas,
            LocalDate desde,
            LocalDate hasta
    ) {

        Sheet sheet =
                workbook.createSheet("Resumen");

        CellStyle titulo = crearEstiloTitulo(workbook);
        CellStyle encabezado = crearEstiloEncabezado(workbook);
        CellStyle texto = crearEstiloTexto(workbook);
        CellStyle moneda = crearEstiloMoneda(workbook);

        Row filaTitulo = sheet.createRow(0);

        escribirTexto(
                filaTitulo,
                0,
                "POLLERÍA ADAYITA - RESUMEN DE VENTAS",
                titulo
        );

        sheet.addMergedRegion(
                new CellRangeAddress(0, 0, 0, 1)
        );

        filaTitulo.setHeightInPoints(30);

        Row filaPeriodo = sheet.createRow(2);

        escribirTexto(
                filaPeriodo,
                0,
                "Periodo",
                texto
        );

        escribirTexto(
                filaPeriodo,
                1,
                desde + " al " + hasta,
                texto
        );

        Row filaEncabezado = sheet.createRow(4);

        escribirTexto(
                filaEncabezado,
                0,
                "Concepto",
                encabezado
        );

        escribirTexto(
                filaEncabezado,
                1,
                "Resultado",
                encabezado
        );

        BigDecimal totalVendido = BigDecimal.ZERO;
        BigDecimal totalCobrado = BigDecimal.ZERO;
        BigDecimal totalEfectivo = BigDecimal.ZERO;
        BigDecimal totalYape = BigDecimal.ZERO;
        BigDecimal totalDeuda = BigDecimal.ZERO;

        long pagadas = 0;
        long parciales = 0;
        long pendientes = 0;

        for (VentaResponse venta : ventas) {

            totalVendido =
                    totalVendido.add(venta.total());

            totalCobrado =
                    totalCobrado.add(venta.totalPagado());

            totalEfectivo =
                    totalEfectivo.add(venta.totalEfectivo());

            totalYape =
                    totalYape.add(venta.totalYape());

            totalDeuda =
                    totalDeuda.add(venta.deuda());

            switch (venta.estadoPago()) {

                case PAGADO -> pagadas++;
                case PARCIAL -> parciales++;
                case PENDIENTE -> pendientes++;
            }
        }

        escribirResumenMoneda(
                sheet, 5, "Total vendido",
                totalVendido, texto, moneda
        );

        escribirResumenMoneda(
                sheet, 6, "Total cobrado",
                totalCobrado, texto, moneda
        );

        escribirResumenMoneda(
                sheet, 7, "Total efectivo",
                totalEfectivo, texto, moneda
        );

        escribirResumenMoneda(
                sheet, 8, "Total Yape",
                totalYape, texto, moneda
        );

        escribirResumenMoneda(
                sheet, 9, "Deuda pendiente",
                totalDeuda, texto, moneda
        );

        escribirResumenNumero(
                sheet, 11, "Cantidad de ventas",
                ventas.size(), texto
        );

        escribirResumenNumero(
                sheet, 12, "Ventas pagadas",
                pagadas, texto
        );

        escribirResumenNumero(
                sheet, 13, "Ventas parciales",
                parciales, texto
        );

        escribirResumenNumero(
                sheet, 14, "Ventas pendientes",
                pendientes, texto
        );

        sheet.setColumnWidth(0, 32 * 256);
        sheet.setColumnWidth(1, 32 * 256);

        sheet.createFreezePane(0, 5);
    }

    // CREAR HOJA DE VENTAS

    private void crearHojaVentas(
            Workbook workbook,
            List<VentaResponse> ventas
    ) {

        Sheet sheet =
                workbook.createSheet("Ventas");

        CellStyle titulo = crearEstiloTitulo(workbook);
        CellStyle encabezado = crearEstiloEncabezado(workbook);
        CellStyle texto = crearEstiloTexto(workbook);
        CellStyle moneda = crearEstiloMoneda(workbook);
        CellStyle totalMoneda = crearEstiloTotalMoneda(workbook);

        CellStyle pagado = crearEstiloEstado(
                workbook,
                IndexedColors.LIGHT_GREEN
        );

        CellStyle parcial = crearEstiloEstado(
                workbook,
                IndexedColors.LIGHT_YELLOW
        );

        CellStyle pendiente = crearEstiloEstado(
                workbook,
                IndexedColors.ROSE
        );

        Row filaTitulo = sheet.createRow(0);

        escribirTexto(
                filaTitulo,
                0,
                "POLLERÍA ADAYITA - REPORTE DE VENTAS",
                titulo
        );

        sheet.addMergedRegion(
                new CellRangeAddress(
                        0, 0, 0, ENCABEZADOS.length - 1
                )
        );

        filaTitulo.setHeightInPoints(30);

        Row filaEncabezado = sheet.createRow(2);

        for (int i = 0; i < ENCABEZADOS.length; i++) {

            escribirTexto(
                    filaEncabezado,
                    i,
                    ENCABEZADOS[i],
                    encabezado
            );
        }

        int numeroFila = 3;

        BigDecimal totalVendido = BigDecimal.ZERO;
        BigDecimal totalEfectivo = BigDecimal.ZERO;
        BigDecimal totalYape = BigDecimal.ZERO;
        BigDecimal totalDeuda = BigDecimal.ZERO;

        for (VentaResponse venta : ventas) {

            List<VentaDetalleResponse> detalles =
                    venta.detalles();

            if (detalles == null || detalles.isEmpty()) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "La venta " + venta.codigoVenta()
                                + " no tiene detalles"
                );
            }

            boolean primeraFila = true;

            for (VentaDetalleResponse detalle : detalles) {

                Row fila = sheet.createRow(numeroFila++);

                escribirTexto(
                        fila, 0,
                        venta.codigoVenta(), texto
                );

                escribirTexto(
                        fila, 1,
                        venta.fecha() == null
                                ? ""
                                : venta.fecha().format(FORMATO_FECHA),
                        texto
                );

                escribirTexto(
                        fila, 2,
                        venta.clienteNombre(), texto
                );

                escribirTexto(
                        fila, 3,
                        detalle.productoNombre(), texto
                );

                escribirNumero(
                        fila, 4,
                        detalle.cantidad(), texto
                );

                escribirTexto(
                        fila, 5,
                        venta.usuarioNombre(), texto
                );

                // Los importes se registran una sola vez
                // para evitar duplicar el total de la venta.

                if (primeraFila) {

                    escribirMoneda(
                            fila, 6,
                            venta.total(), moneda
                    );

                    escribirMoneda(
                            fila, 7,
                            venta.totalEfectivo(), moneda
                    );

                    escribirMoneda(
                            fila, 8,
                            venta.totalYape(), moneda
                    );

                    escribirMoneda(
                            fila, 9,
                            venta.deuda(), moneda
                    );

                    primeraFila = false;

                } else {

                    for (int columna = 6;
                         columna <= 9;
                         columna++) {

                        Cell celda = fila.createCell(columna);

                        celda.setCellStyle(moneda);
                    }
                }

                CellStyle estiloEstado =
                        switch (venta.estadoPago()) {

                            case PAGADO -> pagado;
                            case PARCIAL -> parcial;
                            case PENDIENTE -> pendiente;
                        };

                escribirTexto(
                        fila, 10,
                        venta.estadoPago().name(),
                        estiloEstado
                );
            }

            totalVendido =
                    totalVendido.add(venta.total());

            totalEfectivo =
                    totalEfectivo.add(venta.totalEfectivo());

            totalYape =
                    totalYape.add(venta.totalYape());

            totalDeuda =
                    totalDeuda.add(venta.deuda());
        }

        int ultimaFilaDatos = numeroFila - 1;

        // FILA DE TOTALES

        Row filaTotal = sheet.createRow(numeroFila);

        for (int columna = 0;
             columna < ENCABEZADOS.length;
             columna++) {

            Cell celda = filaTotal.createCell(columna);

            celda.setCellStyle(encabezado);
        }

        escribirTexto(
                filaTotal,
                0,
                "TOTALES GENERALES",
                encabezado
        );

        sheet.addMergedRegion(
                new CellRangeAddress(
                        numeroFila, numeroFila, 0, 5
                )
        );

        escribirMoneda(
                filaTotal, 6,
                totalVendido, totalMoneda
        );

        escribirMoneda(
                filaTotal, 7,
                totalEfectivo, totalMoneda
        );

        escribirMoneda(
                filaTotal, 8,
                totalYape, totalMoneda
        );

        escribirMoneda(
                filaTotal, 9,
                totalDeuda, totalMoneda
        );

        // FILTROS Y FORMATO

        if (ultimaFilaDatos >= 3) {

            sheet.setAutoFilter(
                    new CellRangeAddress(
                            2,
                            ultimaFilaDatos,
                            0,
                            ENCABEZADOS.length - 1
                    )
            );
        }

        sheet.createFreezePane(0, 3);

        int[] anchos = {
                19, 23, 28, 28, 12,
                20, 17, 17, 17, 17, 17
        };

        for (int i = 0; i < anchos.length; i++) {

            sheet.setColumnWidth(
                    i,
                    anchos[i] * 256
            );
        }

        sheet.setDisplayGridlines(false);
    }

    // ESTILO DEL TITULO

    private CellStyle crearEstiloTitulo(
            Workbook workbook
    ) {

        Font font = workbook.createFont();

        font.setBold(true);
        font.setFontHeightInPoints((short) 16);
        font.setColor(IndexedColors.WHITE.getIndex());

        CellStyle style = workbook.createCellStyle();

        style.setFont(font);

        style.setFillForegroundColor(
                IndexedColors.DARK_RED.getIndex()
        );

        style.setFillPattern(
                FillPatternType.SOLID_FOREGROUND
        );

        style.setAlignment(
                HorizontalAlignment.CENTER
        );

        style.setVerticalAlignment(
                VerticalAlignment.CENTER
        );

        return style;
    }

    // ESTILO DE ENCABEZADOS

    private CellStyle crearEstiloEncabezado(
            Workbook workbook
    ) {

        Font font = workbook.createFont();

        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());

        CellStyle style = workbook.createCellStyle();

        style.setFont(font);

        style.setFillForegroundColor(
                IndexedColors.DARK_RED.getIndex()
        );

        style.setFillPattern(
                FillPatternType.SOLID_FOREGROUND
        );

        style.setAlignment(
                HorizontalAlignment.CENTER
        );

        style.setVerticalAlignment(
                VerticalAlignment.CENTER
        );

        aplicarBordes(style);

        return style;
    }

    // ESTILO DE TEXTO

    private CellStyle crearEstiloTexto(
            Workbook workbook
    ) {

        CellStyle style = workbook.createCellStyle();

        style.setVerticalAlignment(
                VerticalAlignment.CENTER
        );

        style.setWrapText(true);

        aplicarBordes(style);

        return style;
    }

    // ESTILO DE MONEDA

    private CellStyle crearEstiloMoneda(
            Workbook workbook
    ) {

        CellStyle style = crearEstiloTexto(workbook);

        DataFormat formato =
                workbook.createDataFormat();

        style.setDataFormat(
                formato.getFormat("\"S/ \"#,##0.00")
        );

        style.setAlignment(
                HorizontalAlignment.RIGHT
        );

        return style;
    }

    // ESTILO DE TOTALES

    private CellStyle crearEstiloTotalMoneda(
            Workbook workbook
    ) {

        CellStyle style =
                crearEstiloMoneda(workbook);

        Font font = workbook.createFont();

        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());

        style.setFont(font);

        style.setFillForegroundColor(
                IndexedColors.DARK_RED.getIndex()
        );

        style.setFillPattern(
                FillPatternType.SOLID_FOREGROUND
        );

        return style;
    }

    // ESTILO SEGUN ESTADO DE PAGO

    private CellStyle crearEstiloEstado(
            Workbook workbook,
            IndexedColors color
    ) {

        CellStyle style =
                crearEstiloTexto(workbook);

        Font font = workbook.createFont();

        font.setBold(true);

        style.setFont(font);

        style.setFillForegroundColor(
                color.getIndex()
        );

        style.setFillPattern(
                FillPatternType.SOLID_FOREGROUND
        );

        style.setAlignment(
                HorizontalAlignment.CENTER
        );

        return style;
    }

    // APLICAR BORDES

    private void aplicarBordes(
            CellStyle style
    ) {

        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);

        short color =
                IndexedColors.GREY_25_PERCENT.getIndex();

        style.setTopBorderColor(color);
        style.setBottomBorderColor(color);
        style.setLeftBorderColor(color);
        style.setRightBorderColor(color);
    }

    // ESCRIBIR TEXTO

    private void escribirTexto(
            Row fila,
            int columna,
            String valor,
            CellStyle style
    ) {

        Cell celda = fila.createCell(columna);

        celda.setCellValue(
                valor == null ? "" : valor
        );

        celda.setCellStyle(style);
    }

    // ESCRIBIR NUMERO

    private void escribirNumero(
            Row fila,
            int columna,
            long valor,
            CellStyle style
    ) {

        Cell celda = fila.createCell(columna);

        celda.setCellValue(valor);

        celda.setCellStyle(style);
    }

    // ESCRIBIR MONEDA

    private void escribirMoneda(
            Row fila,
            int columna,
            BigDecimal valor,
            CellStyle style
    ) {

        Cell celda = fila.createCell(columna);

        celda.setCellValue(
                valor == null
                        ? 0.0
                        : valor.doubleValue()
        );

        celda.setCellStyle(style);
    }

    // ESCRIBIR RESUMEN MONETARIO

    private void escribirResumenMoneda(
            Sheet sheet,
            int numeroFila,
            String concepto,
            BigDecimal valor,
            CellStyle texto,
            CellStyle moneda
    ) {

        Row fila = sheet.createRow(numeroFila);

        escribirTexto(
                fila, 0, concepto, texto
        );

        escribirMoneda(
                fila, 1, valor, moneda
        );
    }

    // ESCRIBIR RESUMEN NUMERICO

    private void escribirResumenNumero(
            Sheet sheet,
            int numeroFila,
            String concepto,
            long valor,
            CellStyle style
    ) {

        Row fila = sheet.createRow(numeroFila);

        escribirTexto(
                fila, 0, concepto, style
        );

        escribirNumero(
                fila, 1, valor, style
        );
    }
}