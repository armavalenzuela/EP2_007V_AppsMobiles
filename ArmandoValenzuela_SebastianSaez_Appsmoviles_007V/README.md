# MPAZ Notifica

Aplicación móvil Android (Kotlin, Jetpack Compose, Material Design 3, MVVM, Room) para la Escuela Escritora Marcela Paz (San Bernardo): reemplaza el flujo analógico de comunicaciones escolares por emisión, segmentación y trazabilidad de comunicados hacia apoderados, con permisos de emisión diferenciados por perfil.

Es un MVP académico y esta es su versión final. El proyecto se entrega en **modo local**: Room como base de datos y despacho simulado, sin servidor. Toda la información es **100 % ficticia** (RNF-04). Los apoderados son destinatarios finales y no operan la app.

## Guía rápida: de cero a APK firmado

Esta sección lleva el proyecto desde el clon hasta la app corriendo, las pruebas, la cobertura y el APK firmado. Las secciones más abajo tienen el detalle.

### 1. Requisitos

| Herramienta | Versión |
|---|---|
| JDK | 17 o superior (probado con JDK 21) |
| Android Studio | Koala (2024.1) o superior, con AGP 8.5.2 |
| Android SDK | Plataforma 35 y Build-Tools 35.0.0 |
| Emulador o dispositivo | Android 7.0 (API 24) o superior |

### 2. Clonar y preparar el entorno

```
git clone <URL-DEL-REPOSITORIO> MpazNotifica
cd MpazNotifica
```

Si abres el proyecto en Android Studio, crea `local.properties` solo. Si trabajas desde la consola, crea el archivo a mano con la ruta de tu SDK (no se versiona):

```
# local.properties
sdk.dir=/ruta/a/tu/Android/Sdk
```

### 3. Ejecutar la app

1. Enciende un emulador o conecta un dispositivo con depuración USB.
2. Desde Android Studio pulsa **Run** sobre el módulo `app`, o desde la consola:
   ```
   ./gradlew installDebug
   ```
3. La app arranca en **modo local** (base Room del dispositivo, sin servidor). Ingresa con un usuario de prueba:
   - `inspectoria@mpaznotifica.cl` / `inspectoria123`
   - `profesor.4basicoA@mpaznotifica.cl` / `profesor123`

Mantén activo el interruptor **Modo local (sin servidor)** de la pantalla de ingreso: es el modo de funcionamiento de esta entrega.

### 4. Ejecutar las pruebas unitarias

```
./gradlew testDebugUnitTest
```

Usan JUnit 5, Kotest y MockK. Al terminar, el reporte HTML queda en `app/build/reports/tests/testDebugUnitTest/index.html`. Al momento de esta versión: 181 pruebas pasan y 0 fallan.

### 5. Verificar la cobertura (mínimo 80 % en `data/repository`)

```
./gradlew verificarCoberturaRepositorio
```

Esta tarea ejecuta las pruebas y falla si la cobertura de líneas de `data/repository` baja de 80 %. Para ver el reporte HTML de cobertura:

```
./gradlew createDebugUnitTestCoverageReport
```

El reporte queda en `app/build/reports/coverage/test/debug/index.html`. Al momento de esta versión la cobertura de `data/repository` es de 91.9 % (319 de 347 líneas). La cobertura total del proyecto es de 22.8 % de líneas, porque la capa de UI y el ViewModel no tienen pruebas JVM (0 %) y la base local (`data/local`) tiene cobertura baja (11.9 %); el umbral de la rúbrica aplica solo a `data/repository`.

### 6. Pruebas de interfaz (opcionales)

Requieren un emulador o dispositivo encendido:

```
./gradlew connectedDebugAndroidTest
```

### 7. Generar y verificar el APK firmado

La llave de evaluación ya viene en el repositorio: `mpaz-release.jks` (alias `mpaz`) en la raíz del proyecto. Para firmar en tu equipo:

1. Copia la plantilla: `cp keystore.properties.example keystore.properties`.
2. Pon las mismas contraseñas de la llave en `keystore.properties`. `MPAZ_STORE_FILE` debe ser `../mpaz-release.jks` (ruta relativa al módulo `app/`).
3. Compila el APK release:
   ```
   ./gradlew assembleRelease
   ```
