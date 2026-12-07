
package com.techstore.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class PerfilActivity : AppCompatActivity() {

    private lateinit var baseDatos: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_perfil)

        baseDatos = DatabaseHelper(this)

        // CONECTAR ELEMENTOS XML
        val textoNombre =
            findViewById<TextView>(R.id.textoNombrePerfil)

        val textoCorreo =
            findViewById<TextView>(R.id.textoCorreoPerfil)

        val textoFecha =
            findViewById<TextView>(R.id.textoFechaPerfil)

        val botonVolver =
            findViewById<Button>(R.id.botonVolverPerfil)

        val botonMisCompras =
            findViewById<Button>(R.id.botonMisCompras)

        // RECUPERAR CORREO DE LA SESION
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

        // VERIFICAR SESION
        if (!sesionActiva || correoUsuario.isEmpty()) {

            Toast.makeText(
                this,
                "Debes iniciar sesión para consultar tu perfil",
                Toast.LENGTH_LONG
            ).show()

            finish()
            return
        }

        // CONSULTAR DATOS EN SQLITE
        val usuario = baseDatos.obtenerUsuario(correoUsuario)

        if (usuario != null) {

            textoNombre.text = usuario.nombre
            textoCorreo.text = usuario.correo
            textoFecha.text = usuario.fechaRegistro

            // ABRIR HISTORIAL DE COMPRAS
            botonMisCompras.setOnClickListener {

                val intent = Intent(
                    this,
                    MisComprasActivity::class.java
                )

                // ENVIAR PARAMETROS DEL USUARIO
                intent.putExtra("ID_USUARIO", usuario.id)
                intent.putExtra("CORREO_USUARIO", usuario.correo)

                startActivity(intent)
            }

        } else {

            Toast.makeText(
                this,
                "No se encontró la información del cliente",
                Toast.LENGTH_LONG
            ).show()

            finish()
            return
        }

        // VOLVER A LA TIENDA
        botonVolver.setOnClickListener {
            finish()
        }
    }

    override fun onDestroy() {

        if (::baseDatos.isInitialized) {
            baseDatos.close()
        }

        super.onDestroy()
    }
}
