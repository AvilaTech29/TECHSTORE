package com.techstore.app

import android.content.Intent
import android.os.Bundle
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import androidx.appcompat.app.AlertDialog
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.Gravity
import android.view.ViewGroup
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.EditText
import android.widget.TextView
import android.widget.LinearLayout
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import android.widget.Button
import android.widget.Toast
import android.util.Log

class MainActivity : AppCompatActivity() {



    // CATALOGO DE PRODUCTOS DE TECHSTORE
    data class ProductoTienda(
        val nombre: String,
        val precio: Int,
        val categoria: String,
        val descripcion: String,
        val imagen: Int
    )

    private val productosTienda = listOf(
        ProductoTienda("Audífonos inalámbricos", 129900, "Periféricos", "Audífonos ideales para escuchar música y realizar llamadas.", R.drawable.producto_audifonos),
        ProductoTienda("Teclado mecánico RGB", 189900, "Periféricos", "Teclado mecánico con iluminación RGB para videojuegos y trabajo.", R.drawable.producto_teclado),
        ProductoTienda("Mouse gamer RGB", 89900, "Periféricos", "Mouse gamer diseñado para mejorar la precisión y comodidad.", R.drawable.producto_mouse),
        ProductoTienda("Portátil Lenovo IdeaPad", 2499900, "Computadores", "Portátil para actividades académicas, laborales y entretenimiento.", R.drawable.producto_portatil),
        ProductoTienda("Monitor LED 24 pulgadas", 649900, "Computadores", "Monitor Full HD para trabajo y entretenimiento.", R.drawable.producto_monitor),
        ProductoTienda("Samsung Galaxy A", 899900, "Celulares", "Smartphone para comunicación, aplicaciones y contenido multimedia.", R.drawable.producto_celular),
        ProductoTienda("Tablet Android", 599900, "Celulares", "Tablet para estudio, lectura y entretenimiento.", R.drawable.producto_tablet),
        ProductoTienda("Parlante Bluetooth", 159900, "Accesorios", "Parlante portátil con conexión Bluetooth.", R.drawable.producto_parlante),
        ProductoTienda("Webcam Full HD", 119900, "Accesorios", "Cámara web para reuniones y videollamadas.", R.drawable.producto_webcam),
        ProductoTienda("Disco SSD 1 TB", 299900, "Almacenamiento", "Unidad de estado sólido para ampliar almacenamiento.", R.drawable.producto_ssd),
        ProductoTienda("Memoria USB 128 GB", 49900, "Almacenamiento", "Memoria USB portátil de alta capacidad.", R.drawable.producto_usb),
        ProductoTienda("Silla gamer", 799900, "Accesorios", "Silla ergonómica para largas jornadas frente al computador.", R.drawable.producto_silla)
    )

    // ESTADO DEL CARRITO ADMINISTRADO POR VIEWMODEL
    private lateinit var viewModel: MainActivityViewModel
    private val carrito: List<ProductoCarrito>
        get() = viewModel.obtenerCarritoActual()


    // CONTROL DEL ESTADO DE CONEXION
    private lateinit var estadoConexion: TextView
    private lateinit var administradorRed: ConnectivityManager
    private var callbackRed: ConnectivityManager.NetworkCallback? = null


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d("CICLO_VIDA", "onCreate: actividad creada")
        setContentView(R.layout.activity_main)

        // INICIALIZAR VIEWMODEL DEL CARRITO
        viewModel = ViewModelProvider(this)[MainActivityViewModel::class.java]


        // INICIALIZAR CONTROL DE CONEXION
        estadoConexion = findViewById(R.id.estadoConexion)
        administradorRed =
            getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        actualizarEstadoConexion()

        // CONECTAR ELEMENTOS XML
        val buscador = findViewById<EditText>(R.id.buscador)
        val contenedorProductos = findViewById<LinearLayout>(R.id.contenedorProductos)
        val mensaje = findViewById<TextView>(R.id.mensajeSinResultados)
        val selectorCategorias = findViewById<TextView>(R.id.categoriasTexto)
        filtrarProductos(contenedorProductos, mensaje, buscador.text.toString())

        selectorCategorias.setOnClickListener {
            mostrarSelectorCategorias(
                selectorCategorias,
                contenedorProductos,
                mensaje,
                buscador.text.toString()
            )
        }