4. Verifica la firma con `apksigner`, desde la raíz del proyecto (la carpeta donde está `gradlew`). El SDK de Android Studio queda por defecto en `%LOCALAPPDATA%\Android\Sdk` (Windows), `~/Library/Android/sdk` (macOS) o `~/Android/Sdk` (Linux); si lo instalaste en otro lugar, usa la ruta de `sdk.dir` en `local.properties`.

   **Windows (PowerShell):**
   ```
   & "$env:LOCALAPPDATA\Android\Sdk\build-tools\35.0.0\apksigner.bat" verify --verbose --print-certs "app\build\outputs\apk\release\app-release.apk"
   ```

   **Windows (CMD):**
   ```
   "%LOCALAPPDATA%\Android\Sdk\build-tools\35.0.0\apksigner.bat" verify --verbose --print-certs "app\build\outputs\apk\release\app-release.apk"
   ```

   **macOS:**
   ```
   ~/Library/Android/sdk/build-tools/35.0.0/apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
   ```

   **Linux:**
   ```
   ~/Android/Sdk/build-tools/35.0.0/apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
   ```

   Debe informar `Verified using v2 scheme (APK Signature Scheme v2): true` y el DN `CN=MPAZ Notifica, OU=DSY1105, O=Escuela Escritora Marcela Paz, L=San Bernardo, C=CL`. Si sale `No se reconoce` o `not found`, revisa que exista la carpeta `build-tools\35.0.0` dentro del SDK (se instala desde Android Studio: **SDK Manager → SDK Tools → Android SDK Build-Tools**).


### 8. Orden completo en una sola secuencia

Windows (PowerShell):

```
.\gradlew testDebugUnitTest
.\gradlew verificarCoberturaRepositorio
.\gradlew assembleRelease
& "$env:LOCALAPPDATA\Android\Sdk\build-tools\35.0.0\apksigner.bat" verify --verbose --print-certs "app\build\outputs\apk\release\app-release.apk"
```

macOS / Linux (en Linux cambia `~/Library/Android/sdk` por `~/Android/Sdk`):

```
./gradlew testDebugUnitTest
./gradlew verificarCoberturaRepositorio
./gradlew assembleRelease
~/Library/Android/sdk/build-tools/35.0.0/apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
```

### 9. Problemas frecuentes

| Síntoma | Qué hacer |
|---|---|
| `SDK location not found` | Crea `local.properties` con `sdk.dir=...` (paso 2). |
| `Plugin [id: 'com.google.devtools.ksp' ...] was not found` | Revisa la conexión a Google Maven, Maven Central y plugins.gradle.org. |
| `Received status code 429 from server` | Límite de tasa del repositorio: espera un par de minutos y vuelve a ejecutar; Gradle retoma desde la caché. |
| `Keystore was tampered with, or password was incorrect` | Las contraseñas de `keystore.properties` no coinciden con `mpaz-release.jks`. |
| `Cannot find a keystore` | Verifica que `MPAZ_STORE_FILE` sea `../mpaz-release.jks` y que el archivo esté en la raíz. |
| La app se cierra al ingresar | Se desactivó el modo local. Vuelve a activar el interruptor **Modo local (sin servidor)** en la pantalla de ingreso. |

## Perfiles y usuarios de prueba

| Perfil | Usuario | Clave | Puede emitir |
|---|---|---|---|
| Inspectoría General (emisor principal) | `inspectoria@mpaznotifica.cl` | `inspectoria123` | Todos los tipos y los cuatro alcances. Configura el canal preferente de los apoderados. |
| Profesor/a Jefe 4° Básico A | `profesor.4basicoA@mpaznotifica.cl` | `profesor123` | Tipos pedagógica, citación y salida pedagógica, solo hacia su curso o un apoderado de su curso. |
| Profesor/a Jefe 2° Básico A | `profesor.2basicoA@mpaznotifica.cl` | `profesor123` | Igual que el anterior, para 2° Básico A. |

Las claves no se almacenan en texto plano: se guarda el SHA-256 de `sal de demo + clave` (`domain/Credenciales.kt`). La sal es fija y solo sirve para fines didácticos.

## Requerimientos

