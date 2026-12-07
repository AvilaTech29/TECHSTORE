package com.techstore.app

/**
 * Representa un producto agregado al carrito de TECHSTORE.
 *
 * @property nombre Nombre del producto.
 * @property precio Precio unitario en pesos colombianos.
 * @property cantidad Unidades seleccionadas.
 */
data class ProductoCarrito(
    val nombre: String,
    val precio: Int,
    var cantidad: Int = 1
)
