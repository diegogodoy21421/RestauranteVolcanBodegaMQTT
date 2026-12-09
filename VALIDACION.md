# Validación del rediseño 1.2

Entorno: JDK 17, Android SDK 35, Gradle 8.9, AGP 8.7.3.

Comando de verificación:

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleDebugAndroidTest
```

## Pruebas automatizadas

**14 pruebas: 0 fallos y 0 errores.**

`StockReportTest` contiene dos pruebas de estados de stock y filtros combinados.

`RedesignFlowTest` contiene doce pruebas con Robolectric y Android API 34:

- Inicio y renderizado de las ocho pantallas.
- Validación de acceso y envío del usuario al inicio.
- Búsqueda inmediata y conservación de filtros al recrear la pantalla.
- Creación de un producto con código de barras y conservación del historial al deshabilitarlo.
- Entrada que actualiza stock y salida insuficiente que no agrega movimientos.
- Aplicación y restauración de filtros del informe.
- Apertura de la dirección correcta en una URL de Google Maps sin solicitar ubicación.
- Navegación inferior que conserva el usuario.
- Renderizado en modo oscuro y tamaño de pantalla más pequeño.
- Recarga de productos recién creados al volver a Movimientos.
- Conservación del tipo y cantidad del movimiento al recrear la pantalla.
- Apertura del selector PDF con el tipo correcto e instantánea filtrada conservada tras recreación.

Las pruebas generan las vistas de `docs/rediseno/`. Usan datos de prueba y renderizado Android nativo en JVM; no un teléfono ni un emulador conectado.

## Compilaciones y revisión estática

- APK de la aplicación generado correctamente.
- APK de pruebas de instrumentación generado correctamente.
- Android Lint completado sin errores; conserva advertencias de recursos históricos no utilizados, textos/localización y estilo. No se silenciaron comprobaciones para pasar la revisión.
- `git diff --check` sin errores de formato.

## Comprobaciones pendientes en teléfono

La prueba de instrumentación `RepositoryTest` se compiló, pero no se ejecutó en un dispositivo. Para ello:

```sh
./gradlew connectedDebugAndroidTest
```

Antes de una demostración real, comprobar:

1. Escanear un código de barras registrado usando la cámara; aceptar y denegar el permiso.
2. Obtener ubicación con GPS/red y consultar la ruta con Google Maps o navegador.
3. Guardar y abrir un PDF mediante el selector de archivos real.
4. Recorrer el formulario de producto con teclado y probar el tamaño de texto preferido del teléfono.

La prueba PDF en JVM verifica el intent y la instantánea de datos; no prueba la escritura nativa ni el selector real. Tampoco se midieron tiempos de rendimiento ni se realizaron pruebas de usabilidad con usuarios de la empresa.

## Compatibilidad y datos

Versión 1.2, código 3; compileSdk 35, targetSdk 34, minSdk 30. La base sigue en versión 3 y conserva las migraciones existentes. Para actualizar conservando datos se necesita la misma firma que la instalación anterior.
