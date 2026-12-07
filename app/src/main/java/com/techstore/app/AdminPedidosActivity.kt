package com.techstore.app

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class AdminPedidosActivity : AppCompatActivity() {

    private lateinit var baseDatos: DatabaseHelper
    private lateinit var contenedorPedidos: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // VALIDAR SESION Y ROL
        val preferenciasSesion = getSharedPreferences(
            "TechStoreSesion",
            MODE_PRIVATE
        )

        val sesionActiva = preferenciasSesion.getBoolean(
            "sesion_activa",
            false
        )

        val rolUsuario = preferenciasSesion.getString(
            "rol_usuario",
            "CLIENTE"
        )

        if (!sesionActiva || rolUsuario != DatabaseHelper.ROL_ADMIN) {

            Toast.makeText(
                this,
                "Acceso denegado. Esta sección es exclusiva para administradores.",
                Toast.LENGTH_LONG
            ).show()

            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_NEW_TASK
            }

            startActivity(intent)
            finish()
            return
        }

        setContentView(R.layout.activity_admin_pedidos)

        baseDatos = DatabaseHelper(this)

        contenedorPedidos = findViewById(R.id.contenedorAdminPedidos)

        cargarPedidos()
    }

    // CONSULTAR TODOS LOS PEDIDOS
    private fun cargarPedidos() {

        // LIMPIAR CONTENEDOR
        contenedorPedidos.removeAllViews()

        // BOTON VOLVER
        val botonVolver = Button(this).apply {
            text = "VOLVER"
            setTextColor(Color.rgb(23, 23, 23))
            setBackgroundColor(Color.rgb(212, 168, 83))

            setOnClickListener {
                finish()
            }
        }

        contenedorPedidos.addView(botonVolver)

        // BOTON CERRAR SESION
        // SE AGREGA AQUI PARA QUE NO DESAPAREZCA AL ACTUALIZAR PEDIDOS
        val botonCerrarSesion = Button(this).apply {
            text = "CERRAR SESIÓN"
            setTextColor(Color.rgb(245, 245, 245))
            setBackgroundColor(Color.rgb(150, 45, 45))

            setOnClickListener {

                // ELIMINAR DATOS DE LA SESION
                getSharedPreferences(
                    "TechStoreSesion",
                    MODE_PRIVATE
                ).edit().clear().apply()

                Toast.makeText(
                    this@AdminPedidosActivity,
                    "Sesión cerrada correctamente",
                    Toast.LENGTH_SHORT
                ).show()

                // REGRESAR AL CATALOGO SIN CONSERVAR ESTA PANTALLA
                val intent = Intent(
                    this@AdminPedidosActivity,
                    MainActivity::class.java
                ).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_NEW_TASK
                }

                startActivity(intent)
                finish()
            }
        }

        contenedorPedidos.addView(botonCerrarSesion)

        // CONSULTAR PEDIDOS
        val pedidos = try {
            baseDatos.obtenerTodosLosPedidos()
        } catch (e: Exception) {

            Toast.makeText(
                this,
                "Error al consultar los pedidos",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        // SI NO EXISTEN PEDIDOS
        if (pedidos.isEmpty()) {

            contenedorPedidos.addView(
                crearTexto(
                    "No hay pedidos registrados.",
                    16f,
                    "#B8B8B8",
                    false
                )
            )

            return
        }

        // MOSTRAR PEDIDOS
        for (pedido in pedidos) {
            crearTarjetaPedido(pedido)
        }
    }

    // CREAR TARJETA DE CADA PEDIDO
    private fun crearTarjetaPedido(pedido: PedidoAdmin) {

        val tarjeta = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))

            background = GradientDrawable().apply {
                setColor(Color.rgb(38, 38, 38))
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), Color.rgb(66, 66, 66))
            }

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(18)
            }
        }

        // IDENTIFICACION DEL PEDIDO
        tarjeta.addView(
            crearTexto(
                "Pedido #${pedido.id}",
                20f,
                "#F5F5F5",
                true
            )
        )

        tarjeta.addView(
            crearTexto(
                "Cliente: ${pedido.nombreCliente}",
                15f,
                "#D1D1D1",
                true
            )
        )

        tarjeta.addView(
            crearTexto(
                "Correo: ${pedido.correoCliente}",
                14f,
                "#B8B8B8",
                false
            )
        )

        tarjeta.addView(
            crearTexto(
                "Fecha: ${pedido.fecha}",
                14f,
                "#B8B8B8",
                false
            )
        )

        tarjeta.addView(crearSeparador())

        // DATOS DE ENTREGA Y METODO DE PAGO
        tarjeta.addView(
            crearTexto(
                "DATOS DE ENTREGA",
                16f,
                "#F5F5F5",
                true
            )
        )

        tarjeta.addView(
            crearTexto(
                "Destinatario: ${pedido.nombreDestinatario.ifBlank { "No informado" }}\n" +
                        "Teléfono: ${pedido.telefonoEntrega.ifBlank { "No informado" }}\n" +
                        "Ciudad: ${pedido.ciudadEntrega.ifBlank { "No informada" }}\n" +
                        "Dirección: ${pedido.direccionEntrega.ifBlank { "No informada" }}\n" +
                        "Método de pago: ${pedido.metodoPago.ifBlank { "No informado" }}",
                14f,
                "#D1D1D1",
                false
            )
        )

        tarjeta.addView(crearSeparador())

        // PRODUCTOS COMPRADOS
        tarjeta.addView(
            crearTexto(
                "PRODUCTOS COMPRADOS",
                16f,
                "#F5F5F5",
                true
            )
        )

        for (producto in pedido.productos) {

            val subtotal =
                producto.precio.toLong() * producto.cantidad

            tarjeta.addView(
                crearTexto(
                    "${producto.nombre}\n" +
                            "Cantidad: ${producto.cantidad}\n" +
                            "Precio unitario: ${formatearPrecio(producto.precio.toLong())}\n" +
                            "Subtotal: ${formatearPrecio(subtotal)}",
                    14f,
                    "#D1D1D1",
                    false
                )
            )
        }

        tarjeta.addView(crearSeparador())

        // TOTAL
        tarjeta.addView(
            crearTexto(
                "TOTAL: ${formatearPrecio(pedido.total)}",
                18f,
                "#F5F5F5",
                true
            )
        )

        tarjeta.addView(crearSeparador())

        // ESTADO ACTUAL
        val textoEstado = crearTexto(
            "Estado actual: ${pedido.estado}",
            16f,
            "#4ADE80",
            true
        )

        tarjeta.addView(textoEstado)

        // OPCIONES DE ESTADO
        tarjeta.addView(
            crearTexto(
                "Seleccionar nuevo estado:",
                14f,
                "#D1D1D1",
                true
            )
        )

        val selectorEstado = Spinner(this)

        val estados = DatabaseHelper.ESTADOS_PEDIDO

        val adaptador = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            estados
        )

        adaptador.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        selectorEstado.adapter = adaptador

        val posicionActual = estados.indexOf(pedido.estado)

        if (posicionActual >= 0) {
            selectorEstado.setSelection(posicionActual)
        }

        tarjeta.addView(selectorEstado)

        // BOTON ACTUALIZAR ESTADO
        val botonActualizar = Button(this).apply {
            text = "ACTUALIZAR ESTADO"
            setTextColor(Color.rgb(23, 23, 23))
            setBackgroundColor(Color.rgb(212, 168, 83))

            setOnClickListener {

                val nuevoEstado =
                    selectorEstado.selectedItem.toString()

                if (nuevoEstado == pedido.estado) {

                    Toast.makeText(
                        this@AdminPedidosActivity,
                        "El pedido ya tiene ese estado",
                        Toast.LENGTH_SHORT
                    ).show()

                } else {

                    val actualizado =
                        baseDatos.actualizarEstadoPedido(
                            pedido.id,
                            nuevoEstado
                        )

                    if (actualizado) {

                        Toast.makeText(
                            this@AdminPedidosActivity,
                            "Estado del pedido #${pedido.id} actualizado",
                            Toast.LENGTH_LONG
                        ).show()

                        // RECARGAR PEDIDOS
                        // EL BOTON CERRAR SESION SE VUELVE A CREAR
                        cargarPedidos()

                    } else {

                        Toast.makeText(
                            this@AdminPedidosActivity,
                            "No se pudo actualizar el pedido",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }

        tarjeta.addView(botonActualizar)

        contenedorPedidos.addView(tarjeta)
    }

    // CREAR TEXTOS
    private fun crearTexto(
        contenido: String,
        tamano: Float,
        color: String,
        negrita: Boolean
    ): TextView {

        return TextView(this).apply {
            text = contenido
            textSize = tamano
            setTextColor(Color.parseColor(color))
            setPadding(0, dp(7), 0, dp(7))

            if (negrita) {
                setTypeface(null, Typeface.BOLD)
            }
        }
    }

    // SEPARADOR
    private fun crearSeparador(): View {

        return View(this).apply {
            setBackgroundColor(
                Color.rgb(66, 66, 66)
            )

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1)
            ).apply {
                topMargin = dp(10)
                bottomMargin = dp(10)
            }
        }
    }

    // CONVERTIR DP
    private fun dp(valor: Int): Int {
        return (valor * resources.displayMetrics.density).toInt()
    }

    // FORMATO DE PESOS COLOMBIANOS
    private fun formatearPrecio(valor: Long): String {

        return "$" + String.format(
            java.util.Locale("es", "CO"),
            "%,d",
            valor
        ).replace(",", ".") + " COP"
    }

    override fun onDestroy() {
        if (::baseDatos.isInitialized) {
            baseDatos.close()
        }

        super.onDestroy()
    }
}