        // ABRIR EL MODULO WEB 2.0
        findViewById<Button>(R.id.botonModuloWeb).setOnClickListener {
            startActivity(Intent(this, Web2Activity::class.java))
        }

        // ABRIR EL MODULO DE MANIPULACION DE DATOS JSON/XML
        findViewById<Button>(R.id.botonModuloDatos).setOnClickListener {
            startActivity(Intent(this, DatosActivity::class.java))
        }

        val botonCarrito = findViewById<Button>(R.id.botonCarrito)
        viewModel.carrito.observe(this) { productos ->
            val unidades = productos.sumOf { it.cantidad }

            // ACTUALIZAR EL CONTADOR VISIBLE DEL CARRITO
            botonCarrito.text = "VER CARRITO DE COMPRAS ($unidades)"

            // MANTENER LA DESCRIPCION PARA ACCESIBILIDAD
            botonCarrito.contentDescription =
                "Ver carrito de compras. $unidades unidades en el carrito"
        }
        val botonRegistro = findViewById<Button>(R.id.botonRegistro)
        val botonLogin = findViewById<Button>(R.id.botonLogin)

        // ELEMENTOS DE LA SESION
        val textoSesion = findViewById<TextView>(R.id.textoSesion)
        val botonCerrarSesion = findViewById<Button>(R.id.botonCerrarSesion)
        val botonMiPerfil = findViewById<Button>(R.id.botonMiPerfil)

        // NUEVO BOTON DE ADMINISTRACION DE PEDIDOS
        val botonAdminPedidos =
            findViewById<Button>(R.id.botonAdminPedidos)

        // BOTON DE ADMINISTRACION DE USUARIOS
        val botonAdminUsuarios =
            findViewById<Button>(R.id.botonAdminUsuarios)

        // RECUPERAR DATOS DE LA SESION
        val preferenciasSesion = getSharedPreferences(
            "TechStoreSesion",
            MODE_PRIVATE
        )

        // ACTUALIZAR INTERFAZ SEGUN EL ESTADO DE SESION
        fun actualizarInterfazSesion() {

            val sesionActiva = preferenciasSesion.getBoolean(
                "sesion_activa",
                false
            )

            val correoUsuario = preferenciasSesion.getString(
                "correo_usuario",
                ""
            )

            // RECUPERAR EL ROL DEL USUARIO AUTENTICADO
            val rolUsuario = preferenciasSesion.getString(
                "rol_usuario",
                "CLIENTE"
            )

            if (sesionActiva) {

                textoSesion.text = "$rolUsuario conectado: $correoUsuario"

                textoSesion.visibility = View.VISIBLE
                botonMiPerfil.visibility = View.VISIBLE
                botonCerrarSesion.visibility = View.VISIBLE

                // SOLO LOS ADMINISTRADORES PUEDEN VER ESTAS OPCIONES
                if (rolUsuario == DatabaseHelper.ROL_ADMIN) {
                    botonAdminPedidos.visibility = View.VISIBLE
                    botonAdminUsuarios.visibility = View.VISIBLE
                } else {
                    botonAdminPedidos.visibility = View.GONE
                    botonAdminUsuarios.visibility = View.GONE
                }

                botonRegistro.visibility = View.GONE
                botonLogin.visibility = View.GONE

            } else {

                textoSesion.visibility = View.GONE
                botonMiPerfil.visibility = View.GONE
                botonCerrarSesion.visibility = View.GONE

                // OCULTAR ADMINISTRACION SIN SESION
                botonAdminPedidos.visibility = View.GONE
                botonAdminUsuarios.visibility = View.GONE

                botonRegistro.visibility = View.VISIBLE
                botonLogin.visibility = View.VISIBLE
            }
        }

        // MOSTRAR ESTADO ACTUAL DE LA SESION
        actualizarInterfazSesion()

        // BOTON DEL CARRITO
        botonCarrito.setOnClickListener {
            mostrarCarrito()
        }

        // BOTON REGISTRAR CLIENTE
        botonRegistro.setOnClickListener {
            val intent = Intent(this, RegistroActivity::class.java)
            startActivity(intent)
        }

