package com.techstore.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class Usuario(
    val id: Int,
    val nombre: String,
    val correo: String,
    val fechaRegistro: String,
    val rol: String
)

data class ProductoCompra(
    val nombre: String,
    val precio: Int,
    val cantidad: Int
)

data class Pedido(
    val id: Int,
    val fecha: String,
    val total: Long,
    val estado: String,
    val productos: List<ProductoCompra>,
    val nombreDestinatario: String = "",
    val telefonoEntrega: String = "",
    val ciudadEntrega: String = "",
    val direccionEntrega: String = "",
    val metodoPago: String = "Pendiente"
)

data class PedidoAdmin(
    val id: Int,
    val nombreCliente: String,
    val correoCliente: String,
    val fecha: String,
    val total: Long,
    val estado: String,
    val productos: List<ProductoCompra>,
    val nombreDestinatario: String = "",
    val telefonoEntrega: String = "",
    val ciudadEntrega: String = "",
    val direccionEntrega: String = "",
    val metodoPago: String = "Pendiente"
)

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "TechStore.db", null, 6) {

    companion object {
        const val ROL_CLIENTE = "CLIENTE"
        const val ROL_ADMIN = "ADMIN"

        private const val ITERACIONES_PBKDF2 = 600_000
        private const val LONGITUD_CLAVE_BITS = 256
        private const val LONGITUD_SALT_BYTES = 16
        private const val VERSION_HASH_SHA256 = 1
        private const val VERSION_HASH_PBKDF2 = 2

        val ESTADOS_PEDIDO = listOf(
            "Pendiente",
            "En preparación",
            "Enviado",
            "Entregado",
            "Cancelado"
        )
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE usuarios (
                id_usuario INTEGER PRIMARY KEY AUTOINCREMENT,
                nombre TEXT NOT NULL,
                correo TEXT NOT NULL UNIQUE,
                contrasena TEXT NOT NULL,
                fecha_registro TEXT NOT NULL,
                rol TEXT NOT NULL DEFAULT 'CLIENTE',
                contrasena_salt TEXT,
                hash_version INTEGER NOT NULL DEFAULT 2
            )
            """.trimIndent()
        )
        crearTablasPedidos(db)
    }

    private fun crearTablasPedidos(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS pedidos (
                id_pedido INTEGER PRIMARY KEY AUTOINCREMENT,
                id_usuario INTEGER NOT NULL,
                fecha TEXT NOT NULL,
                total INTEGER NOT NULL,
                estado TEXT NOT NULL DEFAULT 'Pendiente',
                nombre_destinatario TEXT NOT NULL DEFAULT '',
                telefono_entrega TEXT NOT NULL DEFAULT '',
                ciudad_entrega TEXT NOT NULL DEFAULT '',
                direccion_entrega TEXT NOT NULL DEFAULT '',
                metodo_pago TEXT NOT NULL DEFAULT 'Pendiente',
                FOREIGN KEY (id_usuario)
                    REFERENCES usuarios(id_usuario)
                    ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS detalle_pedido (
                id_detalle INTEGER PRIMARY KEY AUTOINCREMENT,
                id_pedido INTEGER NOT NULL,
                nombre_producto TEXT NOT NULL,
                precio_unitario INTEGER NOT NULL,
                cantidad INTEGER NOT NULL,
                subtotal INTEGER NOT NULL,
                FOREIGN KEY (id_pedido)
                    REFERENCES pedidos(id_pedido)
                    ON DELETE CASCADE
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        if (oldVersion < 3) {
            crearTablasPedidos(db)
        }

        if (oldVersion < 4) {
            db.execSQL(
                "ALTER TABLE usuarios ADD COLUMN rol TEXT NOT NULL DEFAULT 'CLIENTE'"
            )
        }

        if (oldVersion < 5) {
            // Las cuentas anteriores quedan marcadas como SHA-256.
            // Se migran individualmente tras verificar su contraseña.
            db.execSQL(
                "ALTER TABLE usuarios ADD COLUMN contrasena_salt TEXT"
            )
            db.execSQL(
                """
                ALTER TABLE usuarios
                ADD COLUMN hash_version INTEGER NOT NULL DEFAULT 1
                """.trimIndent()
            )
        }

        if (oldVersion < 6) {
            db.execSQL(
                "ALTER TABLE pedidos ADD COLUMN nombre_destinatario TEXT NOT NULL DEFAULT ''"
            )
            db.execSQL(
                "ALTER TABLE pedidos ADD COLUMN telefono_entrega TEXT NOT NULL DEFAULT ''"
            )
            db.execSQL(
                "ALTER TABLE pedidos ADD COLUMN ciudad_entrega TEXT NOT NULL DEFAULT ''"
            )
            db.execSQL(
                "ALTER TABLE pedidos ADD COLUMN direccion_entrega TEXT NOT NULL DEFAULT ''"
            )
            db.execSQL(
                "ALTER TABLE pedidos ADD COLUMN metodo_pago TEXT NOT NULL DEFAULT 'Pendiente'"
            )
        }
    }

    private fun generarHashLegacy(contrasena: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(contrasena.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun generarSalt(): ByteArray =
        ByteArray(LONGITUD_SALT_BYTES).also { SecureRandom().nextBytes(it) }

    private fun bytesAHex(bytes: ByteArray): String =
        bytes.joinToString("") { "%02x".format(it) }

    private fun hexABytes(texto: String): ByteArray {
        require(texto.length % 2 == 0) { "Cadena hexadecimal inválida" }
        return texto.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    }

    private fun generarHashSeguro(
        contrasena: String,
        salt: ByteArray
    ): ByteArray {
        val spec = PBEKeySpec(
            contrasena.toCharArray(),
            salt,
            ITERACIONES_PBKDF2,
            LONGITUD_CLAVE_BITS
        )
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun registrarUsuario(
        nombre: String,
        correo: String,
        contrasena: String,
        fechaRegistro: String,
        rol: String = ROL_CLIENTE
    ): Boolean {
        if (rol != ROL_CLIENTE && rol != ROL_ADMIN) return false
        if (contrasena.isEmpty()) return false

        val salt = generarSalt()
        val hash = generarHashSeguro(contrasena, salt)
        val db = writableDatabase

        return try {
            val values = ContentValues().apply {
                put("nombre", nombre)
                put("correo", correo)
                put("contrasena", bytesAHex(hash))
                put("contrasena_salt", bytesAHex(salt))
                put("hash_version", VERSION_HASH_PBKDF2)
                put("fecha_registro", fechaRegistro)
                put("rol", rol)
            }
            db.insert("usuarios", null, values) != -1L
        } finally {
            db.close()
        }
    }

    fun verificarUsuario(correo: String, contrasena: String): Boolean {
        if (contrasena.isEmpty()) return false
        val db = writableDatabase

        return try {
            val datos = db.rawQuery(
                """
                SELECT contrasena, contrasena_salt, hash_version
                FROM usuarios WHERE correo = ?
                """.trimIndent(),
                arrayOf(correo)
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    Triple(
                        cursor.getString(0),
                        if (cursor.isNull(1)) null else cursor.getString(1),
                        cursor.getInt(2)
                    )
                } else null
            } ?: return false

            val hashGuardado = datos.first
            val saltGuardada = datos.second
            val version = datos.third

            when (version) {
                VERSION_HASH_SHA256 -> {
                    val hashAnterior = generarHashLegacy(contrasena)
                    val coincide = MessageDigest.isEqual(
                        hashAnterior.toByteArray(Charsets.UTF_8),
                        hashGuardado.toByteArray(Charsets.UTF_8)
                    )
                    if (!coincide) {
                        false
                    } else {
                        val saltNueva = generarSalt()
                        val hashNuevo = generarHashSeguro(contrasena, saltNueva)
                        val values = ContentValues().apply {
                            put("contrasena", bytesAHex(hashNuevo))
                            put("contrasena_salt", bytesAHex(saltNueva))
                            put("hash_version", VERSION_HASH_PBKDF2)
                        }
                        db.update(
                            "usuarios",
                            values,
                            "correo = ? AND hash_version = ?",
                            arrayOf(correo, VERSION_HASH_SHA256.toString())
                        ) > 0
                    }
                }

                VERSION_HASH_PBKDF2 -> {
                    if (saltGuardada.isNullOrBlank()) {
                        false
                    } else {
                        val salt = try {
                            hexABytes(saltGuardada)
                        } catch (_: IllegalArgumentException) {
                            return false
                        }
                        val hashEsperado = try {
                            hexABytes(hashGuardado)
                        } catch (_: IllegalArgumentException) {
                            return false
                        }
                        val hashCalculado = generarHashSeguro(contrasena, salt)
                        MessageDigest.isEqual(hashCalculado, hashEsperado)
                    }
                }

                else -> false
            }
        } finally {
            db.close()
        }
    }

    fun obtenerUsuario(correo: String): Usuario? {
        val db = readableDatabase
        return try {
            db.rawQuery(
                """
                SELECT id_usuario, nombre, correo, fecha_registro, rol
                FROM usuarios WHERE correo = ?
                """.trimIndent(),
                arrayOf(correo)
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    Usuario(
                        id = cursor.getInt(cursor.getColumnIndexOrThrow("id_usuario")),
                        nombre = cursor.getString(cursor.getColumnIndexOrThrow("nombre")),
                        correo = cursor.getString(cursor.getColumnIndexOrThrow("correo")),
                        fechaRegistro = cursor.getString(
                            cursor.getColumnIndexOrThrow("fecha_registro")
                        ),
                        rol = cursor.getString(cursor.getColumnIndexOrThrow("rol"))
                    )
                } else null
            }
        } finally {
            db.close()
        }
    }

    fun obtenerTodosLosUsuarios(): List<Usuario> {
        val db = readableDatabase
        val usuarios = mutableListOf<Usuario>()
        try {
            db.rawQuery(
                """
                SELECT id_usuario, nombre, correo, fecha_registro, rol
                FROM usuarios ORDER BY nombre COLLATE NOCASE ASC
                """.trimIndent(),
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    usuarios.add(
                        Usuario(
                            id = cursor.getInt(cursor.getColumnIndexOrThrow("id_usuario")),
                            nombre = cursor.getString(cursor.getColumnIndexOrThrow("nombre")),
                            correo = cursor.getString(cursor.getColumnIndexOrThrow("correo")),
                            fechaRegistro = cursor.getString(
                                cursor.getColumnIndexOrThrow("fecha_registro")
                            ),
                            rol = cursor.getString(cursor.getColumnIndexOrThrow("rol"))
                        )
                    )
                }
            }
        } finally {
            db.close()
        }
        return usuarios
    }

    fun actualizarRolUsuario(correo: String, nuevoRol: String): Boolean {
        if (correo.isBlank()) return false
        if (nuevoRol != ROL_CLIENTE && nuevoRol != ROL_ADMIN) return false

        val db = writableDatabase

        return try {
            db.beginTransaction()

            // Comprobar que el usuario existe y consultar su rol actual.
            val rolActual = db.rawQuery(
                "SELECT rol FROM usuarios WHERE correo = ?",
                arrayOf(correo)
            ).use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: return false

            // No permitir que el sistema se quede sin administradores.
            if (rolActual == ROL_ADMIN && nuevoRol == ROL_CLIENTE) {
                val cantidadAdministradores = db.rawQuery(
                    "SELECT COUNT(*) FROM usuarios WHERE rol = ?",
                    arrayOf(ROL_ADMIN)
                ).use { cursor ->
                    if (cursor.moveToFirst()) cursor.getInt(0) else 0
                }

                if (cantidadAdministradores <= 1) return false
            }

            val valores = ContentValues().apply {
                put("rol", nuevoRol)
            }

            val filasActualizadas = db.update(
                "usuarios",
                valores,
                "correo = ?",
                arrayOf(correo)
            )

            if (filasActualizadas > 0) {
                db.setTransactionSuccessful()
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        } finally {
            if (db.inTransaction()) {
                db.endTransaction()
            }
            db.close()
        }
    }

    fun registrarPedido(
        idUsuario: Int,
        fecha: String,
        productos: List<ProductoCompra>,
        nombreDestinatario: String = "",
        telefonoEntrega: String = "",
        ciudadEntrega: String = "",
        direccionEntrega: String = "",
        metodoPago: String = "Pendiente"
    ): Long {
        if (productos.isEmpty()) return -1L
        if (productos.any { it.precio <= 0 || it.cantidad <= 0 }) return -1L

        // Los campos nuevos tienen valores predeterminados para mantener
        // compatibilidad con llamadas antiguas mientras se integra el formulario.
        val db = writableDatabase
        var idPedido = -1L
        var transaccionIniciada = false

        try {
            db.beginTransaction()
            transaccionIniciada = true

            val total = productos.sumOf { it.precio.toLong() * it.cantidad }
            val pedidoValues = ContentValues().apply {
                put("id_usuario", idUsuario)
                put("fecha", fecha)
                put("total", total)
                put("estado", "Pendiente")
                put("nombre_destinatario", nombreDestinatario.trim())
                put("telefono_entrega", telefonoEntrega.trim())
                put("ciudad_entrega", ciudadEntrega.trim())
                put("direccion_entrega", direccionEntrega.trim())
                put("metodo_pago", metodoPago.trim())
            }
            idPedido = db.insertOrThrow("pedidos", null, pedidoValues)

            for (producto in productos) {
                val subtotal = producto.precio.toLong() * producto.cantidad
                val detalleValues = ContentValues().apply {
                    put("id_pedido", idPedido)
                    put("nombre_producto", producto.nombre)
                    put("precio_unitario", producto.precio)
                    put("cantidad", producto.cantidad)
                    put("subtotal", subtotal)
                }
                db.insertOrThrow("detalle_pedido", null, detalleValues)
            }

            db.setTransactionSuccessful()
        } catch (_: Exception) {
            idPedido = -1L
        } finally {
            if (transaccionIniciada) db.endTransaction()
            db.close()
        }
        return idPedido
    }

    fun obtenerPedidosUsuario(idUsuario: Int): List<Pedido> {
        val db = readableDatabase
        val pedidos = mutableListOf<Pedido>()
        try {
            db.rawQuery(
                """
                SELECT id_pedido, fecha, total, estado,
                       nombre_destinatario, telefono_entrega, ciudad_entrega,
                       direccion_entrega, metodo_pago
                FROM pedidos WHERE id_usuario = ?
                ORDER BY id_pedido DESC
                """.trimIndent(),
                arrayOf(idUsuario.toString())
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val idPedido = cursor.getInt(cursor.getColumnIndexOrThrow("id_pedido"))
                    val productos = mutableListOf<ProductoCompra>()

                    db.rawQuery(
                        """
                        SELECT nombre_producto, precio_unitario, cantidad
                        FROM detalle_pedido WHERE id_pedido = ?
                        """.trimIndent(),
                        arrayOf(idPedido.toString())
                    ).use { detalle ->
                        while (detalle.moveToNext()) {
                            productos.add(
                                ProductoCompra(
                                    nombre = detalle.getString(
                                        detalle.getColumnIndexOrThrow("nombre_producto")
                                    ),
                                    precio = detalle.getInt(
                                        detalle.getColumnIndexOrThrow("precio_unitario")
                                    ),
                                    cantidad = detalle.getInt(
                                        detalle.getColumnIndexOrThrow("cantidad")
                                    )
                                )
                            )
                        }
                    }

                    pedidos.add(
                        Pedido(
                            id = idPedido,
                            fecha = cursor.getString(cursor.getColumnIndexOrThrow("fecha")),
                            total = cursor.getLong(cursor.getColumnIndexOrThrow("total")),
                            estado = cursor.getString(cursor.getColumnIndexOrThrow("estado")),
                            productos = productos,
                            nombreDestinatario = cursor.getString(cursor.getColumnIndexOrThrow("nombre_destinatario")),
                            telefonoEntrega = cursor.getString(cursor.getColumnIndexOrThrow("telefono_entrega")),
                            ciudadEntrega = cursor.getString(cursor.getColumnIndexOrThrow("ciudad_entrega")),
                            direccionEntrega = cursor.getString(cursor.getColumnIndexOrThrow("direccion_entrega")),
                            metodoPago = cursor.getString(cursor.getColumnIndexOrThrow("metodo_pago"))
                        )
                    )
                }
            }
        } finally {
            db.close()
        }
        return pedidos
    }

    fun obtenerTodosLosPedidos(): List<PedidoAdmin> {
        val db = readableDatabase
        val pedidos = mutableListOf<PedidoAdmin>()
        try {
            db.rawQuery(
                """
                SELECT pedidos.id_pedido, usuarios.nombre, usuarios.correo,
                       pedidos.fecha, pedidos.total, pedidos.estado,
                       pedidos.nombre_destinatario, pedidos.telefono_entrega,
                       pedidos.ciudad_entrega, pedidos.direccion_entrega,
                       pedidos.metodo_pago
                FROM pedidos
                INNER JOIN usuarios ON pedidos.id_usuario = usuarios.id_usuario
                ORDER BY pedidos.id_pedido DESC
                """.trimIndent(),
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val idPedido = cursor.getInt(cursor.getColumnIndexOrThrow("id_pedido"))
                    val productos = mutableListOf<ProductoCompra>()

                    db.rawQuery(
                        """
                        SELECT nombre_producto, precio_unitario, cantidad
                        FROM detalle_pedido WHERE id_pedido = ?
                        """.trimIndent(),
                        arrayOf(idPedido.toString())
                    ).use { detalle ->
                        while (detalle.moveToNext()) {
                            productos.add(
                                ProductoCompra(
                                    nombre = detalle.getString(
                                        detalle.getColumnIndexOrThrow("nombre_producto")
                                    ),
                                    precio = detalle.getInt(
                                        detalle.getColumnIndexOrThrow("precio_unitario")
                                    ),
                                    cantidad = detalle.getInt(
                                        detalle.getColumnIndexOrThrow("cantidad")
                                    )
                                )
                            )
                        }
                    }

                    pedidos.add(
                        PedidoAdmin(
                            id = idPedido,
                            nombreCliente = cursor.getString(
                                cursor.getColumnIndexOrThrow("nombre")
                            ),
                            correoCliente = cursor.getString(
                                cursor.getColumnIndexOrThrow("correo")
                            ),
                            fecha = cursor.getString(cursor.getColumnIndexOrThrow("fecha")),
                            total = cursor.getLong(cursor.getColumnIndexOrThrow("total")),
                            estado = cursor.getString(cursor.getColumnIndexOrThrow("estado")),
                            productos = productos,
                            nombreDestinatario = cursor.getString(cursor.getColumnIndexOrThrow("nombre_destinatario")),
                            telefonoEntrega = cursor.getString(cursor.getColumnIndexOrThrow("telefono_entrega")),
                            ciudadEntrega = cursor.getString(cursor.getColumnIndexOrThrow("ciudad_entrega")),
                            direccionEntrega = cursor.getString(cursor.getColumnIndexOrThrow("direccion_entrega")),
                            metodoPago = cursor.getString(cursor.getColumnIndexOrThrow("metodo_pago"))
                        )
                    )
                }
            }
        } finally {
            db.close()
        }
        return pedidos
    }

    fun actualizarEstadoPedido(idPedido: Int, nuevoEstado: String): Boolean {
        if (nuevoEstado !in ESTADOS_PEDIDO || idPedido <= 0) return false
        val db = writableDatabase
        return try {
            val values = ContentValues().apply { put("estado", nuevoEstado) }
            db.update(
                "pedidos",
                values,
                "id_pedido = ?",
                arrayOf(idPedido.toString())
            ) > 0
        } catch (_: Exception) {
            false
        } finally {
            db.close()
        }
    }
}