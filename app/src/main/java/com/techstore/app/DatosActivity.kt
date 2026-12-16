package com.techstore.app

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * Pantalla demostrativa de lectura, búsqueda, filtrado y ordenamiento
 * sobre los archivos locales datos_app.json y datos_app.xml.
 */
class DatosActivity : AppCompatActivity() {

    private lateinit var dao: RegistroDao
    private lateinit var fuente: Spinner
    private lateinit var categoria: Spinner
    private lateinit var orden: Spinner
    private lateinit var buscador: EditText
    private lateinit var contenedor: LinearLayout
    private lateinit var estado: TextView
    private lateinit var conteo: TextView

    private var productosFuente: List<RegistroDominio> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_datos)

        dao = RegistroDao(applicationContext)
        fuente = findViewById(R.id.spinnerFuenteDatos)
        categoria = findViewById(R.id.spinnerCategoriaDatos)
        orden = findViewById(R.id.spinnerOrdenDatos)
        buscador = findViewById(R.id.campoBuscarDatos)
        contenedor = findViewById(R.id.contenedorDatos)
        estado = findViewById(R.id.textoEstadoDatos)
        conteo = findViewById(R.id.textoConteoDatos)

        configurarSpinner(fuente, listOf("JSON", "XML"))
        configurarSpinner(categoria, listOf("Todas", "Periféricos"))
        configurarSpinner(
            orden,
            listOf("Sin ordenar", "Precio: menor a mayor", "Precio: mayor a menor")
        )

        fuente.onItemSelectedListener = listener { cargarFuenteSeleccionada() }
        categoria.onItemSelectedListener = listener { actualizarResultados() }
        orden.onItemSelectedListener = listener { actualizarResultados() }

        buscador.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                actualizarResultados()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        findViewById<Button>(R.id.botonVolverDatos).setOnClickListener { finish() }

        cargarFuenteSeleccionada()
    }

    private fun configurarSpinner(spinner: Spinner, opciones: List<String>) {
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            opciones
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter
    }

    private fun listener(accion: () -> Unit) =
        object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: android.widget.AdapterView<*>?,
                view: android.view.View?,
                position: Int,
                id: Long
            ) = accion()

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
        }

    private fun cargarFuenteSeleccionada() {
        productosFuente = when (fuente.selectedItem?.toString()) {
            "XML" -> dao.cargarDesdeXml()
            else -> dao.cargarDesdeJson()
        }

        estado.text = if (productosFuente.isEmpty()) {
            "No fue posible leer la fuente seleccionada."
        } else {
            "Fuente ${fuente.selectedItem}: ${productosFuente.size} registros cargados correctamente."
        }

        if (productosFuente.isEmpty()) {
            Toast.makeText(this, "No se encontraron registros en la fuente.", Toast.LENGTH_LONG).show()
        }
        actualizarResultados()
    }

    private fun actualizarResultados() {
        if (!::contenedor.isInitialized) return

        var resultado = dao.buscarPorNombre(
            productosFuente,
            buscador.text?.toString().orEmpty()
        )
        resultado = dao.filtrarPorCategoria(
            resultado,
            categoria.selectedItem?.toString().orEmpty()
        )

        resultado = when (orden.selectedItemPosition) {
            1 -> dao.ordenarPorPrecio(resultado, ascendente = true)
            2 -> dao.ordenarPorPrecio(resultado, ascendente = false)
            else -> resultado
        }

        conteo.text = "${resultado.size} producto(s) encontrado(s)"
        contenedor.removeAllViews()

        if (resultado.isEmpty()) {
            val vacio = TextView(this).apply {
                text = "No hay productos que coincidan con la búsqueda."
                setTextColor(Color.LTGRAY)
                textSize = 14f
                gravity = Gravity.CENTER
                setPadding(16, 24, 16, 24)
            }
            contenedor.addView(vacio)
            return
        }

        resultado.forEach { producto -> agregarTarjeta(producto) }
    }

    private fun agregarTarjeta(producto: RegistroDominio) {
        val tarjeta = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 14, 16, 14)
            background = GradientDrawable().apply {
                setColor(Color.rgb(37, 42, 50))
                cornerRadius = 18f
                setStroke(1, Color.rgb(75, 78, 84))
            }
        }

        val nombre = TextView(this).apply {
            text = producto.nombre
            setTextColor(Color.rgb(229, 196, 122))
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
        }
        val detalle = TextView(this).apply {
            text = "Categoría: ${producto.categoria}\n${producto.descripcion}"
            setTextColor(Color.LTGRAY)
            textSize = 13f
            setPadding(0, 8, 0, 8)
        }
        val precio = TextView(this).apply {
            text = "Precio: ${formatearPrecio(producto.precio)}"
            setTextColor(Color.WHITE)
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
        }

        tarjeta.addView(nombre)
        tarjeta.addView(detalle)
        tarjeta.addView(precio)

        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = 12 }
        contenedor.addView(tarjeta, params)
    }

    private fun formatearPrecio(valor: Int): String =
        "$" + "%,d".format(valor).replace(",", ".") + " COP"
}
