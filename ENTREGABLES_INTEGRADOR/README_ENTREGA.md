# TECHSTORE – Paquete del proyecto integrador

## Contenido
- `app/`: proyecto Android Kotlin + XML.
- `ENTREGABLES_INTEGRADOR/`: informes Word, matriz Excel, diagramas Mermaid y presentación PowerPoint.
- Rama Git incluida en `.git`: `feature/datos-soa`.

## Módulo de manipulación de datos agregado
- `app/src/main/java/com/techstore/app/DatosActivity.kt`
- `app/src/main/res/layout/activity_datos.xml`
- Registro de `DatosActivity` en `AndroidManifest.xml`.
- Botón `botonModuloDatos` conectado desde `MainActivity.kt`.
- Fuentes: `app/src/main/assets/datos_app.json` y `datos_app.xml`.
- Funciones: seleccionar fuente JSON/XML, buscar por nombre, filtrar categoría y ordenar precio.

## Abrir y validar
1. Extraer el ZIP en una carpeta local.
2. Abrir la carpeta `TechStore` desde Android Studio.
3. Esperar la sincronización de Gradle.
4. Ejecutar `Build > Make Project`.
5. Ejecutar la aplicación en un emulador o dispositivo.
6. Probar el botón **MANIPULACIÓN DE DATOS**, alternar JSON/XML, buscar, filtrar y ordenar.
7. Guardar capturas reales de las pruebas y anexarlas a los informes.

## Estado de verificación de este paquete
- Los XML principales se analizaron y son sintácticamente válidos.
- `datos_app.json` se analizó y es JSON válido con tres registros.
- No se pudo completar la compilación Gradle en el entorno de preparación: Gradle Wrapper intentó descargar `gradle-9.6.0-bin.zip` y el entorno no resolvió `services.gradle.org` (fallo DNS). Por tanto, la compilación debe confirmarse en Android Studio.
- No se ejecutaron pruebas en emulador desde este entorno.
- No se desplegó infraestructura cloud. Los documentos cloud son una arquitectura propuesta y un plan de configuración; no son evidencia de recursos activos.

## Importante
No se deben presentar como realizadas las pruebas en dispositivo ni la configuración cloud hasta ejecutarlas y obtener evidencias reales. La matriz de control identifica cada actividad pendiente.
