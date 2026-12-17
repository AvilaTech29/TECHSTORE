
package com.techstore.app

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class DatosActivity : AppCompatActivity() {

    private lateinit var dao: RegistroDao

    private lateinit var botonJson: Button
    private lateinit var botonXml: Button
    private lateinit var buscador: EditText
    private lateinit var spinnerCategoria: Spinner
    private lateinit var spinnerOrden: Spinner
    private lateinit var textoResultados: TextView
    private lateinit var textoEstado: TextView

    private var productosOriginales = emptyList<RegistroDominio>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_datos)

        dao = RegistroDao(applicationContext)

        botonJson = findViewById(R.id.botonJson)
        botonXml = findViewById(R.id.botonXml)
        buscador = findViewById(R.id.buscadorDatos)
        spinnerCategoria = findViewById(R.id.spinnerCategoria)
        spinnerOrden = findViewById(R.id.spinnerOrden)
        textoResultados = findViewById(R.id.textoResultados)
        textoEstado = findViewById(R.id.textoEstado)

        configurarControles()

        botonJson.setOnClickListener {
            productosOriginales = dao.cargarDesdeJson()
            mostrarCarga("JSON")
        }

        botonXml.setOnClickListener {
            productosOriginales = dao.cargarDesdeXml()
            mostrarCarga("XML")
        }

        buscador.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(
                s: CharSequence?, start: Int, count: Int, after: Int
            ) {}

            override fun onTextChanged(
                s: CharSequence?, start: Int, before: Int, count: Int
            ) {
                actualizarResultados()
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        spinnerCategoria.onItemSelectedListener =
            object : android.widget.AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: android.widget.AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    actualizarResultados()
                }

                override fun onNothingSelected(
                    parent: android.widget.AdapterView<*>?
                ) {}
            }

        spinnerOrden.onItemSelectedListener =
            object : android.widget.AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: android.widget.AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    actualizarResultados()
                }

                override fun onNothingSelected(
                    parent: android.widget.AdapterView<*>?
                ) {}
            }
    }

    private fun configurarControles() {

        val categorias = listOf("Todas")
        val ordenes = listOf(
            "Sin ordenar",
            "Menor a mayor precio",
            "Mayor a menor precio"
        )

        spinnerCategoria.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            categorias
        ).also {
            it.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
            )
        }

        spinnerOrden.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            ordenes
        ).also {
            it.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
            )
        }
    }

    private fun mostrarCarga(formato: String) {

        if (productosOriginales.isEmpty()) {
            textoEstado.text = "No se encontraron productos en $formato."
            textoResultados.text = ""
            Toast.makeText(
                this,
                "No se pudieron cargar los productos.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        textoEstado.text =
            "${productosOriginales.size} productos cargados desde $formato."

        actualizarCategorias()
        actualizarResultados()
    }

    private fun actualizarCategorias() {

        val categorias = listOf("Todas") +
                productosOriginales
                    .map { it.categoria }
                    .distinct()
                    .sorted()

        spinnerCategoria.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            categorias
        ).also {
            it.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
            )
        }
    }

    private fun actualizarResultados() {

        if (productosOriginales.isEmpty()) {
            textoResultados.text =
                "Selecciona JSON o XML para cargar los productos."
            return
        }

        val consulta = buscador.text.toString()

        val categoria = spinnerCategoria.selectedItem?.toString() ?: "Todas"

        val productosFiltrados = dao.buscarPorNombre(
            productosOriginales,
            consulta
        )

        val productosPorCategoria = dao.filtrarPorCategoria(
            productosFiltrados,
            categoria
        )

        val productosOrdenados = when (
            spinnerOrden.selectedItemPosition
        ) {
            1 -> dao.ordenarPorPrecio(
                productosPorCategoria,
                true
            )

            2 -> dao.ordenarPorPrecio(
                productosPorCategoria,
                false
            )

            else -> productosPorCategoria
        }

        if (productosOrdenados.isEmpty()) {
            textoResultados.text = "No se encontraron productos."
            return
        }

        textoResultados.text = buildString {
            productosOrdenados.forEach { producto ->
                appendLine("ID: ${producto.id}")
                appendLine("Producto: ${producto.nombre}")
                appendLine("Categoría: ${producto.categoria}")
                appendLine(
                    "Precio: ${formatearPrecio(producto.precio)}"
                )
                appendLine("Descripción: ${producto.descripcion}")
                appendLine("--------------------------------")
            }
        }

        textoEstado.text =
            "Resultados encontrados: ${productosOrdenados.size}"
    }

    private fun formatearPrecio(precio: Int): String {
        return "$ " + String.format(
            Locale("es", "CO"),
            "%,d",
            precio
        )
    }
}
