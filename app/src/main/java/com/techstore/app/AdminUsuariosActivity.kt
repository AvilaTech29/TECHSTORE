
package com.techstore.app

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class AdminUsuariosActivity : AppCompatActivity() {

    private lateinit var baseDatos: DatabaseHelper
    private lateinit var contenedorUsuarios: LinearLayout
    private lateinit var textoCantidadUsuarios: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // RECUPERAR INFORMACION DE LA SESION
        val preferencias = getSharedPreferences(
            "TechStoreSesion",
            MODE_PRIVATE
        )

        val sesionActiva = preferencias.getBoolean(
            "sesion_activa",
            false
        )

        val correoSesion = preferencias.getString(
            "correo_usuario",
            ""
        ) ?: ""

        // INICIALIZAR BASE DE DATOS
        baseDatos = DatabaseHelper(this)

        // CONSULTAR EL USUARIO DIRECTAMENTE EN SQLITE
        val usuarioActual = try {
            if (correoSesion.isNotEmpty()) {
                baseDatos.obtenerUsuario(correoSesion)
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }

        // VALIDAR SESION Y ROL ACTUAL DEL USUARIO
        if (!sesionActiva ||
            usuarioActual?.rol != DatabaseHelper.ROL_ADMIN
        ) {

            Toast.makeText(
                this,
                "Acceso exclusivo para administradores",
                Toast.LENGTH_LONG
            ).show()

            val intent = Intent(
                this,
                MainActivity::class.java
            ).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_NEW_TASK
            }

            startActivity(intent)
            finish()
            return
        }

        // MOSTRAR INTERFAZ
        setContentView(R.layout.activity_admin_usuarios)

        contenedorUsuarios = findViewById(
            R.id.contenedorAdminUsuarios
        )

        textoCantidadUsuarios = findViewById(
            R.id.textoCantidadUsuarios
        )

        val botonVolver = findViewById<Button>(
            R.id.botonVolverAdminUsuarios
        )

        botonVolver.setOnClickListener {
            finish()
        }

        cargarUsuarios()
    }

    // CONSULTAR USUARIOS
    private fun cargarUsuarios() {

        contenedorUsuarios.removeAllViews()

        val usuarios = try {
            baseDatos.obtenerTodosLosUsuarios()
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Error al consultar los usuarios",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        textoCantidadUsuarios.text =
            "Usuarios registrados: ${usuarios.size}"

        if (usuarios.isEmpty()) {
            contenedorUsuarios.addView(
                crearTexto(
                    "No hay usuarios registrados.",
                    16f,
                    "#B8B8B8",
                    false
                )
            )
            return
        }

        for (usuario in usuarios) {
            crearTarjetaUsuario(usuario)
        }
    }

    // CREAR TARJETA DE USUARIO
    private fun crearTarjetaUsuario(usuario: Usuario) {

        val tarjeta = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            setPadding(
                dp(18),
                dp(18),
                dp(18),
                dp(18)
            )

            background = GradientDrawable().apply {
                setColor(Color.rgb(38, 38, 38))
                cornerRadius = dp(14).toFloat()
                setStroke(
                    dp(1),
                    Color.rgb(66, 66, 66)
                )
            }

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(16)
            }
        }

        tarjeta.addView(
            crearTexto(
                usuario.nombre,
                19f,
                "#F5F5F5",
                true
            )
        )

        tarjeta.addView(
            crearTexto(
                "Correo: ${usuario.correo}",
                14f,
                "#B8B8B8",
                false
            )
        )

        tarjeta.addView(
            crearTexto(
                "Fecha de registro: ${usuario.fechaRegistro}",
                13f,
                "#B8B8B8",
                false
            )
        )

        tarjeta.addView(
            crearTexto(
                "Rol actual: ${usuario.rol}",
                16f,
                "#4ADE80",
                true
            )
        )

        tarjeta.addView(
            crearTexto(
                "Cambiar rol:",
                14f,
                "#D1D1D1",
                true
            )
        )

        val selectorRol = Spinner(this)

        val roles = listOf(
            DatabaseHelper.ROL_CLIENTE,
            DatabaseHelper.ROL_ADMIN
        )

        val adaptador = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            roles
        )

        adaptador.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        selectorRol.adapter = adaptador

        val posicionActual = roles.indexOf(usuario.rol)

        if (posicionActual >= 0) {
            selectorRol.setSelection(posicionActual)
        }

        tarjeta.addView(selectorRol)

        val botonGuardar = Button(this).apply {

            text = "GUARDAR CAMBIO DE ROL"

            setTextColor(Color.rgb(23, 23, 23))

            setBackgroundColor(
                Color.rgb(245, 245, 245)
            )

            setOnClickListener {

                val nuevoRol =
                    selectorRol.selectedItem.toString()

                if (nuevoRol == usuario.rol) {

                    Toast.makeText(
                        this@AdminUsuariosActivity,
                        "El usuario ya tiene ese rol",
                        Toast.LENGTH_SHORT
                    ).show()

                    return@setOnClickListener
                }

                // EVITAR QUE EL ADMIN SE QUITE SU PROPIO ROL
                val preferencias = getSharedPreferences(
                    "TechStoreSesion",
                    MODE_PRIVATE
                )

                val correoSesion = preferencias.getString(
                    "correo_usuario",
                    ""
                )

                if (usuario.correo == correoSesion &&
                    nuevoRol != DatabaseHelper.ROL_ADMIN
                ) {

                    Toast.makeText(
                        this@AdminUsuariosActivity,
                        "No puedes quitarte tu propio rol ADMIN",
                        Toast.LENGTH_LONG
                    ).show()

                    return@setOnClickListener
                }

                // ACTUALIZAR ROL EN SQLITE
                val actualizado =
                    baseDatos.actualizarRolUsuario(
                        usuario.correo,
                        nuevoRol
                    )

                if (actualizado) {

                    Toast.makeText(
                        this@AdminUsuariosActivity,
                        "Rol actualizado correctamente",
                        Toast.LENGTH_SHORT
                    ).show()

                    cargarUsuarios()

                } else {

                    Toast.makeText(
                        this@AdminUsuariosActivity,
                        "No se pudo actualizar el rol",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

        tarjeta.addView(botonGuardar)

        contenedorUsuarios.addView(tarjeta)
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

            setTextColor(
                Color.parseColor(color)
            )

            setPadding(
                0,
                dp(6),
                0,
                dp(6)
            )

            if (negrita) {
                setTypeface(null, Typeface.BOLD)
            }
        }
    }

    // CONVERTIR DP
    private fun dp(valor: Int): Int {
        return (
                valor * resources.displayMetrics.density
                ).toInt()
    }

    override fun onDestroy() {

        if (::baseDatos.isInitialized) {
            baseDatos.close()
        }

        super.onDestroy()
    }
}
