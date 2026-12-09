# Reproducir las pruebas de Unidad III

## Android, validaciones y regresión

Desde la raíz, con JDK 17+, SDK 35 y Android Studio sincronizado:

```
./gradlew assembleDebug testDebugUnitTest lintDebug assembleDebugAndroidTest
```

En Windows, usar `gradlew.bat`. Las pruebas de red se omiten por defecto cuando no se habilitan sus propiedades. No requieren servicios externos para ejecutar la regresión normal. ConnectedScreensTest utiliza una instancia Firebase ficticia aislada para comprobar borradores y bloqueo de envío sin conexión. Ninguna prueba automatizada escribe en el proyecto del grupo.

`assembleDebugAndroidTest` compila las pruebas para dispositivo; **no significa que se hayan ejecutado en un celular**. Robolectric usa Android API 34 y gráficos nativos para las pruebas de interfaz. Sus capturas se generan en app/build/u3-previews.

## Reglas y datos compartidos en el emulador Firebase

Con Node compatible con Firebase CLI y Java instalado:

```
cd tests/firebase
npm ci
npm test
```

La CLI carga el firebase.json de la raíz, inicia los emuladores y ejecuta rules.test.cjs. Usa únicamente **demo-volcan**, sin acceso a un proyecto real. Comprueba la propuesta de reglas seguras opcionales: permisos, membresía, validación, integridad y lectura desde otra cuenta. Estas reglas no se publican ni representan las que usa actualmente el grupo. El servidor local debe poder escuchar en 127.0.0.1:9000 y :9099.

## SDK Android real contra Firebase local

Con los emuladores iniciados en demo-volcan:

```
./gradlew -I tests/network-tests.gradle -Dvolcan.firebaseNetworkTests=true testDebugUnitTest --tests cl.santotomas.restaurantevolcan.ui.FirebaseNetworkTest
```

También se puede ejecutar ese comando mediante `firebase emulators:exec --only auth,database --project demo-volcan "COMANDO"` desde la raíz. La prueba sustituye únicamente la instancia Firebase de su JVM por demo-volcan y crea una cuenta ficticia en el emulador Auth, autoriza su UID por el endpoint administrativo LOCAL, usa el formulario Android para guardar/consultar y verifica giro/cierre de sesión. Nunca utiliza una clave de administración real.

## MQTT TLS con un cliente separado

1. `npm ci --prefix tests/mqtt`.
2. Generar un certificado LOCAL para localhost con OpenSSL (fuera del repositorio):

```
openssl req -x509 -newkey rsa:2048 -nodes -keyout key.pem -out cert.pem -days 2 -subj "/CN=localhost" -addext "subjectAltName=DNS:localhost,IP:127.0.0.1"
```

3. Copiar el almacén cacerts del JDK a un archivo de prueba, por ejemplo test-cacerts. Importar en ESA COPIA el certificado:

```
keytool -importcert -noprompt -alias volcan-local-test -file cert.pem -keystore test-cacerts -storepass changeit
```

4. Iniciar `node tests/mqtt/broker.cjs /ruta/cert.pem /ruta/key.pem`.
5. Desde otra terminal del mismo computador, usando la ruta absoluta del almacén:

```
./gradlew -I tests/network-tests.gradle -Dvolcan.networkTests=true -Dvolcan.testTrustStore=/ruta/test-cacerts testDebugUnitTest --tests cl.santotomas.restaurantevolcan.ui.MqttNetworkTest
```

La prueba conecta el ViewModel y el formulario Android al broker, conecta otro cliente Paho independiente, comprueba PUBACK y recepción externa, gira la pantalla y desconecta. El certificado de prueba no se incorpora a la app ni se deshabilita la validación TLS. No subir certificados privados, almacenes ni contraseñas a GitHub.
