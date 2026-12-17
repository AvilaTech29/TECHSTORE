
package com.techstore.app

import android.content.Context
import android.util.Log
import android.util.Xml
import org.json.JSONArray
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream

class RegistroDao(context: Context) {

    private val appContext = context.applicationContext

    companion object {
        private const val TAG = "RegistroDao"
    }

    // Cargar productos desde JSON y medir tamaño y tiempo
    fun cargarDesdeJson(): List<RegistroDominio> {
        val tiempoInicio = System.nanoTime()

        return try {
            val bytes = appContext.assets
                .open("datos_app.json")
                .use { it.readBytes() }

            val contenido = String(bytes, Charsets.UTF_8)
            val arreglo = JSONArray(contenido)
            val productos = mutableListOf<RegistroDominio>()

            for (i in 0 until arreglo.length()) {
                val objeto = arreglo.getJSONObject(i)

                productos.add(
                    RegistroDominio(
                        id = objeto.getInt("id"),
                        nombre = objeto.getString("nombre"),
                        categoria = objeto.getString("categoria"),
                        precio = objeto.getInt("precio"),
                        descripcion = objeto.getString("descripcion")
                    )
                )
            }

            val tiempoFinal = System.nanoTime()
            val tiempoMs = (tiempoFinal - tiempoInicio) / 1_000_000.0

            Log.d(TAG, "Formato: JSON")
            Log.d(TAG, "Tamaño del archivo: ${bytes.size} bytes")
            Log.d(TAG, "Tiempo de lectura y procesamiento: $tiempoMs ms")
            Log.d(TAG, "Productos cargados desde JSON: ${productos.size}")

            productos

        } catch (e: Exception) {
            Log.e(TAG, "Error al leer el archivo JSON", e)
            emptyList()
        }
    }

    // Cargar productos desde XML y medir tamaño y tiempo
    fun cargarDesdeXml(): List<RegistroDominio> {
        val tiempoInicio = System.nanoTime()

        return try {
            val bytes = appContext.assets
                .open("datos_app.xml")
                .use { it.readBytes() }

            val parser = Xml.newPullParser()
            val productos = mutableListOf<RegistroDominio>()

            ByteArrayInputStream(bytes).use { input ->
                parser.setInput(input, "UTF-8")

                var id = 0
                var nombre = ""
                var categoria = ""
                var precio = 0
                var descripcion = ""

                var evento = parser.eventType

                while (evento != XmlPullParser.END_DOCUMENT) {

                    if (evento == XmlPullParser.START_TAG) {
                        when (parser.name) {
                            "id" -> {
                                id = parser.nextText().toIntOrNull() ?: 0
                            }

                            "nombre" -> {
                                nombre = parser.nextText()
                            }

                            "categoria" -> {
                                categoria = parser.nextText()
                            }

                            "precio" -> {
                                precio = parser.nextText().toIntOrNull() ?: 0
                            }

                            "descripcion" -> {
                                descripcion = parser.nextText()
                            }
                        }
                    }

                    if (
                        evento == XmlPullParser.END_TAG &&
                        parser.name == "producto"
                    ) {
                        if (id > 0 && nombre.isNotBlank()) {
                            productos.add(
                                RegistroDominio(
                                    id = id,
                                    nombre = nombre,
                                    categoria = categoria,
                                    precio = precio,
                                    descripcion = descripcion
                                )
                            )
                        }

                        id = 0
                        nombre = ""
                        categoria = ""
                        precio = 0
                        descripcion = ""
                    }

                    evento = parser.next()
                }
            }

            val tiempoFinal = System.nanoTime()
            val tiempoMs = (tiempoFinal - tiempoInicio) / 1_000_000.0

            Log.d(TAG, "Formato: XML")
            Log.d(TAG, "Tamaño del archivo: ${bytes.size} bytes")
            Log.d(TAG, "Tiempo de lectura y procesamiento: $tiempoMs ms")
            Log.d(TAG, "Productos cargados desde XML: ${productos.size}")

            productos

        } catch (e: Exception) {
            Log.e(TAG, "Error al leer el archivo XML", e)
            emptyList()
        }
    }

    // Buscar productos por nombre
    fun buscarPorNombre(
        productos: List<RegistroDominio>,
        consulta: String
    ): List<RegistroDominio> {

        if (consulta.isBlank()) {
            return productos
        }

        return productos.filter {
            it.nombre.contains(consulta.trim(), ignoreCase = true)
        }
    }

    // Filtrar productos por categoría
    fun filtrarPorCategoria(
        productos: List<RegistroDominio>,
        categoria: String
    ): List<RegistroDominio> {

        if (
            categoria.isBlank() ||
            categoria.equals("Todas", ignoreCase = true)
        ) {
            return productos
        }

        return productos.filter {
            it.categoria.equals(categoria.trim(), ignoreCase = true)
        }
    }

    // Ordenar productos por precio
    fun ordenarPorPrecio(
        productos: List<RegistroDominio>,
        ascendente: Boolean = true
    ): List<RegistroDominio> {

        return if (ascendente) {
            productos.sortedBy { it.precio }
        } else {
            productos.sortedByDescending { it.precio }
        }
    }
}
