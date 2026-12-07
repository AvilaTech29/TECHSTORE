
package com.techstore.app

object Calificaciones {

    // REQ-01: Datos inmutables
    val nombreEstudiante: String = "Jhoned Leandro Avila Ahuanari"
    val carrera: String = "Ingeniería de Sistemas"
    val asignatura: String = "Programación para Dispositivos Móviles"

    // REQ-02: Notas mutables de los tres cortes
    var notaCorte1: Double = 4.2
    var notaCorte2: Double = 3.5
    var notaCorte3: Double? = null

    // REQ-04: Función para calcular el promedio
    fun calcularPromedio(
        n1: Double,
        n2: Double,
        n3: Double
    ): Double = (n1 + n2 + n3) / 3

    // Generar reporte académico
    fun generarReporte(): String {

        // REQ-03: Null Safety con operador Elvis
        val notaFinal3 = notaCorte3 ?: 0.0

        val promedio = calcularPromedio(
            notaCorte1,
            notaCorte2,
            notaFinal3
        )

        val estado = if (promedio >= 3.0) {
            "APROBADO"
        } else {
            "REPROBADO"
        }

        return """
            REPORTE DE CALIFICACIONES
            -------------------------
            Estudiante: $nombreEstudiante
            Carrera: $carrera
            Asignatura: $asignatura
            Nota corte 1: $notaCorte1
            Nota corte 2: $notaCorte2
            Nota corte 3: $notaFinal3
            Promedio: ${String.format("%.2f", promedio)}
            Estado: $estado
        """.trimIndent()
    }
}
