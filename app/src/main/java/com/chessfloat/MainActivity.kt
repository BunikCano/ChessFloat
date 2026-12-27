package com.chessfloat

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import java.util.concurrent.Executors

class MainActivity : Activity() {

    private val worker = Executors.newSingleThreadExecutor()

    private lateinit var fenInput: EditText
    private lateinit var board: BoardView
    private lateinit var status: TextView
    private lateinit var engine: StockfishEngine

    private var pendingBubbleStart = false

    private val startFen =
        "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.rgb(18, 22, 28)
        window.navigationBarColor = Color.rgb(18, 22, 28)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 18, 16, 16)
            setBackgroundColor(Color.rgb(18, 22, 28))
        }

        root.addView(TextView(this).apply {
            text = "CHESSFLOAT"
            textSize = 22f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(-1, 48))

        board = BoardView(this)
        root.addView(
            board,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        root.addView(TextView(this).apply {
            text = "FEN pozisyonu"
            setTextColor(Color.LTGRAY)
            textSize = 14f
        })

        fenInput = EditText(this).apply {
            setText(startFen)
            setTextColor(Color.WHITE)
            textSize = 12f
            minLines = 2
            maxLines = 3
            setPadding(10, 8, 10, 8)
            setBackgroundColor(Color.rgb(35, 42, 51))
        }

        root.addView(
            fenInput,
            LinearLayout.LayoutParams(
                -1,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        val buttons = LinearLayout(this)

        buttons.addView(Button(this).apply {
            text = "ANALİZ ET"
            setOnClickListener { analyzePosition() }
        }, LinearLayout.LayoutParams(0, 54, 1f))

        buttons.addView(Button(this).apply {
            text = "BAŞLANGIÇ"
            setOnClickListener {
                fenInput.setText(startFen)
                board.setPosition(startFen, null)
                status.text = "Başlangıç konumu."
            }
        }, LinearLayout.LayoutParams(0, 54, 1f))

        root.addView(buttons)

        val bubbleButtons = LinearLayout(this)

        bubbleButtons.addView(Button(this).apply {
            text = "BALONCUĞU AÇ"
            setOnClickListener {
                enableBubble()
            }
        }, LinearLayout.LayoutParams(0, 54, 1f))

        bubbleButtons.addView(Button(this).apply {
            text = "BALONCUĞU KAPAT"
            setOnClickListener {
                stopService(
                    Intent(
                        this@MainActivity,
                        OverlayBubbleService::class.java
                    )
                )

                Toast.makeText(
                    this@MainActivity,
                    "Baloncuk kapatıldı.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }, LinearLayout.LayoutParams(0, 54, 1f))

        root.addView(bubbleButtons)

        status = TextView(this).apply {
            text = "Motor hazırlanıyor…"
            setTextColor(Color.WHITE)
            textSize = 15f
            setPadding(4, 12, 4, 8)
        }

        root.addView(status)

        setContentView(root)

        board.setPosition(startFen, null)

        worker.execute {
            try {
                engine = StockfishEngine(this)

                runOnUiThread {
                    status.text = "Stockfish hazır · Çevrimdışı analiz"
                }

            } catch (e: Exception) {

                runOnUiThread {
                    status.text = "Motor başlatılamadı: ${e.message}"
                }
            }
        }
    }

    private fun enableBubble() {

        if (Settings.canDrawOverlays(this)) {

            val intent = Intent(
                this,
                OverlayBubbleService::class.java
            )

            if (android.os.Build.VERSION.SDK_INT >= 26) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }

            Toast.makeText(
                this,
                "Baloncuk etkinleştirildi.",
                Toast.LENGTH_SHORT
            ).show()

        } else {

            pendingBubbleStart = true

            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )

            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()

        if (pendingBubbleStart) {

            pendingBubbleStart = false

            if (Settings.canDrawOverlays(this)) {

                val intent = Intent(
                    this,
                    OverlayBubbleService::class.java
                )

                if (android.os.Build.VERSION.SDK_INT >= 26) {
                    startForegroundService(intent)
                } else {
                    startService(intent)
                }
            }
        }
    }

    private fun analyzePosition() {

        val fen = fenInput.text.toString().trim()

        if (!BoardView.isValidFen(fen)) {
            status.text = "FEN hatalı. Geçerli bir FEN gir."
            return
        }

        board.setPosition(fen, null)
        status.text = "Stockfish analiz ediyor…"

        worker.execute {
            try {
                val result = engine.analyze(fen, 12)

                runOnUiThread {
                    board.setPosition(fen, result.bestMove)
                    status.text =
                        "En iyi hamle: ${result.bestMove}\n${result.info}"
                }

            } catch (e: Exception) {

                runOnUiThread {
                    status.text = "Analiz hatası: ${e.message}"
                }
            }
        }
    }

    override fun onDestroy() {

        if (::engine.isInitialized) {
            engine.close()
        }

        worker.shutdownNow()

        super.onDestroy()
    }
}