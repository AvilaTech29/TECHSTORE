
package com.techstore.app

import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.Toast
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RegistroActivity : AppCompatActivity() {

    private lateinit var baseDatos: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_registro)

        baseDatos = DatabaseHelper(this)

        val campoNombre = findViewById<EditText>(R.id.campoNombre)
        val campoCorreo = findViewById<EditText>(R.id.campoCorreo)
        val campoContrasena = findViewById<EditText>(R.id.campoContrasena)
        val campoConfirmar = findViewById<EditText>(
            R.id.campoConfirmarContrasena
        )

        val checkMostrar = findViewById<CheckBox>(
            R.id.checkMostrarContrasenas
        )

        val botonRegistrar = findViewById<Button>(R.id.botonRegistrar)
        val botonVolver = findViewById<Button>(R.id.botonVolver)

        // MOSTRAR U OCULTAR LAS CONTRASEÑAS
        checkMostrar.setOnCheckedChangeListener { _, marcado ->

            val metodo = if (marcado) {
                HideReturnsTransformationMethod.getInstance()
            } else {
                PasswordTransformationMethod.getInstance()
            }

            campoContrasena.transformationMethod = metodo
            campoConfirmar.transformationMethod = metodo

            campoContrasena.setSelection(campoContrasena.text.length)
            campoConfirmar.setSelection(campoConfirmar.text.length)
        }

        // REGISTRAR USUARIO
        botonRegistrar.setOnClickListener {

            val nombre = campoNombre.text.toString().trim()
            val correo = campoCorreo.text.toString().trim()
            val contrasena = campoContrasena.text.toString()
            val confirmar = campoConfirmar.text.toString()

            when {

                nombre.isEmpty() || correo.isEmpty() ||
                        contrasena.isEmpty() || confirmar.isEmpty() -> {

                    Toast.makeText(
                        this,
                        "Completa todos los campos",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                !Patterns.EMAIL_ADDRESS.matcher(correo).matches() -> {

                    Toast.makeText(
                        this,
                        "Ingresa un correo válido",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                contrasena.length < 8 -> {

                    Toast.makeText(
                        this,
                        "La contraseña debe tener al menos 8 caracteres",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                contrasena != confirmar -> {

                    Toast.makeText(
                        this,
                        "Las contraseñas no coinciden",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                else -> {

                    val fecha = SimpleDateFormat(
                        "yyyy-MM-dd HH:mm:ss",
                        Locale.getDefault()
                    ).format(Date())

                    val registrado = baseDatos.registrarUsuario(
                        nombre,
                        correo,
                        contrasena,
                        fecha
                    )

                    if (registrado) {

                        Toast.makeText(
                            this,
                            "¡Registro exitoso!",
                            Toast.LENGTH_LONG
                        ).show()

                        finish()

                    } else {

                        Toast.makeText(
                            this,
                            "Este correo ya está registrado",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }

        // VOLVER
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
