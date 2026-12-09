# Firebase del grupo — configuración incorporada

Versión 1.3.1. El archivo google-services.json proporcionado por Diego ya está incluido en app/ dentro del ZIP de esta entrega. El paquete coincide con la app: `cl.santotomas.restaurantevolcan`.

| Configuración | Valor |
|---|---|
| Proyecto | proyectobodega-176a7 |
| Base | https://proyectobodega-176a7-default-rtdb.firebaseio.com |
| Ruta compartida existente | inventario_unidad3 |
| Formato verificado | id, nombre, cantidad, timestamp |

Se confirmó mediante consulta HTTPS que esta base existe, que la ruta contiene registros y que el formato indicado coincide con el del grupo. **No se cambiaron sus reglas ni los registros existentes.** Tras autorización explícita del usuario, se creó un único registro ficticio, se leyó y se eliminó. Una consulta final confirmó que ya no existe. La prueba se realizó por REST HTTPS; el formulario Android se validó en emuladores.

## Abrir y probar

1. Descomprimir el ZIP y abrir su carpeta en Android Studio. `app/google-services.json` ya está colocado junto a app/build.gradle.
2. Sincronizar Gradle con JDK 17+, SDK 35 y generar/ejecutar app. También se entrega un APK ya configurado.
3. Entrar con el acceso local habitual: admin / admin123.
4. Abrir Inicio → **Inventario compartido**. La URL ya está cargada y la conexión se inicia automáticamente.
5. Pulsar **Consultar inventario** para ver hasta 50 registros del grupo.
6. Para la demostración autorizada por el equipo, escribir un nombre de producto de prueba y cantidad positiva. Pulsar **Guardar en Firebase**, esperar la confirmación y volver a consultar.
7. Consultar desde otra instalación o desde Realtime Database y comprobar el registro.

**No es necesario iniciar sesión con el correo institucional para usar el acceso de grupo actual.** Se verificó lectura sin credenciales de aplicación. La app respeta las reglas que ya estén publicadas; no las amplía ni evita sus restricciones. La escritura también fue aceptada por el servidor durante la prueba autorizada. Las reglas siguen siendo las establecidas por el grupo.

## Acceso opcional con cuenta

La casilla «Usar una cuenta de Firebase (opcional)» muestra correo/contraseña para cuando el equipo establezca reglas que exijan Firebase Authentication. Esa cuenta de app es distinta del acceso administrativo a Firebase Console y del login local de demostración. No introducir la contraseña institucional por suposición ni enviar contraseñas al chat.

Se conserva una **propuesta de reglas con autenticación y membresía** en firebase/database.rules.json, probada exclusivamente en emuladores. **No representa las reglas actuales del grupo y no fue publicada.** Si el equipo desea adoptarla, primero debe acordar las cuentas, autorizar los UID y comprobar compatibilidad con las demás apps. No pegarla automáticamente sobre las reglas existentes: cambiaría el acceso de los compañeros.

## Qué se comparte

El nuevo módulo usa exactamente la colección del grupo:

```
inventario_unidad3
  CLAVE_GENERADA
    id: CLAVE_GENERADA
    nombre: nombre del producto
    cantidad: entero positivo
    timestamp: fecha del servidor en milisegundos
```

Cada envío crea un registro nuevo con push(). No reemplaza la raíz ni suma automáticamente a un registro ya existente. La lista utiliza orderByKey().limitToLast(50).get(); puede recurrir a caché si falla la red.

Los productos, existencias y movimientos de las pantallas originales continúan en SQLite. No se migró ese inventario ni se sincronizan automáticamente sus cambios con Firebase. El nuevo formulario satisface el envío y consulta externa requeridos por la evaluación.

## Si aparece un error

- Falta google-services.json: usar el ZIP configurado de esta entrega; el archivo debe estar en app/. No colocarlo junto al APK.
- No matching client found: JSON de otro paquete. El archivo recibido y verificado sí corresponde a esta app.
- Sin conexión: revisar Internet, la URL y disponibilidad de Firebase.
- Permiso denegado al consultar o guardar: revisar las reglas con el propietario. La app no puede concederse acceso.
- Si el equipo exige una cuenta de app, activar la opción de cuenta y usar una creada en Firebase Authentication. No confundirla con Google Console.

El archivo Android de configuración no contiene una clave privada de cuenta de servicio. Se incluye en el ZIP para reproducir la compilación; está ignorado por Git y no se ha subido al repositorio remoto.

## Referencias

- https://firebase.google.com/docs/android/setup
- https://firebase.google.com/docs/database/android/read-and-write
- https://firebase.google.com/docs/auth/android/password-auth
- https://firebase.google.com/docs/database/rest/save-data
