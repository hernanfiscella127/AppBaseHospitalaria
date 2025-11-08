package com.hernan.fiscela.basemovil.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.hernan.fiscela.basemovil.models.Consulta
import com.hernan.fiscela.basemovil.models.Paciente
import com.itextpdf.io.image.ImageDataFactory
import com.itextpdf.kernel.colors.ColorConstants
import com.itextpdf.kernel.colors.DeviceRgb
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.layout.Document
import com.itextpdf.layout.borders.Border
import com.itextpdf.layout.element.*
import com.itextpdf.layout.properties.TextAlignment
import com.itextpdf.layout.properties.UnitValue
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

object PdfGenerator {

    /**
     * Genera un PDF con la información del paciente y sus consultas
     */
    fun generarReportePaciente(
        context: Context,
        paciente: Paciente,
        consultas: List<Consulta>
    ): File {
        val pdfFile = File(context.cacheDir, "reporte_${paciente.iniciales}_${System.currentTimeMillis()}.pdf")

        // Crear escritor y documento PDF
        val writer = PdfWriter(pdfFile)
        val pdfDocument = PdfDocument(writer)
        val document = Document(pdfDocument)

        agregarEncabezado(document, paciente)

        agregarInformacionPaciente(document, paciente)

        if (consultas.isNotEmpty()) {
            agregarResumenEvolucion(document, consultas)
        }

        agregarHistorialConsultas(document, context, consultas)

        agregarPiePagina(document)

        document.close()

        return pdfFile
    }

    private fun agregarEncabezado(document: Document, paciente: Paciente) {
        val header = Paragraph("REPORTE MÉDICO")
            .setFontSize(24f)
            .setBold()
            .setTextAlignment(TextAlignment.CENTER)
            .setMarginBottom(10f)

        val subheader = Paragraph("Paciente: ${paciente.iniciales}")
            .setFontSize(16f)
            .setTextAlignment(TextAlignment.CENTER)
            .setMarginBottom(20f)

        document.add(header)
        document.add(subheader)

        // Línea separadora
        document.add(createSeparator())
    }

    private fun agregarInformacionPaciente(document: Document, paciente: Paciente) {
        val titulo = Paragraph("Información del Paciente")
            .setFontSize(14f)
            .setBold()
            .setMarginTop(10f)

        document.add(titulo)

        // Crear tabla de información
        val table = Table(UnitValue.createPercentArray(floatArrayOf(1f, 2f)))
            .useAllAvailableWidth()
            .setMarginTop(10f)

        // Estilo de celdas
        val colorFondo = DeviceRgb(240, 240, 240)

        agregarFilaTabla(table, "Iniciales:", paciente.iniciales, colorFondo)

        if (paciente.nombreCompleto.isNotBlank()) {
            agregarFilaTabla(table, "Nombre Completo:", paciente.nombreCompleto, colorFondo)
        }

        agregarFilaTabla(table, "Historia Clínica:", paciente.numeroHistoriaClinica, colorFondo)
        agregarFilaTabla(table, "Clasificación Funcional:", paciente.clasificacionFuncional, colorFondo)
        agregarFilaTabla(table, "Estado de Riesgo:", paciente.estadoRiesgo.uppercase(), colorFondo)

        val fechaUltimaConsulta = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            .format(Date(paciente.ultimaConsulta))
        agregarFilaTabla(table, "Última Consulta:", fechaUltimaConsulta, colorFondo)

        document.add(table)
        document.add(createSeparator())
    }

    private fun agregarResumenEvolucion(document: Document, consultas: List<Consulta>) {
        val titulo = Paragraph("Resumen de Evolución")
            .setFontSize(14f)
            .setBold()
            .setMarginTop(10f)

        document.add(titulo)

        // Calcular estadísticas
        val consultasConTest = consultas.filter { it.testCaminata6Min > 0 }

        if (consultasConTest.isNotEmpty()) {
            val promedioTest = consultasConTest.map { it.testCaminata6Min }.average().toInt()
            val maxTest = consultasConTest.maxOf { it.testCaminata6Min }
            val minTest = consultasConTest.minOf { it.testCaminata6Min }

            val table = Table(UnitValue.createPercentArray(floatArrayOf(1f, 1f, 1f, 1f)))
                .useAllAvailableWidth()
                .setMarginTop(10f)

            val colorHeader = DeviceRgb(52, 152, 219)

            // Headers
            table.addCell(createCellHeader("Total Consultas", colorHeader))
            table.addCell(createCellHeader("6MWT Promedio", colorHeader))
            table.addCell(createCellHeader("6MWT Máximo", colorHeader))
            table.addCell(createCellHeader("6MWT Mínimo", colorHeader))

            // Datos
            table.addCell(createCellData("${consultas.size}"))
            table.addCell(createCellData("$promedioTest m"))
            table.addCell(createCellData("$maxTest m"))
            table.addCell(createCellData("$minTest m"))

            document.add(table)
        }

        document.add(createSeparator())
    }