        // BOTON INICIAR SESION
        botonLogin.setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
        }

        // BOTON MI PERFIL
        botonMiPerfil.setOnClickListener {
            val intent = Intent(this, PerfilActivity::class.java)
            startActivity(intent)
        }

        // NUEVO: BOTON ADMINISTRAR PEDIDOS
        botonAdminPedidos.setOnClickListener {

            val intent = Intent(
                this,
                AdminPedidosActivity::class.java
            )

            startActivity(intent)
        }

        // BOTON ADMINISTRAR USUARIOS
        botonAdminUsuarios.setOnClickListener {

            val intent = Intent(
                this,
                AdminUsuariosActivity::class.java
            )

            startActivity(intent)
        }

        // BOTON CERRAR SESION
        botonCerrarSesion.setOnClickListener {

            AlertDialog.Builder(this)
                .setTitle("Cerrar sesión")
                .setMessage("¿Deseas cerrar tu sesión de TechStore?")
                .setPositiveButton("Sí, cerrar sesión") { _, _ ->

                    preferenciasSesion.edit()
                        .clear()
                        .apply()

                    Toast.makeText(
                        this,
                        "Sesión cerrada correctamente",
                        Toast.LENGTH_SHORT
                    ).show()

                    actualizarInterfazSesion()
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        // BUSCADOR DINAMICO DEL CATALOGO
        buscador.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filtrarProductos(contenedorProductos, mensaje, s.toString().trim())
            }

            override fun afterTextChanged(s: Editable?) {}
        })
    }

    // SELECTOR DE CATEGORIAS
    private var categoriaSeleccionada = "Todas"

    private fun mostrarSelectorCategorias(
        selector: TextView,
        contenedor: LinearLayout,
        mensaje: TextView,
        textoBusqueda: String
    ) {
        val categorias = arrayOf(
            "Todas",
            "Computadores",
            "Celulares",
            "Periféricos",
            "Accesorios",
            "Almacenamiento"
        )

        AlertDialog.Builder(this)
            .setTitle("Filtrar productos por categoría")
            .setSingleChoiceItems(categorias, categorias.indexOf(categoriaSeleccionada)) { dialogo, posicion ->
                categoriaSeleccionada = categorias[posicion]
                selector.text = when (categoriaSeleccionada) {
                    "Todas" -> "▦ Todas las categorías  ▼"
                    else -> "▦ $categoriaSeleccionada  ▼"
                }
                filtrarProductos(contenedor, mensaje, textoBusqueda)
                dialogo.dismiss()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    // CONSTRUIR LAS TARJETAS DEL CATALOGO EN DOS COLUMNAS
    private fun mostrarProductos(contenedor: LinearLayout, textoBusqueda: String = "") {
        contenedor.removeAllViews()

        val encontrados = productosTienda.filter { producto ->
            val coincideBusqueda =
                producto.nombre.contains(textoBusqueda, ignoreCase = true) ||
                        producto.categoria.contains(textoBusqueda, ignoreCase = true) ||
                        producto.descripcion.contains(textoBusqueda, ignoreCase = true)

            val coincideCategoria =
                categoriaSeleccionada == "Todas" ||
                        producto.categoria.equals(categoriaSeleccionada, ignoreCase = true)

            coincideBusqueda && coincideCategoria
        }

        var fila: LinearLayout? = null

        for ((indice, producto) in encontrados.withIndex()) {
            if (indice % 2 == 0) {
                fila = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.TOP
                }
                contenedor.addView(
                    fila,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                )
            }

            val tarjeta = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(12), dp(12), dp(14))
                background = GradientDrawable().apply {
                    setColor(Color.rgb(38, 38, 38))
                    cornerRadius = dp(18).toFloat()
                    setStroke(dp(1), Color.rgb(66, 66, 66))
                }
                elevation = dp(3).toFloat()
                isClickable = true
                isFocusable = true
            }

            val imagen = ImageView(this).apply {
                setImageResource(producto.imagen)
                scaleType = ImageView.ScaleType.FIT_CENTER
                contentDescription = producto.nombre
                background = GradientDrawable().apply {
                    setColor(Color.rgb(48, 48, 48))
                    cornerRadius = dp(12).toFloat()
                }
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(125)
                )
            }

            val nombre = TextView(this).apply {
                text = producto.nombre
                textSize = 15f
                setTextColor(Color.rgb(245, 245, 245))
                setTypeface(null, Typeface.BOLD)
                setPadding(0, dp(9), 0, dp(4))
                maxLines = 2
            }

            val categoria = TextView(this).apply {
                text = producto.categoria.uppercase()
                textSize = 10f
                setTextColor(Color.rgb(184, 184, 184))
            }

            val precio = TextView(this).apply {
                text = "\$${String.format(java.util.Locale("es", "CO"), "%,d", producto.precio)} COP"
                textSize = 15f
                setTextColor(Color.rgb(212, 168, 83))
                setTypeface(null, Typeface.BOLD)
                setPadding(0, dp(8), 0, 0)
            }

            tarjeta.addView(imagen)
            tarjeta.addView(nombre)
            tarjeta.addView(categoria)
            tarjeta.addView(precio)

            tarjeta.setOnClickListener {
                mostrarDetalleProducto(producto)
            }

            val parametrosTarjeta = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                val margen = dp(5)
                setMargins(margen, 0, margen, dp(12))
            }
            fila?.addView(tarjeta, parametrosTarjeta)
        }

        // Si queda un solo producto en la última fila, se conserva su ancho de columna.
        if (encontrados.isEmpty()) {
            contenedor.removeAllViews()
        }
    }

    // FILTRAR POR NOMBRE, CATEGORIA O DESCRIPCION Y RESPETAR LA CATEGORIA SELECCIONADA
    private fun filtrarProductos(contenedor: LinearLayout, mensaje: TextView, texto: String) {
        mostrarProductos(contenedor, texto)
        mensaje.visibility =
            if (contenedor.childCount == 0) View.VISIBLE else View.GONE
    }

    // FICHA DE PRODUCTO - DISEÑO GRAPHITE LUXURY
    private fun mostrarDetalleProducto(producto: ProductoTienda) {
        var cantidadSeleccionada = 1

        val dorado = Color.rgb(212, 168, 83)
        val grafito = Color.rgb(38, 38, 38)
        val blanco = Color.rgb(245, 245, 245)
        val gris = Color.rgb(184, 184, 184)

        val contenido = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(12))
            setBackgroundColor(grafito)
        }

        val imagenDetalle = ImageView(this).apply {
            setImageResource(producto.imagen)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = producto.nombre
            background = GradientDrawable().apply {
                setColor(Color.rgb(48, 48, 48))
                cornerRadius = dp(16).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(190)
            ).apply {
                bottomMargin = dp(16)
            }
        }
        contenido.addView(imagenDetalle)

        val categoriaDetalle = TextView(this).apply {
            text = producto.categoria.uppercase()
            textSize = 11f
            setTextColor(dorado)
            setTypeface(null, Typeface.BOLD)
        }
        contenido.addView(categoriaDetalle)

        val nombreDetalle = TextView(this).apply {
            text = producto.nombre
            textSize = 21f
            setTextColor(blanco)
            setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(6), 0, dp(8))
        }
        contenido.addView(nombreDetalle)

        val descripcionDetalle = TextView(this).apply {
            text = producto.descripcion
            textSize = 14f
            setTextColor(gris)
            setPadding(0, 0, 0, dp(14))
        }
        contenido.addView(descripcionDetalle)

        val precioDetalle = TextView(this).apply {
            text = "\$${String.format(java.util.Locale("es", "CO"), "%,d", producto.precio)} COP"
            textSize = 23f
            setTextColor(dorado)
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 0, 0, dp(16))
        }
        contenido.addView(precioDetalle)

        val etiquetaCantidad = TextView(this).apply {
            text = "Cantidad"
            textSize = 14f
            setTextColor(blanco)
            setTypeface(null, Typeface.BOLD)
        }
        contenido.addView(etiquetaCantidad)

        val filaCantidad = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, dp(8))
        }

        val textoCantidad = TextView(this).apply {
            text = cantidadSeleccionada.toString()
            textSize = 18f
            setTextColor(blanco)
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(dp(54), dp(44))
        }

        val botonMenos = Button(this).apply {
            text = "−"
            textSize = 20f
            minWidth = dp(48)
            backgroundTintList =
                android.content.res.ColorStateList.valueOf(Color.rgb(66, 66, 66))
            setTextColor(blanco)

            setOnClickListener {
                if (cantidadSeleccionada > 1) {
                    cantidadSeleccionada--
                    textoCantidad.text = cantidadSeleccionada.toString()
                }
            }
        }

        val botonMas = Button(this).apply {
            text = "+"
            textSize = 20f
            minWidth = dp(48)
            backgroundTintList =
                android.content.res.ColorStateList.valueOf(Color.rgb(66, 66, 66))
            setTextColor(dorado)

            setOnClickListener {
                if (cantidadSeleccionada < 99) {
                    cantidadSeleccionada++
                    textoCantidad.text = cantidadSeleccionada.toString()
                }
            }
        }

        filaCantidad.addView(botonMenos)
        filaCantidad.addView(textoCantidad)
        filaCantidad.addView(botonMas)
        contenido.addView(filaCantidad)

        val dialogo = AlertDialog.Builder(this)
            .setTitle("Detalle del producto")
            .setView(contenido)
            .setPositiveButton("AGREGAR AL CARRITO", null)
            .setNegativeButton("CERRAR", null)
            .create()

        dialogo.setOnShowListener {
            dialogo.window?.setBackgroundDrawable(
                GradientDrawable().apply {
                    setColor(grafito)
                    cornerRadius = dp(18).toFloat()
                    setStroke(dp(1), Color.rgb(66, 66, 66))
                }
            )

            dialogo.getButton(AlertDialog.BUTTON_POSITIVE).apply {
                setTextColor(dorado)
                isAllCaps = true
            }

            dialogo.getButton(AlertDialog.BUTTON_NEGATIVE).apply {
                setTextColor(gris)
                isAllCaps = true
            }

            dialogo.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                agregarProducto(
                    producto.nombre,
                    producto.precio,
                    cantidadSeleccionada
                )
                dialogo.dismiss()
            }
        }

        dialogo.show()
    }

    // FORMATEAR VALORES COMO PESOS COLOMBIANOS
    private fun formatearPrecio(valor: Long): String {
        return "\$${String.format(java.util.Locale("es", "CO"), "%,d", valor)} COP"
    }

    // AGREGAR PRODUCTOS MEDIANTE VIEWMODEL
    private fun agregarProducto(nombre: String, precio: Int, cantidad: Int = 1) {
        val mensaje = viewModel.agregarProducto(nombre, precio, cantidad)
        Toast.makeText(this, mensaje, Toast.LENGTH_SHORT).show()
    }

    // MOSTRAR CARRITO Y SUS OPCIONES
    private fun mostrarCarrito() {

        if (carrito.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("Tu carrito está vacío")
                .setMessage(
                    "Todavía no has agregado productos.\n\n" +
                            "Explora el catálogo y selecciona los productos que deseas comprar."
                )
                .setPositiveButton("ENTENDIDO", null)
                .show()
            return
        }

        val contenido = StringBuilder()
        var total = 0L
        var cantidadProductos = 0

        for (producto in carrito) {
            val subtotal = producto.precio.toLong() * producto.cantidad

            contenido.append("• ")
                .append(producto.nombre)
                .append("\nCantidad: ")
                .append(producto.cantidad)
                .append("\nPrecio unitario: ")
                .append(formatearPrecio(producto.precio.toLong()))
                .append("\nSubtotal: ")
                .append(formatearPrecio(subtotal))
                .append("\n\n")

            total += subtotal
            cantidadProductos += producto.cantidad
        }

        contenido.append("------------------------------\n")
            .append("UNIDADES: ")
            .append(cantidadProductos)
            .append("\n\nTOTAL GENERAL:\n")
            .append(formatearPrecio(total))

        AlertDialog.Builder(this)
            .setTitle("RESUMEN DE TU COMPRA")
            .setMessage(contenido.toString())
            .setPositiveButton("CONTINUAR") { _, _ ->
                val opciones = arrayOf(
                    "Finalizar compra",
                    "Administrar productos",
                    "Vaciar carrito",
                    "Cerrar"
                )

                AlertDialog.Builder(this)
                    .setTitle("Administrar carrito")
                    .setItems(opciones) { _, posicion ->
                        when (posicion) {
                            0 -> finalizarCompra()
                            1 -> seleccionarProductoParaEliminar()
                            2 -> confirmarVaciarCarrito()
                            3 -> { }
                        }
                    }
                    .setNegativeButton("VOLVER", null)
                    .show()
            }
            .setNegativeButton("SEGUIR COMPRANDO", null)
            .show()
    }

    // FINALIZAR COMPRA Y SOLICITAR DATOS DE ENTREGA
    private fun finalizarCompra() {

        val preferenciasSesion = getSharedPreferences(
            "TechStoreSesion",
            MODE_PRIVATE
        )

        val sesionActiva = preferenciasSesion.getBoolean(
            "sesion_activa",
            false
        )

        val correoUsuario = preferenciasSesion.getString(
            "correo_usuario",
            ""
        ) ?: ""

        if (!sesionActiva || correoUsuario.isEmpty()) {
            Toast.makeText(
                this,
                "Debes iniciar sesión para realizar una compra",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        if (carrito.isEmpty()) {
            Toast.makeText(
                this,
                "El carrito está vacío",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val baseDatos = DatabaseHelper(this)
        val usuario = baseDatos.obtenerUsuario(correoUsuario)

        if (usuario == null) {
            Toast.makeText(
                this,
                "No se encontró el usuario",
                Toast.LENGTH_LONG
            ).show()
            baseDatos.close()
            return
        }

        val productosCompra = carrito.map {
            ProductoCompra(
                nombre = it.nombre,
                precio = it.precio,
                cantidad = it.cantidad
            )
        }

        val fecha = java.text.SimpleDateFormat(
            "yyyy-MM-dd HH:mm:ss",
            java.util.Locale.getDefault()
        ).format(java.util.Date())

        mostrarFormularioEntrega(
            baseDatos = baseDatos,
            idUsuario = usuario.id,
            productos = productosCompra,
            fecha = fecha
        )
    }

    // FORMULARIO DE ENTREGA Y METODO DE PAGO
    private fun mostrarFormularioEntrega(
        baseDatos: DatabaseHelper,
        idUsuario: Int,
        productos: List<ProductoCompra>,
        fecha: String
    ) {

        val contenido = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), dp(10))
        }

        val scroll = android.widget.ScrollView(this).apply {
            addView(contenido)
        }

        fun agregarEtiqueta(texto: String) {
            contenido.addView(
                TextView(this).apply {
                    text = texto
                    textSize = 14f
                    setTextColor(Color.rgb(245, 245, 245))
                    setTypeface(null, Typeface.BOLD)
                    setPadding(0, dp(10), 0, dp(5))
                }
            )
        }

        fun crearCampo(
            sugerencia: String,
            tipo: Int = android.text.InputType.TYPE_CLASS_TEXT
        ): EditText {
            return EditText(this).apply {
                hint = sugerencia
                inputType = tipo
                textSize = 14f
                setSingleLine(false)
                setPadding(dp(12), dp(8), dp(12), dp(8))
                background = GradientDrawable().apply {
                    setColor(Color.rgb(38, 38, 38))
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), Color.rgb(66, 66, 66))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(52)
                )
            }
        }

        agregarEtiqueta("Nombre del destinatario")
        val campoNombre = crearCampo("Nombre completo")
        contenido.addView(campoNombre)

        agregarEtiqueta("Teléfono de contacto")
        val campoTelefono = crearCampo(
            "Número de celular",
            android.text.InputType.TYPE_CLASS_PHONE
        )
        contenido.addView(campoTelefono)

        agregarEtiqueta("Ciudad de entrega")
        val campoCiudad = crearCampo("Ej. Bogotá")
        contenido.addView(campoCiudad)

        agregarEtiqueta("Dirección completa")
        val campoDireccion = crearCampo(
            "Dirección, barrio, apartamento o casa"
        )
        contenido.addView(campoDireccion)

        agregarEtiqueta("Método de pago")

        val grupoPago = android.widget.RadioGroup(this).apply {
            orientation = android.widget.RadioGroup.VERTICAL
        }

        val opcionContraEntrega = android.widget.RadioButton(this).apply {
            text = "Efectivo contra entrega"
            textSize = 14f
            setTextColor(Color.rgb(209, 209, 209))
            id = View.generateViewId()
            isChecked = true
        }

        val opcionTransferencia = android.widget.RadioButton(this).apply {
            text = "Transferencia bancaria"
            textSize = 14f
            setTextColor(Color.rgb(209, 209, 209))
            id = View.generateViewId()
        }

        grupoPago.addView(opcionContraEntrega)
        grupoPago.addView(opcionTransferencia)
        contenido.addView(grupoPago)

        val totalCompra = productos.sumOf {
            it.precio.toLong() * it.cantidad
        }

        val resumen = TextView(this).apply {
            text = "TOTAL DE LA COMPRA: \$${String.format(
                java.util.Locale("es", "CO"),
                "%,d",
                totalCompra
            )} COP"
            textSize = 16f
            setTextColor(Color.rgb(212, 168, 83))
            setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(18), 0, dp(8))
        }

        contenido.addView(resumen)

        val dialogo = AlertDialog.Builder(this)
            .setTitle("Datos de entrega")
            .setView(scroll)
            .setPositiveButton("REGISTRAR PEDIDO", null)
            .setNegativeButton("CANCELAR", null)
            .create()

        dialogo.setOnShowListener {

            dialogo.getButton(AlertDialog.BUTTON_NEGATIVE)
                .setOnClickListener {
                    baseDatos.close()
                    dialogo.dismiss()
                }

            dialogo.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {

                    val nombre = campoNombre.text.toString().trim()
                    val telefono = campoTelefono.text.toString().trim()
                    val ciudad = campoCiudad.text.toString().trim()
                    val direccion = campoDireccion.text.toString().trim()

                    if (
                        nombre.isEmpty() ||
                        telefono.isEmpty() ||
                        ciudad.isEmpty() ||
                        direccion.isEmpty()
                    ) {
                        Toast.makeText(
                            this,
                            "Completa todos los datos de entrega",
                            Toast.LENGTH_LONG
                        ).show()
                        return@setOnClickListener
                    }

                    if (telefono.length < 7) {
                        campoTelefono.error = "Ingresa un teléfono válido"
                        campoTelefono.requestFocus()
                        return@setOnClickListener
                    }

                    val metodoPago = if (opcionContraEntrega.isChecked) {
                        "Efectivo contra entrega"
                    } else {
                        "Transferencia bancaria"
                    }

                    val idPedido = try {
                        baseDatos.registrarPedido(
                            idUsuario = idUsuario,
                            fecha = fecha,
                            productos = productos,
                            nombreDestinatario = nombre,
                            telefonoEntrega = telefono,
                            ciudadEntrega = ciudad,
                            direccionEntrega = direccion,
                            metodoPago = metodoPago
                        )
                    } catch (e: Exception) {
                        -1L
                    } finally {
                        baseDatos.close()
                    }

                    if (idPedido != -1L) {

                        viewModel.vaciarCarrito()

                        dialogo.dismiss()

                        AlertDialog.Builder(this)
                            .setTitle("¡Pedido registrado!")
                            .setMessage(
                                "Tu compra fue registrada correctamente.\n\n" +
                                        "Número de pedido: #$idPedido\n" +
                                        "Estado: Pendiente\n" +
                                        "Método de pago: $metodoPago"
                            )
                            .setPositiveButton("ACEPTAR", null)
                            .show()

                    } else {
                        dialogo.dismiss()
                        Toast.makeText(
                            this,
                            "No fue posible registrar el pedido. Intenta nuevamente.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
        }

        dialogo.setOnCancelListener {
            baseDatos.close()
        }

        dialogo.show()
    }

    // SELECCIONAR PRODUCTO PARA ELIMINAR
    private fun seleccionarProductoParaEliminar() {

        if (carrito.isEmpty()) {
            mostrarCarrito()
            return
        }

        val productos = carrito.map {
            "${it.nombre} | Cantidad: ${it.cantidad}"
        }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Selecciona un producto")
            .setItems(productos) { _, posicion ->

                val producto = carrito[posicion]

                AlertDialog.Builder(this)
                    .setTitle("Eliminar producto")
                    .setMessage(
                        "¿Deseas eliminar ${producto.nombre} del carrito?"
                    )
                    .setPositiveButton("Eliminar") { _, _ ->

                        viewModel.eliminarProducto(posicion)

                        Toast.makeText(
                            this,
                            "Producto eliminado",
                            Toast.LENGTH_SHORT
                        ).show()

                        mostrarCarrito()
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
            .setNegativeButton("Cerrar", null)
            .show()
    }

    // CONFIRMAR VACIADO DEL CARRITO
    private fun confirmarVaciarCarrito() {

        if (carrito.isEmpty()) {
            mostrarCarrito()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Vaciar carrito")
            .setMessage(
                "¿Estás seguro de que deseas eliminar todos los productos?\n\n" +
                        "Esta acción no se puede deshacer."
            )
            .setPositiveButton("SÍ, VACIAR") { _, _ ->
                viewModel.vaciarCarrito()

                Toast.makeText(
                    this,
                    "El carrito se ha vaciado correctamente",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .setNegativeButton("CONSERVAR PRODUCTOS", null)
            .show()
    }

    // CONVERTIR DP A PIXELES SEGUN LA DENSIDAD DE PANTALLA
    private fun dp(valor: Int): Int =
        (valor * resources.displayMetrics.density).toInt()

    // COMPROBAR SI EL DISPOSITIVO TIENE UNA RED CON ACCESO A INTERNET
    private fun hayConexionInternet(): Boolean {
        val redActiva = administradorRed.activeNetwork ?: return false
        val capacidades =
            administradorRed.getNetworkCapabilities(redActiva) ?: return false

        // INTERNET indica que la red está configurada para acceder a internet.
        val tieneInternet = capacidades.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_INTERNET
        )

        if (!tieneInternet) return false

        // VALIDATED confirma que Android validó el acceso a internet.
        // En algunos emuladores esta validación puede tardar o no actualizarse
        // aunque el navegador ya pueda navegar. En ese caso se comprueba que
        // exista una conexión activa por Wi-Fi, datos móviles o Ethernet.
        val validada = capacidades.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_VALIDATED
        )

        val transporteConectado =
            capacidades.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    capacidades.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                    capacidades.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)

        return validada || transporteConectado
    }

    // ACTUALIZAR EL INDICADOR VISUAL DE CONEXION
    private fun actualizarEstadoConexion() {
        if (!::estadoConexion.isInitialized || !::administradorRed.isInitialized) {
            return
        }

        if (hayConexionInternet()) {
            estadoConexion.text = "● Conectado a internet"
            estadoConexion.setBackgroundColor(
                android.graphics.Color.parseColor("#183326")
            )
            estadoConexion.setTextColor(
                android.graphics.Color.parseColor("#4ADE80")
            )
        } else {
            estadoConexion.text = "● Modo sin conexión"
            estadoConexion.setBackgroundColor(
                android.graphics.Color.parseColor("#3B3020")
            )
            estadoConexion.setTextColor(
                android.graphics.Color.parseColor("#FBBF24")
            )
        }
    }

    // REGISTRAR EL OBSERVADOR DE CAMBIOS DE RED
    override fun onStart() {
        super.onStart()
        Log.d("CICLO_VIDA", "onStart: actividad visible")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && callbackRed == null) {
            callbackRed = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    runOnUiThread { actualizarEstadoConexion() }
                }

                override fun onLost(network: Network) {
                    runOnUiThread { actualizarEstadoConexion() }
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {
                    runOnUiThread { actualizarEstadoConexion() }
                }
            }

            try {
                administradorRed.registerDefaultNetworkCallback(callbackRed!!)
            } catch (e: RuntimeException) {
                callbackRed = null
            }
        }

        actualizarEstadoConexion()
    }

    // DEJAR DE OBSERVAR LA RED CUANDO LA PANTALLA YA NO ESTA ACTIVA
    override fun onStop() {
        Log.d("CICLO_VIDA", "onStop: actividad ya no visible")
        callbackRed?.let {
            try {
                administradorRed.unregisterNetworkCallback(it)
            } catch (_: IllegalArgumentException) {
                // El callback ya no estaba registrado.
            }
        }
        callbackRed = null
        super.onStop()
    }

    // ACTUALIZAR EL ESTADO AL REGRESAR A LA PANTALLA
    override fun onResume() {
        super.onResume()
        Log.d("CICLO_VIDA", "onResume: actividad en primer plano")
        if (::administradorRed.isInitialized) {
            actualizarEstadoConexion()
        }
    }


    // REGISTRAR CUANDO LA ACTIVIDAD PIERDE EL FOCO
    override fun onPause() {
        super.onPause()
        Log.d("CICLO_VIDA", "onPause: actividad pausada")
    }

    // REGISTRAR CUANDO LA ACTIVIDAD SE DESTRUYE
    override fun onDestroy() {
        Log.d("CICLO_VIDA", "onDestroy: actividad destruida")
        super.onDestroy()
    }
}
