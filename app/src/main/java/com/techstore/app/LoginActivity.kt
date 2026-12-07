
package com.techstore.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class LoginActivity : AppCompatActivity() {

    private lateinit var baseDatos: DatabaseHelper

    private lateinit var campoCorreo: EditText
    private lateinit var campoContrasena: EditText
    private lateinit var grupoRol: RadioGroup
    private lateinit var botonIngresar: Button
    private lateinit var botonVolver: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        // Inicializar base de datos
        baseDatos = DatabaseHelper(this)

        // Vincular componentes XML
        campoCorreo = findViewById(R.id.campoCorreoLogin)
        campoContrasena = findViewById(R.id.campoContrasenaLogin)
        grupoRol = findViewById(R.id.grupoRolLogin)
        botonIngresar = findViewById(R.id.botonIngresar)
        botonVolver = findViewById(R.id.botonVolverLogin)

        // Botón iniciar sesión
        botonIngresar.setOnClickListener {
            iniciarSesion()
        }

        // Botón volver
        botonVolver.setOnClickListener {
            finish()
        }
    }

    private fun iniciarSesion() {

        val correo = campoCorreo.text.toString().trim()
        val contrasena = campoContrasena.text.toString()

        // Validar campos vacíos
        if (correo.isEmpty() || contrasena.isEmpty()) {
            Toast.makeText(
                this,
                "Completa todos los campos",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        // Obtener rol seleccionado
        val rolSeleccionado = when (grupoRol.checkedRadioButtonId) {
            R.id.radioRolCliente -> "CLIENTE"
            R.id.radioRolAdmin -> "ADMIN"
            else -> ""
        }

        if (rolSeleccionado.isEmpty()) {
            Toast.makeText(
                this,
                "Selecciona un tipo de acceso",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        // Verificar credenciales
        val credencialesValidas =
            baseDatos.verificarUsuario(correo, contrasena)

        if (!credencialesValidas) {
            Toast.makeText(
                this,
                "Correo o contraseña incorrectos",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        // Obtener información del usuario
        val usuario = baseDatos.obtenerUsuario(correo)

        if (usuario == null) {
            Toast.makeText(
                this,
                "No se pudo obtener la información del usuario",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        // Verificar que el rol coincida
        if (!usuario.rol.equals(rolSeleccionado, ignoreCase = true)) {
            Toast.makeText(
                this,
                "No tienes permisos para ingresar con este perfil",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        // Guardar sesión
        getSharedPreferences(
            "TechStoreSesion",
            MODE_PRIVATE
        ).edit().apply {

            putBoolean("sesion_activa", true)
            putString("correo_usuario", usuario.correo)
            putString("nombre_usuario", usuario.nombre)
            putInt("id_usuario", usuario.id)
            putString("rol_usuario", usuario.rol)

            apply()
        }

        Toast.makeText(
            this,
            "Bienvenido a TECHSTORE",
            Toast.LENGTH_SHORT
        ).show()

        // Abrir pantalla principal
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        baseDatos.close()
    }
}
