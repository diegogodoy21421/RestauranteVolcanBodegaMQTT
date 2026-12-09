# Demostración individual — Volcán Bodega, Unidad III

## Presentación de la modificación

«Sobre nuestra aplicación de bodega incorporé un formulario para guardar y consultar registros en la base Firebase compartida por el grupo, y un canal de avisos mediante MQTT. Conservamos las funciones anteriores de productos, movimientos e informes.»

## Firebase

1. Abrir Inicio → Inventario compartido. Mostrar el proyecto del grupo y la URL ya configurada.
2. Pulsar Consultar inventario y mostrar los registros existentes del equipo.
3. Con autorización para la demostración, registrar «Producto de prueba Diego» con cantidad 3.
4. Esperar la confirmación de guardado; pulsar Consultar y mostrar el registro desde otra instalación o desde la consola.
5. Probar cantidad cero: la app debe rechazarla.

«El formulario está definido en activity_cloud.xml. CloudActivity recoge los datos y CloudViewModel mantiene la operación al girar la pantalla. Se usa la misma ruta inventario_unidad3 que el grupo y los campos id, nombre, cantidad y timestamp. push() genera una clave y setValue() escribe solo en esa nueva ubicación. ServerValue.TIMESTAMP registra la fecha del servidor. get() recupera hasta 50 registros.»

«La app utiliza los permisos ya configurados en la base. El acceso con una cuenta Firebase es opcional y se usa si las reglas lo exigen. El acceso a la consola sirve para administrar el proyecto; no equivale al login de una app.»

El inventario local SQLite sigue siendo independiente. El formulario no migra ni modifica automáticamente el stock local. No afirmar que las pruebas locales sustituyen la demostración en el teléfono.

## MQTT

1. Abrir Mensajería MQTT. Broker predeterminado: `ssl://test.mosquitto.org:8886`.
2. Acordar el mismo tema con el otro celular o MQTT Explorer. Ejemplo: `volcan/bodega/grupo21421/demo-diego`.
3. En MQTT Explorer usar host test.mosquitto.org, puerto 8886, TLS y validación de certificado activados, MQTT 3.1.1.
4. Conectar la app y esperar la suscripción confirmada.
5. Enviar «Registro compartido guardado · prueba Diego» y mostrar la recepción en el otro cliente.
6. Enviar una respuesta desde el otro cliente y mostrar RECIBIDO en Android. El eco del propio mensaje por sí solo no demuestra recepción externa.
7. Girar el celular: conserva conexión y actividad. Desconectar al terminar.

«MQTT usa publicación y suscripción. El broker distribuye mensajes a los clientes suscritos al mismo tema. Paho MqttAsyncClient realiza la comunicación asíncrona. connectComplete restaura la suscripción tras reconectar, messageArrived recibe mensajes y el resultado de publish confirma la entrega al broker. QoS 1 puede entregar duplicados; la confirmación no significa que alguien ya leyó el mensaje.»

El broker público es de pruebas: usar mensajes ficticios, sin contraseñas ni datos personales. Esta versión permite brokers TLS sin autenticación; no configura credenciales MQTT. Comprobar su disponibilidad en la red de la presentación.

## Archivos principales

| Archivo | Función |
|---|---|
| app/build.gradle, build.gradle | Firebase Database/Auth, Google Services, Paho |
| app/google-services.json | Configuración Android real del grupo, incluida en el ZIP |
| res/layout/activity_cloud.xml | Formulario y lista Firebase en XML |
| ui/cloud/CloudActivity.java | Botones y presentación de registros |
| ui/cloud/CloudViewModel.java | Conexión, validación, guardado, consulta y estado |
| res/layout/activity_mqtt.xml | Formulario y actividad MQTT en XML |
| ui/mqtt/MqttViewModel.java | Broker, publicación, suscripción y callbacks |
| connectivity/InputRules.java | Validación de cantidad, URL, broker y mensaje |
| firebase/database.rules.json | Propuesta segura opcional, no desplegada |

Los archivos Java se encuentran en app/src/main/java/cl/santotomas/restaurantevolcan/.

## Preguntas probables

- ¿Firebase y MQTT son lo mismo? Firebase almacena datos; MQTT distribuye mensajes por un broker.
- ¿Todos usan la misma base? Sí: mismo proyecto, URL, ruta y formato compartidos. Las reglas determinan los permisos.
- ¿Qué pasa con SQLite? Conserva el inventario y los movimientos previos. No se sincronizan automáticamente con el nuevo formulario.
- ¿Qué ocurre sin Internet? La bodega local funciona; Firebase informa el estado o espera confirmación. MQTT intenta reconectar tras perder una conexión establecida.
- ¿Qué ocurre al girar? ViewModel conserva operaciones y canal. Los campos conservan borradores; la contraseña no se guarda en el estado del formulario.
- ¿MQTT cambia existencias? No, solo transmite avisos; las entradas y salidas mantienen sus validaciones.
- ¿Qué debo dominar individualmente? Recoger campos, validar, cambiar un texto/campo, explicar push/setValue/get y los callbacks de MQTT. Practicarlo antes de presentar.

## Evidencias finales

Capturar lectura del grupo, guardado confirmado, registro en consola y recepción externa MQTT. Revisar VALIDACION_U3.md para distinguir lo comprobado localmente, las pruebas REST reales de lectura/escritura y la demostración pendiente en el teléfono.
