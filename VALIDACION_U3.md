# Validación — versión 1.3.1 configurada para el grupo

Fecha: 8 de diciembre de 2026. Paquete cl.santotomas.restaurantevolcan, código 5. Base de la actualización anterior: commit 167550b.

## Configuración real incorporada

Se recibió y verificó google-services.json. El proyecto es **proyectobodega-176a7**, el paquete coincide con la app y la URL coincide con la captura del usuario. El ZIP incluye ese archivo en app/. Google Services genera los recursos de la app al compilar.

Se realizó lectura HTTPS de la base real y de una muestra limitada del esquema existente. La ruta compartida es **inventario_unidad3**, con **id, nombre, cantidad, timestamp**. La app se adaptó a ese formato: nombre/cantidad en el formulario, clave push() guardada también en id y timestamp del servidor. No se agregan campos ajenos al formato del grupo.

La base permite actualmente lectura sin credenciales de aplicación. La app respeta sus reglas y ofrece una cuenta Firebase opcional si se requiere. No se cambiaron ni publicaron reglas. La propuesta segura incluida en firebase/database.rules.json es opcional y se probó solo localmente; no describe los permisos vigentes del proyecto compartido.

**Prueba de escritura en la base real: aprobada tras autorización explícita del usuario.** Se creó un único registro ficticio con clave aleatoria y condición de que la clave no existiera, se consultaron su ID/cantidad/fecha del servidor y se eliminó con condición ETag. Una lectura posterior confirmó su ausencia. No se modificaron registros existentes ni reglas. La prueba fue por REST HTTPS, no desde un teléfono físico. Evidencias: docs/u3/evidencias/firebase-real-lectura.json y firebase-real-escritura.json.

## Pruebas automatizadas

| Grupo | Cantidad | Alcance |
|---|---:|---|
| RedesignFlowTest | 12 | Regresión de pantallas, SQLite, movimientos, filtros, navegación, giro y exportación/intents |
| StockReportTest | 2 | Cálculo y filtros de informes |
| InputRulesTest | 4 | Cantidad, URL, broker/tema y mensaje |
| ConnectedScreensTest | 3 | Módulos integrados, borradores y bloqueo de envío sin conexión |
| FirebaseNetworkTest | 1 | SDK Android real contra emuladores, formulario del grupo, escritura/lectura, fecha, giro y cierre de sesión |
| MqttNetworkTest | 1 | Broker TLS local y cliente externo: envío/recepción, giro y desconexión |
| Firebase Rules | 8 | Propuesta segura opcional: acceso compartido autorizado, permisos, ID, cantidades, campos, integridad y límites |

**Resultado final: 23 pruebas Android y 8 de reglas aprobadas, sin fallos ni omisiones.**

Las pruebas usan Robolectric API 34 con gráficos nativos, emuladores Firebase **demo-volcan** y broker Aedes TLS en localhost. La instancia Firebase de las pruebas está aislada de la configuración real: no escriben en el grupo. La prueba de cuenta crea solo usuarios ficticios en el emulador.

Los resultados exactos, advertencias de lint y capturas están en docs/u3/evidencias/resumen.json. Las capturas de emulador no se presentan como evidencia de escritura en la base real.

## Compilación

- assembleDebug: APK 1.3.1 generado con la configuración recibida.
- testDebugUnitTest: pruebas de regresión e integración con los servicios locales.
- lintDebug: 0 errores y 169 advertencias de mantenimiento.
- assembleDebugAndroidTest: pruebas para dispositivo compiladas; no se ejecutaron en un celular físico.
- No se volvieron a probar cámara, GPS, Google Maps o selector PDF en un teléfono real.

## Hitos y correspondencia con la evaluación

1. Conservar la aplicación Java existente y SQLite.
2. Integrar dependencias Firebase/Google Services y Eclipse Paho.
3. Crear formularios XML con sus botones de envío/consulta y listas.
4. Incorporar el JSON real y adaptar la ruta/formato a la base compartida existente.
5. Implementar guardado con confirmación y lectura de hasta 50 registros, validaciones y manejo de errores.
6. Implementar MQTT TLS asíncrono, publicación/suscripción, QoS 1 y reconexión.
7. Conservar operaciones/borradores al girar, sin persistir contraseña en el estado de pantalla.
8. Ejecutar pruebas y preparar guion de demostración y explicación individual del código.

| Criterio del profesor | Evidencia |
|---|---|
| Integración de la app | Dos módulos accesibles desde Inicio, conserva la bodega previa |
| Formulario Firebase | XML, Guardar en Firebase y Consultar inventario |
| Conexión Firebase | JSON real, URL y proyecto correctos, Google Services, SDK |
| Base externa | inventario_unidad3 y formato del grupo; lectura real verificada |
| MQTT | Paho, broker TLS, publicación y suscripción |
| Formulario MQTT | Conexión, envío, recepción y actividad |
| Hitos | Este documento, guías y evidencias |
| Dominio individual | DEMO_Y_CODIGO.md; practicar explicación/modificación ante el docente |

## Antes de presentar

En un teléfono o emulador con Internet, entrar con admin/admin123 y abrir Inicio → Inventario compartido. Pulsar Consultar. Con autorización del equipo, guardar un registro ficticio, esperar confirmación y comprobarlo desde otro cliente o consola. La base real ya superó la prueba REST de escritura/lectura y retirada del registro ficticio. Sigue pendiente la demostración de la app en un teléfono físico. Probar MQTT en la red de presentación y capturar recepción externa.

El formulario Firebase no sincroniza automáticamente los productos/stock SQLite. Cada guardado crea un nuevo registro, sin reemplazar otros. La lista puede recurrir a caché si falla la red.

## Firma e instalación

El APK 1.3.1 usa la misma firma debug que el APK 1.3 Firebase_pendiente generado en esta sesión, por lo que puede actualizarlo. Esa firma difiere del APK original del repositorio ea315a6. Si Android rechaza actualizar una instalación anterior, compilar con su misma clave para conservar los datos. Desinstalar borra SQLite: respaldar lo necesario antes. El PDF es un informe, no una copia restaurable de la base. No se incluyen claves privadas de firma.