    private fun agregarHistorialConsultas(
        document: Document,
        context: Context,
        consultas: List<Consulta>
    ) {
        val titulo = Paragraph("Historial de Consultas (${consultas.size})")
            .setFontSize(14f)
            .setBold()
            .setMarginTop(10f)

        document.add(titulo)

        if (consultas.isEmpty()) {
            document.add(Paragraph("No hay consultas registradas.").setMarginTop(10f))
            return
        }

        consultas.sortedByDescending { it.fecha }.forEachIndexed { index, consulta ->
            agregarConsulta(document, context, consulta, index + 1)
        }
    }

    private fun agregarConsulta(
        document: Document,
        context: Context,
        consulta: Consulta,
        numero: Int
    ) {
        // Título de consulta
        val fechaFormato = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            .format(Date(consulta.fecha))

        val tituloConsulta = Paragraph("Consulta #$numero - $fechaFormato")
            .setFontSize(12f)
            .setBold()
            .setMarginTop(15f)
            .setBackgroundColor(DeviceRgb(230, 230, 230))
            .setPadding(5f)

        document.add(tituloConsulta)

        // Datos de la consulta
        val datosConsulta = Paragraph()
            .setMarginTop(5f)
            .setMarginLeft(10f)

        datosConsulta.add(Text("Clasificación Funcional: ").setBold())
        datosConsulta.add("${consulta.clasificacionFuncional}\n")

        if (consulta.presionArterialMedia > 0) {
            datosConsulta.add(Text("PAM: ").setBold())
            datosConsulta.add("${consulta.presionArterialMedia} mmHg\n")
        }

        if (consulta.testCaminata6Min > 0) {
            datosConsulta.add(Text("Test 6 Minutos: ").setBold())
            datosConsulta.add("${consulta.testCaminata6Min} metros\n")
        }

        if (consulta.notaClinica.isNotBlank()) {
            datosConsulta.add(Text("Nota Clínica: ").setBold())
            datosConsulta.add("${consulta.notaClinica}\n")
        }

        if (consulta.latitud != 0.0 && consulta.longitud != 0.0) {
            datosConsulta.add(Text("Ubicación: ").setBold())
            datosConsulta.add("Lat: ${"%.4f".format(consulta.latitud)}, Lon: ${"%.4f".format(consulta.longitud)}\n")
        }

        document.add(datosConsulta)

        // Agregar foto si existe
        if (consulta.fotoEstudioUrl.isNotEmpty()) {
            try {
                val bitmap = cargarImagenDesdeUri(context, consulta.fotoEstudioUrl)
                bitmap?.let {
                    val imageData = convertirBitmapAImageData(it)
                    val image = Image(imageData)
                        .setWidth(UnitValue.createPercentValue(60f))
                        .setMarginTop(10f)
                        .setMarginLeft(10f)

                    document.add(image)
                }
            } catch (e: Exception) {
                document.add(
                    Paragraph("(Imagen no disponible)")
                        .setItalic()
                        .setMarginLeft(10f)
                        .setFontSize(9f)
                )
            }
        }
    }

    private fun agregarPiePagina(document: Document) {
        val piePagina = Paragraph("\n\nGenerado el: ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())}")
            .setFontSize(9f)
            .setTextAlignment(TextAlignment.CENTER)
            .setMarginTop(20f)
            .setFontColor(ColorConstants.GRAY)

        document.add(piePagina)

        val appInfo = Paragraph("BaseMovil - Sistema de Gestión de Pacientes con Hipertensión Pulmonar")
            .setFontSize(8f)
            .setTextAlignment(TextAlignment.CENTER)
            .setFontColor(ColorConstants.GRAY)

        document.add(appInfo)
    }


    private fun createSeparator(): Paragraph {
        return Paragraph("────────────────────────────────────────────────")
            .setTextAlignment(TextAlignment.CENTER)
            .setMarginTop(10f)
            .setMarginBottom(10f)
            .setFontColor(ColorConstants.LIGHT_GRAY)
    }

    private fun agregarFilaTabla(
        table: Table,
        label: String,
        value: String,
        colorFondo: DeviceRgb
    ) {
        table.addCell(
            Cell().add(Paragraph(label).setBold())
                .setBackgroundColor(colorFondo)
                .setPadding(5f)
                .setBorder(Border.NO_BORDER)
        )
        table.addCell(
            Cell().add(Paragraph(value))
                .setPadding(5f)
                .setBorder(Border.NO_BORDER)
        )
    }

    private fun createCellHeader(text: String, color: DeviceRgb): Cell {
        return Cell().add(
            Paragraph(text)
                .setBold()
                .setFontColor(ColorConstants.WHITE)
        )
            .setBackgroundColor(color)
            .setTextAlignment(TextAlignment.CENTER)
            .setPadding(5f)
    }

    private fun createCellData(text: String): Cell {
        return Cell().add(Paragraph(text))
            .setTextAlignment(TextAlignment.CENTER)
            .setPadding(5f)
    }

    private fun cargarImagenDesdeUri(context: Context, uriString: String): Bitmap? {
        return try {
            val uri = Uri.parse(uriString)
            val inputStream = context.contentResolver.openInputStream(uri)
            BitmapFactory.decodeStream(inputStream)
        } catch (e: Exception) {
            null
        }
    }

    private fun convertirBitmapAImageData(bitmap: Bitmap): com.itextpdf.io.image.ImageData {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream)
        val byteArray = stream.toByteArray()
        return ImageDataFactory.create(byteArray)
    }
}