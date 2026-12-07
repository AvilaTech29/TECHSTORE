package com.techstore.app

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider

class MisComprasActivity : AppCompatActivity() {

    private lateinit var viewModel: MisComprasViewModel
    private lateinit var contenedor: LinearLayout
    private var correoUsuario: String = ""

    private val etapasPedido = listOf(
        "Pendiente",
        "En preparación",
        "Enviado",
        "Entregado"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val preferencias = getSharedPreferences("TechStoreSesion", MODE_PRIVATE)
        val sesionActiva = preferencias.getBoolean("sesion_activa", false)
        correoUsuario = preferencias.getString("correo_usuario", "") ?: ""

        if (!sesionActiva || correoUsuario.isBlank()) {
            Toast.makeText(
                this,
                "Debes iniciar sesión para consultar tus compras",
                Toast.LENGTH_LONG
            ).show()
            finish()
            return
        }

        val raiz = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(23, 23, 23))
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }

        val encabezado = TextView(this).apply {
            text = "MIS COMPRAS"
            textSize = 22f
            setTextColor(Color.rgb(245, 245, 245))
            setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(8), 0, dp(14))
        }
        raiz.addView(encabezado)

        val botonVolver = Button(this).apply {
            text = "VOLVER A LA TIENDA"
            setTextColor(Color.rgb(23, 23, 23))
            setBackgroundColor(Color.rgb(212, 168, 83))
            setOnClickListener { finish() }
        }
        raiz.addView(botonVolver)

        val scroll = ScrollView(this)
        contenedor = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(12), 0, dp(12))
        }

        scroll.addView(contenedor)
        raiz.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(raiz)

        viewModel = ViewModelProvider(this)[MisComprasViewModel::class.java]
        viewModel.estado.observe(this) { estado ->
            when (estado) {
                MisComprasUiState.Cargando -> {
                    contenedor.removeAllViews()
                    mostrarMensaje("Consultando tus compras...")
                }
                is MisComprasUiState.Exito -> mostrarPedidos(estado.pedidos)
                is MisComprasUiState.Error -> mostrarMensaje(estado.mensaje)
            }
        }
    }

    // Recargar el historial al volver a mostrar esta pantalla.
    override fun onResume() {
        super.onResume()
        if (::viewModel.isInitialized && correoUsuario.isNotBlank()) {
            viewModel.cargarPedidos(correoUsuario)
        }
    }

    private fun mostrarPedidos(pedidos: List<Pedido>) {
        contenedor.removeAllViews()

        if (pedidos.isEmpty()) {
            mostrarMensaje("Todavía no tienes compras registradas.")
            return
        }

        pedidos.forEach { pedido ->
            val tarjeta = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(16), dp(16), dp(16))
                background = GradientDrawable().apply {
                    setColor(Color.rgb(38, 38, 38))
                    cornerRadius = dp(14).toFloat()
                    setStroke(dp(1), Color.rgb(66, 66, 66))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(14)
                }
            }

            agregarTexto(tarjeta, "Pedido #${pedido.id}", 19f, "#F5F5F5", true)
            agregarTexto(tarjeta, "Fecha: ${pedido.fecha}", 13f, "#B8B8B8")

            tarjeta.addView(crearSeparador())

            agregarTexto(tarjeta, "SEGUIMIENTO DEL PEDIDO", 15f, "#F5F5F5", true)
            agregarSeguimiento(tarjeta, pedido.estado)

            tarjeta.addView(crearSeparador())

            agregarTexto(tarjeta, "DATOS DE ENTREGA", 15f, "#F5F5F5", true)

            val datosEntrega =
                "Destinatario: ${pedido.nombreDestinatario.ifBlank { "No informado" }}\n" +
                        "Teléfono: ${pedido.telefonoEntrega.ifBlank { "No informado" }}\n" +
                        "Ciudad: ${pedido.ciudadEntrega.ifBlank { "No informada" }}\n" +
                        "Dirección: ${pedido.direccionEntrega.ifBlank { "No informada" }}\n" +
                        "Método de pago: ${pedido.metodoPago.ifBlank { "No informado" }}"

            agregarTexto(tarjeta, datosEntrega, 13f, "#D1D1D1")

            tarjeta.addView(crearSeparador())

            agregarTexto(tarjeta, "PRODUCTOS COMPRADOS", 15f, "#F5F5F5", true)

            pedido.productos.forEach { producto ->
                val subtotal = producto.precio.toLong() * producto.cantidad

                agregarTexto(
                    tarjeta,
                    "${producto.nombre}\n" +
                            "Cantidad: ${producto.cantidad}\n" +
                            "Precio unitario: ${formatearPrecio(producto.precio.toLong())}\n" +
                            "Subtotal: ${formatearPrecio(subtotal)}",
                    13f,
                    "#D1D1D1"
                )
            }

            tarjeta.addView(crearSeparador())

            agregarTexto(
                tarjeta,
                "TOTAL: ${formatearPrecio(pedido.total)}",
                17f,
                "#F5F5F5",
                true
            )

            contenedor.addView(tarjeta)
        }
    }

    // REPRESENTAR EL AVANCE USANDO EL ESTADO GUARDADO EN EL PEDIDO.
    private fun agregarSeguimiento(tarjeta: LinearLayout, estado: String) {
        if (estado == "Cancelado") {
            val aviso = TextView(this).apply {
                text = "✕  Pedido cancelado"
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.rgb(239, 68, 68))
                setPadding(0, dp(8), 0, dp(8))
            }
            tarjeta.addView(aviso)
            return
        }

        val indiceActual = etapasPedido.indexOf(estado)

        if (indiceActual == -1) {
            agregarTexto(
                tarjeta,
                "Estado actual: $estado",
                14f,
                "#B8B8B8",
                true
            )
            return
        }

        etapasPedido.forEachIndexed { indice, etapa ->
            val completada = indice < indiceActual
            val actual = indice == indiceActual

            val simbolo = when {
                completada -> "✓"
                actual -> "●"
                else -> "○"
            }

            val color = when {
                completada -> Color.rgb(74, 222, 128)
                actual -> Color.rgb(245, 245, 245)
                else -> Color.rgb(145, 145, 145)
            }

            val descripcion = when {
                completada -> "$simbolo  $etapa  · Completado"
                actual -> "$simbolo  $etapa  · Estado actual"
                else -> "$simbolo  $etapa"
            }

            tarjeta.addView(
                TextView(this).apply {
                    text = descripcion
                    textSize = 14f
                    setTextColor(color)
                    if (actual) setTypeface(null, Typeface.BOLD)
                    setPadding(dp(2), dp(5), 0, dp(5))
                }
            )
        }
    }

    private fun mostrarMensaje(mensaje: String) {
        contenedor.addView(
            TextView(this).apply {
                text = mensaje
                textSize = 15f
                setTextColor(Color.rgb(197, 197, 197))
                gravity = Gravity.CENTER
                setPadding(dp(16), dp(28), dp(16), dp(28))
            }
        )
    }

    private fun agregarTexto(
        padre: LinearLayout,
        contenido: String,
        tamano: Float,
        color: String,
        negrita: Boolean = false
    ) {
        padre.addView(
            TextView(this).apply {
                text = contenido
                textSize = tamano
                setTextColor(Color.parseColor(color))
                setPadding(0, dp(5), 0, dp(5))
                if (negrita) setTypeface(null, Typeface.BOLD)
            }
        )
    }

    private fun crearSeparador(): View {
        return View(this).apply {
            setBackgroundColor(Color.rgb(66, 66, 66))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1)
            ).apply {
                topMargin = dp(8)
                bottomMargin = dp(8)
            }
        }
    }

    private fun formatearPrecio(valor: Long): String {
        return "$" + String.format(
            java.util.Locale("es", "CO"),
            "%,d",
            valor
        ).replace(",", ".") + " COP"
    }

    private fun dp(valor: Int): Int =
        (valor * resources.displayMetrics.density).toInt()

}