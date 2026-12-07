
package com.techstore.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

class MainActivityViewModel(application: Application) :
    AndroidViewModel(application) {

    private val preferencias = application.getSharedPreferences(
        "TechStoreDatos",
        Application.MODE_PRIVATE
    )

    private val _carrito = MutableLiveData<List<ProductoCarrito>>(
        emptyList()
    )

    val carrito: LiveData<List<ProductoCarrito>> = _carrito

    init {
        cargarCarrito()
    }

    fun obtenerCarritoActual(): List<ProductoCarrito> {
        return _carrito.value.orEmpty()
    }

    fun agregarProducto(
        nombre: String,
        precio: Int,
        cantidad: Int = 1
    ): String {

        if (nombre.isBlank() || precio <= 0 || cantidad <= 0) {
            return "Los datos del producto no son válidos"
        }

        val productos = obtenerCarritoActual()
            .map { it.copy() }
            .toMutableList()

        val cantidadValida = cantidad.coerceAtMost(99)
        val existente = productos.find { it.nombre == nombre }

        if (existente != null) {
            val disponible = 99 - existente.cantidad

            if (disponible <= 0) {
                return "Has alcanzado el máximo de 99 unidades"
            }

            val agregada = cantidadValida.coerceAtMost(disponible)
            existente.cantidad += agregada

            publicarYGuardar(productos)

            return "$nombre: ahora tienes ${existente.cantidad} unidades"
        }

        productos.add(
            ProductoCarrito(nombre, precio, cantidadValida)
        )

        publicarYGuardar(productos)

        return "$nombre agregado al carrito ($cantidadValida unidades)"
    }

    fun eliminarProducto(posicion: Int): String? {
        val productos = obtenerCarritoActual()
            .map { it.copy() }
            .toMutableList()

        if (posicion !in productos.indices) return null

        val eliminado = productos.removeAt(posicion)

        publicarYGuardar(productos)

        return eliminado.nombre
    }

    fun vaciarCarrito() {
        publicarYGuardar(emptyList())
    }

    private fun publicarYGuardar(productos: List<ProductoCarrito>) {
        val copia = productos.map { it.copy() }

        _carrito.value = copia

        guardarCarrito(copia)
    }

    private fun guardarCarrito(productos: List<ProductoCarrito>) {
        val datos = productos.joinToString(";") {
            "${it.nombre}|${it.precio}|${it.cantidad}"
        }

        preferencias.edit()
            .putString("productos", datos)
            .apply()
    }

    private fun cargarCarrito() {
        val datos = preferencias.getString("productos", "").orEmpty()

        val productos = mutableListOf<ProductoCarrito>()

        if (datos.isNotEmpty()) {
            datos.split(";").forEach { registro ->

                val partes = registro.split("|")

                if (partes.size == 3) {
                    val nombre = partes[0]
                    val precio = partes[1].toIntOrNull() ?: 0
                    val cantidad = partes[2].toIntOrNull() ?: 1

                    if (
                        nombre.isNotBlank() &&
                        precio > 0 &&
                        cantidad in 1..99
                    ) {
                        productos.add(
                            ProductoCarrito(nombre, precio, cantidad)
                        )
                    }
                }
            }
        }

        _carrito.value = productos
    }
}
