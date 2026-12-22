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

/**
 * Gestore principale della connessione Bluetooth e dell'invio dei comandi di stampa ESC/POS
 * verso la stampante termica da 58mm (384 pixel/dots di larghezza).
 */
object PrintManager {

    private var selectedDevice: BluetoothDevice? = null
    private var pairedDevices = emptyList<BluetoothDevice>()

    private const val PRINTER_DPI = 203
    private const val PRINTER_WIDTH_MM = 48f // Larghezza stampabile reale di un rullino da 58mm
    private const val PRINTER_CHAR_PER_LINE = 40

    // 48mm * 203dpi / 25.4 = 383.6 => 384 Pixel/Dots reali supportati dalla testina termica
    private const val PRINTER_DOTS = 384

    private const val PREFS_NAME = "mtg_printer_prefs"
    private const val KEY_LAST_PRINTER_ADDRESS = "last_printer_address"

    /**
     * Elenca i dispositivi Bluetooth accoppiati, posizionando in prima posizione
     * l'ultimo dispositivo selezionato contrassegnato da una stella ★.
     */
    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun listDevices(context: Context): List<String> {
        val adapter = BluetoothAdapter.getDefaultAdapter()

        if (adapter == null || !adapter.isEnabled) {
            Toast.makeText(context, "Bluetooth non disponibile o spento", Toast.LENGTH_SHORT).show()
            return emptyList()
        }

        val lastAddress = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_PRINTER_ADDRESS, null)

        val bondedList = adapter.bondedDevices.toList()

        // Ordina mettendo l'ultimo dispositivo selezionato per primo in cima alla lista
        pairedDevices = bondedList.sortedByDescending { it.address == lastAddress }

        if (selectedDevice == null && !lastAddress.isNullOrBlank()) {
            selectedDevice = pairedDevices.firstOrNull { it.address == lastAddress }
        }

        return pairedDevices.map { device ->
            if (device.address == lastAddress) {
                "★ ${device.name} (${device.address}) [Ultima Selezionata]"
            } else {
                "${device.name} (${device.address})"
            }
        }
    }

    /**
     * Ritorna il dispositivo alla posizione specificata nella lista.
     */
    fun getDeviceAt(index: Int): BluetoothDevice = pairedDevices[index]

    /**
     * Imposta la stampante selezionata e ne salva l'indirizzo in SharedPreferences.
     */
    fun setSelectedDevice(device: BluetoothDevice, context: Context? = null) {
        selectedDevice = device
        context?.let { ctx ->
            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAST_PRINTER_ADDRESS, device.address)
                .apply()
        }
    }

    /**
     * Converte e invia la Bitmap alla stampante Bluetooth in background (Dispatchers.IO).
     */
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
                val connection = BluetoothConnection(device)

                printer = EscPosPrinter(
                    connection,
                    PRINTER_DPI,
                    PRINTER_WIDTH_MM,
                    PRINTER_CHAR_PER_LINE
                )

                // Ridimensiona la bitmap esattamente alla larghezza della testina termica (384px)
                val scaled = scaleToPrinterWidth(bitmap)

                Log.d("PRINT_DEBUG", "Bitmap finale ${scaled.width}x${scaled.height}")

                // Divide la bitmap in blocchi per evitare il saturamento della memoria del buffer della stampante
                val chunks = splitBitmap(scaled, 256)

                val builder = StringBuilder()

                chunks.forEach { chunk ->
                    val hex = PrinterTextParserImg.bitmapToHexadecimalString(
                        printer,
                        chunk
                    )
                    builder.append("[C]<img>")
                    builder.append(hex)
                    builder.append("</img>\n")
                }

                // Avanzamento carta di cortesia per evitare che la taglierina/strappo tagli l'ultima riga
                builder.append("\n\n\n")

                printer.printFormattedText(builder.toString())

            } catch (e: Exception) {
                Log.e("PRINT_ERROR", "Errore stampa", e)

                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        "Errore stampa: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }

            } finally {
                printer?.disconnectPrinter()
            }
        }
    }

    /**
     * Divide una Bitmap grande in blocchi orizzontali di altezza massima specificata.
     */
    fun splitBitmap(
        bitmap: Bitmap,
        chunkHeight: Int = 256
    ): List<Bitmap> {

        val result = mutableListOf<Bitmap>()
        var y = 0

        while (y < bitmap.height) {
            val height = minOf(chunkHeight, bitmap.height - y)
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

    /**
     * Stampa un'immagine di prova con bordi e diagonali per verificare l'allineamento della stampante.
     */
    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun testImage(context: Context) {
        val bmp = Bitmap.createBitmap(PRINTER_DOTS, 400, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)

        canvas.drawColor(Color.WHITE)

        val paint = Paint().apply {
            color = Color.BLACK
            strokeWidth = 8f
            style = Paint.Style.STROKE
        }

        canvas.drawRect(4f, 4f, (PRINTER_DOTS - 4).toFloat(), 396f, paint)
        canvas.drawLine(0f, 0f, PRINTER_DOTS.toFloat(), 400f, paint)
        canvas.drawLine(PRINTER_DOTS.toFloat(), 0f, 0f, 400f, paint)

        printBitmap(context, bmp)
    }

    /**
     * Scala proportionalmente la bitmap alla larghezza esatta supportata dalla stampante (384px).
     */
    private fun scaleToPrinterWidth(bitmap: Bitmap): Bitmap {
        val targetWidth = PRINTER_DOTS

        if (bitmap.width == targetWidth) return bitmap

        val ratio = targetWidth.toFloat() / bitmap.width.toFloat()
        val targetHeight = (bitmap.height * ratio).toInt()

        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }
}