| Código | Requerimiento | Estado en la entrega | Dónde |
|---|---|---|---|
| RF-01 | Inicio de sesión diferenciado por perfil | Implementado | `ui/screen/LoginScreen.kt`, `MpazNotificaViewModel.iniciarSesion`, `domain/Credenciales.kt` |
| RF-02 | Opciones de emisión según perfil | Implementado | `ReglasComunicado.tiposPermitidos` y `alcancesPermitidos` |
| RF-03 | Redactar con asunto, cuerpo, tipo y PDF opcional | Implementado | `RedactarComunicadoScreen.kt`, `nativo/ArchivosPdf.kt`, `ReglasComunicado.validar` y `errorAdjunto` |
| RF-04 | Cuatro alcances de destinatarios | Implementado | `ReglasComunicado.destinosPara` y `resolverApoderados` |
| RF-05 | Inspectoría emite a los cuatro alcances | Implementado | `ReglasComunicado.alcancesPermitidos` |
| RF-06 | Profesor/a Jefe solo a su curso | Implementado | `ReglasComunicado.alcancesPermitidos`, `validar` |
| RF-07 | Simulación de despacho por canal con servicios mock | Implementado | `data/remote/ServiciosMock.kt`, `Despachador.kt` |
| RF-08 | Estado despachado/fallido por destinatario | Implementado | `EnvioDestinatario`, `Despachador`, `DetalleComunicadoScreen.kt` |
| RF-09 | Bitácora de comunicados para perfiles emisores | Implementado | `HistorialScreen.kt`, `FuenteLocal` |
| RF-10 | Filtros por fecha, tipo y emisor | Implementado | `domain/ReglasHistorial.kt`, `HistorialScreen.kt` |
| RF-11 | Registro automático de autor, fecha/hora, contenido, destinatarios y canal | Implementado | `Comunicacion` + `EnvioDestinatario`, `FuenteLocal` |
| RF-12 | Autorización con firma legal: solo informativa | Implementado | Casilla de firma física en `RedactarComunicadoScreen`; fuerza correo y agrega el aviso (`ReglasComunicado.canalDe`, `cuerpoFinal`). No se capturan firmas. |
| RF-13 | Canal preferente del apoderado, editable solo por Inspectoría | Implementado | `ui/screen/apoderados/ApoderadosScreen.kt`, `ReglasComunicado.puedeConfigurarCanal`, `ValidadorContacto.canalesDisponibles` |
| RN-01 | Profesor/a Jefe sin colegio completo ni otro curso | Implementado | `ReglasComunicado.validar` |
| RN-02 | Registro inmutable | Implementado | DAOs sin `@Update`/`@Delete` de uso y triggers SQLite (`data/local/AppDatabase.kt`) |
| RNF-01 | Material 3, alertas de confirmación, navegación clara | Implementado | `ui/`, `navigation/AppNavigation.kt` |
| RNF-02 | Wi-Fi o datos móviles; sin modo offline exigido | Cumplido: la app opera completa con la base del dispositivo | `SelectorFuente`, `FuenteLocal` |
| RNF-03 | Sin cámara, micrófono, GPS ni biometría | Cumplido | `AndroidManifest.xml` (INTERNET, ACCESS_NETWORK_STATE, POST_NOTIFICATIONS, VIBRATE) |
| RNF-04 | Datos ficticios | Cumplido | `data/MockData.kt` |


### Supuestos de diseño

- Un apoderado puede tener más de un pupilo (AP1 tiene dos).
- Talleres como entidad propia con pupilos inscritos; el Profesor/a Jefe no emite hacia talleres.
- Sin estado interno de "firma pendiente": la app solo informa.
- Un único intento de despacho por destinatario, sin reintentos; adjunto PDF de hasta 5 MB.
- El PDF adjunto se guarda en el dispositivo.

## Recursos nativos

- **Selector de archivos del sistema (SAF)** para el PDF adjunto, con copia a `filesDir/adjuntos`.
- **Notificación local** al finalizar un envío, con solicitud del permiso `POST_NOTIFICATIONS` (Android 13+); al tocarla se abre la app.
- **Vibración** al confirmar el resultado del envío.

## Arquitectura

```
app/src/main/java/com/mpaznotifica/app
├── model/        Entidades de dominio y formularios (Kotlin puro)
├── domain/       Reglas de negocio puras, testeables en JVM (ReglasComunicado, ReglasHistorial,
│                 ValidadorContacto, Credenciales, Fechas, DatosReferencia)
├── data/
│   ├── local/    Room: entidades, DAOs, mapeos, AppDatabase
│   ├── remote/   Contrato de mensajería y despacho simulado (Despachador, ServiciosMock)
│   ├── repository/ SelectorFuente, FuenteLocal (Room), CacheLocal / AlmacenLocal / RoomCache,
│   │               PreferenciaModo
│   └── MockData.kt  Base sintética inicial
├── nativo/       Archivos PDF (SAF), notificación local, vibración, estado de red
├── viewmodel/    MpazNotificaViewModel (StateFlow)
├── navigation/   Grafo único de navegación con control de sesión
└── ui/           Tema, componentes comunes y pantallas (Compose)
```

