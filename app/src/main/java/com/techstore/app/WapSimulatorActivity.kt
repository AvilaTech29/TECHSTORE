
package com.techstore.app

import android.os.Bundle
import android.util.Log
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.xmlpull.v1.XmlPullParserException

class WapSimulatorActivity : AppCompatActivity() {

    private lateinit var txtCardTitle: TextView
    private lateinit var txtCardBody: TextView
    private lateinit var txtCardCounter: TextView
    private lateinit var btnNextCard: Button
    private lateinit var webViewXhtml: WebView

    private var cards: List<WmlCard> = emptyList()
    private var currentIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_wap_simulator)

        txtCardTitle = findViewById(R.id.txtCardTitle)
        txtCardBody = findViewById(R.id.txtCardBody)
        txtCardCounter = findViewById(R.id.txtCardCounter)
        btnNextCard = findViewById(R.id.btnNextCard)
        webViewXhtml = findViewById(R.id.webViewXhtml)

        configurarWebView()
        cargarWml()
        cargarXhtml()
        probarErrorWml()

        btnNextCard.setOnClickListener {
            avanzarTarjeta()
        }
    }

    private fun cargarWml() {
        try {
            cards = WmlParser(this).parse()

            if (cards.isEmpty()) {
                Toast.makeText(
                    this,
                    "No se encontraron tarjetas WML",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            currentIndex = 0

            Log.i("TALLER_WAP", "Total de tarjetas: ${cards.size}")

            mostrarTarjeta()

            val bytesWml = assets.open("flujo_wap.wml").use {
                it.readBytes().size
            }

            Log.i("TALLER_WAP", "Tamaño WML: $bytesWml bytes")

        } catch (e: Exception) {
            Log.e("TALLER_WAP", "Error al interpretar WML", e)

            Toast.makeText(
                this,
                "Error al cargar el archivo WML: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun mostrarTarjeta() {
        if (cards.isEmpty()) return

        val card = cards[currentIndex]

        txtCardTitle.text = card.title
        txtCardBody.text = card.body
        txtCardCounter.text = "Tarjeta ${currentIndex + 1} de ${cards.size}"

        btnNextCard.isEnabled = card.nextCardId != null

        btnNextCard.text = if (card.nextCardId != null) {
            "SIGUIENTE"
        } else {
            "FINALIZADO"
        }
    }

    private fun avanzarTarjeta() {
        if (cards.isEmpty()) return

        val currentCard = cards[currentIndex]
        val nextId = currentCard.nextCardId

        if (nextId == null) return

        val nextIndex = cards.indexOfFirst {
            it.id == nextId
        }

        if (nextIndex != -1) {
            currentIndex = nextIndex
            mostrarTarjeta()

            Log.i(
                "TALLER_WAP",
                "Transición local: ${currentCard.id} -> $nextId"
            )
        } else {
            Log.e(
                "TALLER_WAP",
                "No se encontró la tarjeta destino: $nextId"
            )
        }
    }

    private fun configurarWebView() {
        webViewXhtml.webViewClient = WebViewClient()
        webViewXhtml.settings.javaScriptEnabled = false
    }

    private fun cargarXhtml() {
        try {
            val bytesXhtml = assets.open("flujo_xhtml.xhtml").use {
                it.readBytes().size
            }

            Log.i(
                "TALLER_WAP",
                "Tamaño XHTML: $bytesXhtml bytes"
            )

            Log.i(
                "TALLER_WAP",
                "Cargando archivo XHTML original"
            )

            webViewXhtml.loadUrl(
                "file:///android_asset/flujo_xhtml.xhtml"
            )

        } catch (e: Exception) {
            Log.e("TALLER_WAP", "Error al cargar XHTML", e)
        }
    }

    private fun probarErrorWml() {
        try {
            WmlParser(this).parse("flujo_wap_error.wml")

            Log.w(
                "TALLER_WAP",
                "No se detectó el error del archivo de prueba"
            )

        } catch (e: XmlPullParserException) {
            Log.e(
                "TALLER_WAP",
                "Error de sintaxis XML detectado correctamente: ${e.message}"
            )

        } catch (e: Exception) {
            Log.e(
                "TALLER_WAP",
                "Error al probar el archivo WML: ${e.message}",
                e
            )
        }
    }
}
