
package com.techstore.app

import android.content.Context
import android.os.Handler
import android.util.Log
import android.webkit.JavascriptInterface
import android.widget.Toast

class WebAppBridge(private val context: Context) {

    companion object {
        private const val TAG = "TALLER_WEB2"
    }

    @JavascriptInterface
    fun seleccionarProducto(nombre: String?) {

        val producto = nombre?.trim()

        if (producto.isNullOrEmpty()) {
            Log.w(TAG, "Se recibió una selección de producto vacía.")
            return
        }

        Log.d(
            TAG,
            "Producto seleccionado desde JavaScript: $producto"
        )

        Handler(context.mainLooper).post {
            Toast.makeText(
                context,
                "Producto seleccionado: $producto",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
