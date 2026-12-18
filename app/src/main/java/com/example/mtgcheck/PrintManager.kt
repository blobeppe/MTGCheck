package com.example.mtgcheck

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.util.Log
import android.widget.Toast
import androidx.annotation.RequiresPermission
import com.dantsu.escposprinter.EscPosPrinter
import com.dantsu.escposprinter.connection.bluetooth.BluetoothConnection
import com.dantsu.escposprinter.textparser.PrinterTextParserImg
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object PrintManager {

    private var selectedDevice: BluetoothDevice? = null
    private var pairedDevices = emptyList<BluetoothDevice>()


    private const val PRINTER_DPI = 203
    private const val PRINTER_WIDTH_MM = 48f // Larghezza stampabile reale di un rullino da 58mm
    private const val PRINTER_CHAR_PER_LINE = 40

    // 48mm * 203dpi / 25.4 = 383.6 => 384 Pixel/Dots reali supportati
    private const val PRINTER_DOTS = 384

    // -------------------- DEVICE --------------------

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun listDevices(context: Context): List<String> {
        val adapter = BluetoothAdapter.getDefaultAdapter()

        if (adapter == null || !adapter.isEnabled) {
            Toast.makeText(context, "Bluetooth non disponibile o spento", Toast.LENGTH_SHORT).show()
            return emptyList()
        }

        pairedDevices = adapter.bondedDevices.toList()
        return pairedDevices.map { "${it.name} (${it.address})" }
    }

    fun getDeviceAt(index: Int): BluetoothDevice = pairedDevices[index]

    fun setSelectedDevice(device: BluetoothDevice) {
        selectedDevice = device
    }

    // -------------------- PRINT IMAGE --------------------

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun printBitmap(
        context: Context,
        bitmap: Bitmap
    ) {
        val device = selectedDevice ?: run {
            Toast.makeText(
                context,
                "Nessuna stampante selezionata",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {

            var printer: EscPosPrinter? = null

            try {

                val connection =
                    BluetoothConnection(device)

                printer =
                    EscPosPrinter(
                        connection,
                        PRINTER_DPI,
                        PRINTER_WIDTH_MM,
                        PRINTER_CHAR_PER_LINE
                    )

                val scaled =
                    scaleToPrinterWidth(bitmap)

                Log.d(
                    "PRINT_DEBUG",
                    "Bitmap finale ${scaled.width}x${scaled.height}"
                )

                val chunks =
                    splitBitmap(
                        scaled,
                        256
                    )

                val builder = StringBuilder()

                chunks.forEach { chunk ->

                    val hex =
                        PrinterTextParserImg.bitmapToHexadecimalString(
                            printer,
                            chunk
                        )

                    builder.append("[C]<img>")
                    builder.append(hex)
                    builder.append("</img>\n")
                }

                builder.append("\n\n\n")

                printer.printFormattedText(
                    builder.toString()
                )

            } catch (e: Exception) {

                Log.e(
                    "PRINT_ERROR",
                    "Errore stampa",
                    e
                )

                withContext(Dispatchers.Main) {

                    Toast.makeText(
                        context,
                        e.message,
                        Toast.LENGTH_LONG
                    ).show()
                }

            } finally {

                printer?.disconnectPrinter()
            }
        }
    }

    fun splitBitmap(
        bitmap: Bitmap,
        chunkHeight: Int = 256
    ): List<Bitmap> {

        val result =
            mutableListOf<Bitmap>()

        var y = 0

        while (y < bitmap.height) {

            val height =
                minOf(
                    chunkHeight,
                    bitmap.height - y
                )

            result.add(
                Bitmap.createBitmap(
                    bitmap,
                    0,
                    y,
                    bitmap.width,
                    height
                )
            )

            y += chunkHeight
        }

        return result
    }
    // -------------------- TEST IMAGE --------------------

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun testImage(context: Context) {
        // Creiamo un'immagine alta 400px e larga 384px
        val bmp = Bitmap.createBitmap(PRINTER_DOTS, 400, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)

        canvas.drawColor(Color.WHITE)

        val paint = Paint().apply {
            color = Color.BLACK
            strokeWidth = 8f
            style = Paint.Style.STROKE // Disegna solo i contorni, non riempie
        }

        // Disegna un bordo visibile per testare i margini della stampante
        // Lasciamo 4px di margine per non tagliare lo stroke
        canvas.drawRect(4f, 4f, (PRINTER_DOTS - 4).toFloat(), 396f, paint)

        // Disegniamo una X al centro per confermare le proporzioni
        canvas.drawLine(0f, 0f, PRINTER_DOTS.toFloat(), 400f, paint)
        canvas.drawLine(PRINTER_DOTS.toFloat(), 0f, 0f, 400f, paint)

        printBitmap(context, bmp)
    }

    // -------------------- FIX CORE --------------------

    private fun scaleToPrinterWidth(bitmap: Bitmap): Bitmap {
        val targetWidth = PRINTER_DOTS

        if (bitmap.width == targetWidth) return bitmap

        val ratio = targetWidth.toFloat() / bitmap.width.toFloat()
        val targetHeight = (bitmap.height * ratio).toInt()

        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }
}