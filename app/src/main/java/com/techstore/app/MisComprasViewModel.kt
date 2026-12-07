
package com.techstore.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

sealed class MisComprasUiState {
    object Cargando : MisComprasUiState()
    data class Exito(val pedidos: List<Pedido>) : MisComprasUiState()
    data class Error(val mensaje: String) : MisComprasUiState()
}

class MisComprasViewModel(application: Application) :
    AndroidViewModel(application) {

    private val baseDatos = DatabaseHelper(application)

    private val ejecutor: ExecutorService =
        Executors.newSingleThreadExecutor()

    private val _estado = MutableLiveData<MisComprasUiState>()
    val estado: LiveData<MisComprasUiState> = _estado

    fun cargarPedidos(correo: String) {
        if (correo.isBlank()) {
            _estado.value = MisComprasUiState.Error(
                "No se encontró el correo del usuario."
            )
            return
        }

        _estado.value = MisComprasUiState.Cargando

        ejecutor.execute {
            try {
                val usuario = baseDatos.obtenerUsuario(correo)

                if (usuario == null) {
                    _estado.postValue(
                        MisComprasUiState.Error(
                            "No se encontró la cuenta del cliente."
                        )
                    )
                } else {
                    val pedidos =
                        baseDatos.obtenerPedidosUsuario(usuario.id)

                    _estado.postValue(
                        MisComprasUiState.Exito(pedidos)
                    )
                }
            } catch (e: Exception) {
                _estado.postValue(
                    MisComprasUiState.Error(
                        "No fue posible consultar el historial."
                    )
                )
            }
        }
    }

    override fun onCleared() {
        ejecutor.shutdown()
        baseDatos.close()
        super.onCleared()
    }
}