Flujo: pantalla (Compose) → `MpazNotificaViewModel` (StateFlow) → `SelectorFuente` → `FuenteLocal` → Room (base local, reglas del dominio) / `Despachador` → `MensajeriaSimulada`.

Las reglas viven en `domain/` sin dependencias de Android, por lo que se prueban sin emulador.

## Cómo ejecutar

1. Abrir la carpeta del proyecto en Android Studio (JDK 17 recomendado para Gradle; el código apunta a JVM 11).
2. Verificar que `gradle.properties` tenga `USAR_API=false` (valor por defecto: la app parte en modo local).
3. Sincronizar Gradle y ejecutar el módulo `app` en un emulador o dispositivo con Android 7.0 (API 24) o superior.
4. Ingresar con alguno de los usuarios de prueba. La base se crea y se siembra automáticamente en el primer arranque.

Mantener las versiones del proyecto (AGP 8.5.2, Gradle 8.7, Kotlin 2.0.0): no actualizar sin revisar compatibilidad.

## Modo local

- La app usa su base Room (`mpaz_local.db`), sin red, con las reglas de negocio del dominio (`ReglasComunicado`, `ValidadorContacto`, `Credenciales`) y el despacho simulado. Login por hash local, redactar y enviar, historial y canal preferente operan y escriben localmente.
- Una franja en la parte superior de todas las pantallas indica **MODO LOCAL**.
- **Restablecer datos locales** borra lo creado y restaura los datos de ejemplo.

## Cómo correr las pruebas

```
./gradlew testDebugUnitTest
```

Frameworks: **JUnit 5** (Jupiter) y **Kotest** (`kotest-runner-junit5`, `kotest-assertions-core`), con MockK para los mocks y JaCoCo para la cobertura.

Cobertura de la capa Repository (criterio de la rúbrica: mínimo 80 % de líneas en `data/repository`):

```
./gradlew verificarCoberturaRepositorio
```

Esta tarea ejecuta las pruebas y falla si la cobertura baja de 80 %. El reporte HTML queda en `app/build/reports/coverage/test/debug/`.

Requisitos del equipo: JDK 17 o superior y Android SDK con la plataforma 35 (`local.properties` con `sdk.dir=...`, no se versiona).

Pruebas JVM (JUnit 5, Kotest, `kotlinx-coroutines-test` y MockK) en `app/src/test`: selector de modo y flujos locales (`app/src/test/.../modo/`), credenciales, reglas de emisión por perfil, validación, adjuntos, firma física, canal preferente, historial y filtros, fechas, despacho simulado e integridad de la base sintética.

Prueba de interfaz (Compose UI Test) en `app/src/androidTest` (`LoginUiTest`): `./gradlew connectedDebugAndroidTest` con un emulador o dispositivo conectado.

## Cómo generar el APK firmado

La llave ya está en el repositorio: `mpaz-release.jks` (alias `mpaz`). Si quieres una llave propia, regénérala con `keytool` y actualiza las cuatro propiedades.

El build `release` firma el APK solo si se definen estas cuatro propiedades (ver la guía rápida, paso 7). Sin ellas, el APK sale sin firmar:

| Propiedad | Contenido |
|---|---|
| `MPAZ_STORE_FILE` | Ruta al keystore (`.jks`) |
| `MPAZ_STORE_PASSWORD` | Clave del keystore |
| `MPAZ_KEY_ALIAS` | Alias de la llave |
| `MPAZ_KEY_PASSWORD` | Clave de la llave |


1. Crear un keystore propio: `keytool -genkeypair -v -keystore mpaz-release.jks -alias mpaz -keyalg RSA -keysize 2048 -validity 10000`
2. Crear `keystore.properties` a partir del ejemplo con las cuatro propiedades.
3. `./gradlew assembleRelease`. El APK queda en `app/build/outputs/apk/release/`.
4. Verificar la firma con el comando de la guía rápida, paso 7 (debe informar el esquema v2 en `true`).
