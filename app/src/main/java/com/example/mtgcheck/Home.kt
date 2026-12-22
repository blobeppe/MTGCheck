package com.example.mtgcheck

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.content.Intent
import android.widget.Button
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.annotation.RequiresPermission
import androidx.appcompat.app.AlertDialog


class Home : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)


        enableEdgeToEdge()
        setContentView(R.layout.activity_home)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val searchButton = findViewById<Button>(R.id.searchButton)
        searchButton.setOnClickListener {

            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)

        }

        val queueButton = findViewById<Button>(R.id.queueButton)
        queueButton.setOnClickListener {
            startActivity(Intent(this, PrintQueueActivity::class.java))
        }

        val discordButton = findViewById<Button>(R.id.discord)
        discordButton.setOnClickListener {

            val intent = Intent(this, discord::class.java)
            startActivity(intent)

        }


        val momirButton = findViewById<Button>(R.id.momir)
        momirButton.setOnClickListener {

            val intent = Intent(this, momirvigsionary::class.java)
            startActivity(intent)

        }

        val tokenButton = findViewById<Button>(R.id.token)
        tokenButton.setOnClickListener {

            val intent = Intent(this, tokens::class.java)
            startActivity(intent)

        }

        val printConnect = findViewById<Button>(R.id.stampante)

        printConnect.setOnClickListener {


            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

                if (checkSelfPermission(
                        Manifest.permission.BLUETOOTH_CONNECT
                    ) != PackageManager.PERMISSION_GRANTED
                ) {

                    requestPermissions(
                        arrayOf(
                            Manifest.permission.BLUETOOTH_CONNECT,
                            Manifest.permission.BLUETOOTH_SCAN
                        ),
                        100
                    )

                }
            }

            val devices =
                PrintManager.listDevices(this)

            if (devices.isNotEmpty()) {

                androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Stampanti Bluetooth")
                    .setItems(devices.toTypedArray()) { _, which ->

                        val device =
                            PrintManager.getDeviceAt(which)

                        PrintManager.setSelectedDevice(device, this)

                        android.util.Log.d(
                            "PRINT_TEST",
                            "Stampante selezionata: ${device.name}"
                        )

                        Toast.makeText(
                            this,
                            "Selezionata: ${device.name}",
                            Toast.LENGTH_SHORT
                        ).show()

                        //PrintManager.testPrint(this)
                        //Log.d("PRINT_IMAGE", "ABOUT TO PRINT")
                        //PrintManager.testImage(this)
                        //PrintManager.testCardRenderAndPrint(this)
                    }
                    .show()


            }

        }


        val settingsButton =
            findViewById<Button>(R.id.setting)

        settingsButton.setOnClickListener {
            startActivity(
                Intent(this, Settings::class.java)
            )
        }


        val custombutton =
            findViewById<Button>(R.id.custom)

        custombutton.setOnClickListener {
            startActivity(
                Intent(this, CustomCard::class.java)
            )
        }

        val historyButton =
            findViewById<Button>(R.id.historyButton)

        historyButton.setOnClickListener {
            startActivity(
                Intent(this, HistoryActivity::class.java)
            )
        }


    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == 100) {

            if (
                grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED
            ) {

                val devices =
                    PrintManager.listDevices(this)

                if (devices.isNotEmpty()) {

                    AlertDialog.Builder(this)
                        .setTitle("Stampanti Bluetooth")
                        .setItems(devices.toTypedArray()) { _, which ->

                            val device =
                                PrintManager.getDeviceAt(which)

                            PrintManager.setSelectedDevice(device, this)
                            device.uuids?.forEach {

                                android.util.Log.d(
                                    "UUID_TEST",
                                    it.uuid.toString()
                                )
                            }

                            Toast.makeText(
                                this,
                                "Selezionata: ${device.name}",
                                Toast.LENGTH_SHORT
                            ).show()

                            //PrintManager.testImage(this)
                        }
                        .show()
                }


            }
        }


    }
}
