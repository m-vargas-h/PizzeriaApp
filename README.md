# PizzeriaApp

Aplicación Android en Kotlin para la gestión de una pizzería, construida durante el curso a partir de la app de consola PizzeriaKotlin. El proyecto es **modular** (Gradle), sigue el patrón **MVVM** con los principios **SOLID** y **KISS**, y en la semana 8 integra los **componentes fundamentales de Android**:

- **Activities** por funcionalidad, conectadas con **intents explícitos**.
- Un **Service** en primer plano que notifica al cliente cuando su pedido va en camino y cuando llega.
- Un **Content Provider** de solo lectura, protegido con permiso propio, para exportar pedidos a otras apps.
- **Broadcast Receivers** para la conexión a Wi-Fi y para avisos internos de la app.
- **Intents implícitos** para compartir y exportar, y un **intent filter** que abre la app desde un enlace de confirmación (`pizzeriaapp://pedido/{id}`).

La interfaz usa **Jetpack Compose** y **Material 3**, y se adapta a teléfono y tablet.

## Entorno

| Componente | Versión |
|---|---|
| Android Studio | Rabbit 2 \| 2026.2.2 Patch 1 (Build AI-262.10968.63.2622.16840690) |
| Android SDK | `C:\Users\Miguel\AppData\Local\Android\Sdk` |
| SDK Platform | Android 17.0 (API 37) |
| SDK Tools | Android Emulator 37.2.13 · Platform-Tools 37.0.1 · Emulator hypervisor driver 2.2.0 |
| AVD | Pixel 4 · API 37 (teléfono) · Pixel Tablet · API 37 (tablet) |
| Kotlin / AGP / Gradle | Kotlin 2.2.10 · Android Gradle Plugin 9.5.1 · Gradle 9.6.0 |
| UI | Jetpack Compose (BOM 2026.02.01) · Material 3 |
| Arquitectura | MVVM · ViewModel + LiveData · Coroutines |
| Pruebas | JUnit 4 · coroutines-test · Compose UI Test · Espresso-Intents · JaCoCo 0.8.13 |

## Configuración del proyecto

| Parámetro | Valor |
|---|---|
| Plantilla | Empty Activity (Jetpack Compose) |
| Paquete | `cl.duoc.pizzeriaapp` |
| Lenguaje | Kotlin · Kotlin DSL (`build.gradle.kts`) · catálogo de versiones `gradle/libs.versions.toml` |
| Minimum SDK | API 24 (Android 7.0), configuración usada en clases |
| Target / Compile SDK | API 37 |

## Componentes de Android (semana 8)

Todos los componentes se declaran en `app/src/main/AndroidManifest.xml`. Las Activities viven en `app/src/main/java/cl/duoc/pizzeriaapp/`; el Service, el Content Provider y los Receivers, en el paquete `componentes/`.

### Activities

Cada funcionalidad principal tiene su propia Activity. Todas extienden `PizzeriaActivity`, que crea los ViewModels con la Factory, registra los receivers y resuelve la navegación. Cada Activity concreta solo indica qué pantalla muestra.

| Activity | Pantalla | `exported` | Función |
|---|---|---|---|
| `MainActivity` | Inicio | `true` (LAUNCHER) | Logotipo, resumen de la jornada y botones hacia las demás Activities; pide el permiso de notificaciones (Android 13+) |
| `PedidosActivity` | Pedidos | `false` | Formulario de pedido, listado con acciones (actualizar, cancelar, compartir) y exportación |
| `ClientesActivity` | Clientes | `false` | Registro de clientes y listado de clientes y repartidores |
| `RepartidoresActivity` | Repartidores | `false` | Seguimiento: disponibilidad, distancia y pedido que lleva cada repartidor |
| `ProductosActivity` | Productos | `false` | Menú del día y productos promocionables |
| `ConfirmacionPedidoActivity` | Confirmación | `true` | Detalle de un pedido abierto desde el enlace externo `pizzeriaapp://pedido/{id}` |

Los datos se comparten entre Activities porque los repositorios viven en `PizzeriaApplication.container`. Al volver a una Activity (`onRestart`), el resumen se actualiza.

### Service – `EntregaService`

*Started Service* en primer plano (`foregroundServiceType="dataSync"`), con la misma estructura que el `SyncService` de la guía: `serviceJob` + `serviceScope`, `onStartCommand`, `stopSelf`, `onDestroy` y `onBind` que retorna `null`.

1. En Pedidos, **Despachar** asigna el repartidor más cercano y el pedido pasa a *En camino*.
2. `RegistroViewModel` publica el id del pedido y la Activity inicia el servicio con un intent explícito (`EntregaService.iniciar`).
3. El servicio pasa a primer plano (`startForeground`) con la notificación fija "Seguimiento de entregas". Por eso sigue funcionando con la app en segundo plano.
4. Notifica al cliente *"Tu pedido va en camino con …"*, espera el reparto simulado (15 s), marca el pedido como *Entregado* en el repositorio y notifica *"Tu pedido llegó"*.
5. Avisa a la Activity visible (`PedidoActualizadoReceiver`) y a quien observe el provider (`notifyChange`). Sin entregas pendientes, se detiene solo.

Tocar cualquier notificación abre Pedidos, con Inicio debajo en la pila (`TaskStackBuilder` + `parentActivityName`).

### Content Provider – `PedidosProvider`

Comparte los pedidos de la jornada con otras apps, por ejemplo una de gestión externa de la pizzería.

| Elemento | Valor |
|---|---|
| Autoridad | `cl.duoc.pizzeriaapp.provider` |
| URIs | `content://cl.duoc.pizzeriaapp.provider/pedidos` (lista) · `.../pedidos/{id}` (un pedido), resueltas con `UriMatcher` |
| Columnas | `_id`, `cliente`, `correo`, `estado`, `productos`, `total`, `repartidor`, `fecha` (`PedidosContract`) |
| Operaciones | `query` y `getType`; `insert`, `update` y `delete` lanzan `UnsupportedOperationException` (solo lectura) |
| Permiso | `exported="true"` con `readPermission="cl.duoc.pizzeriaapp.permission.LEER_PEDIDOS"`, de nivel `signature`: solo lo obtienen apps firmadas con la misma llave |

**Decisión de diseño:** el provider arma un `MatrixCursor` con los datos del mismo `PedidoRepository` que usa la app, en lugar de una base SQLite aparte. Así hay una sola fuente de datos y no se duplica ni se desincroniza la información (SRP y KISS). El botón **Exportar** de Pedidos lee los pedidos a través del provider con `ContentResolver`, la misma vía que usaría una app externa, y los comparte como CSV.

### Broadcast Receivers

Se registran en tiempo de ejecución en `PizzeriaActivity.onStart` y se desregistran en `onStop`, con `RECEIVER_NOT_EXPORTED`.

| Receiver | Intent Filter | Evento | Respuesta |
|---|---|---|---|
| `ConnectivityReceiver` | `ConnectivityManager.CONNECTIVITY_ACTION` (sistema) | El dispositivo se conecta a Wi-Fi | `MainViewModel.sincronizarPedidos()` recarga la jornada y muestra *"Wi-Fi conectado: N pedidos sincronizados"* |
| `PedidoActualizadoReceiver` | `cl.duoc.pizzeriaapp.action.PEDIDO_ACTUALIZADO` (propia de la app) | `EntregaService` entregó un pedido | La Activity visible refresca su listado sin salir de la pantalla |

`ConnectivityReceiver` se registra en tiempo de ejecución porque, desde Android 7, los cambios de conectividad ya no llegan a receivers declarados en el manifest. Ignora el estado inicial que entrega el sistema al registrarse (`isInitialStickyBroadcast`) y solo avisa en el cambio a Wi-Fi.

### Permisos del manifest

| Permiso | Uso |
|---|---|
| `POST_NOTIFICATIONS` | Notificaciones de entrega (se pide en tiempo de ejecución en Android 13+) |
| `FOREGROUND_SERVICE` · `FOREGROUND_SERVICE_DATA_SYNC` | `EntregaService` en primer plano |
| `ACCESS_NETWORK_STATE` | `ConnectivityReceiver` consulta si la red activa es Wi-Fi |
| `cl.duoc.pizzeriaapp.permission.LEER_PEDIDOS` (declarado, `signature`) | Protege la lectura de `PedidosProvider` |

## Intents

| Tipo | Dónde | Detalle |
|---|---|---|
| **Explícito** | Botones de Inicio y menú ⋮ | `Intent(this, PedidosActivity::class.java)` y equivalentes (`PizzeriaActivity.navegarA`); volver a Inicio usa `FLAG_ACTIVITY_CLEAR_TOP` |
| **Explícito** | Inicio del servicio | `Intent(context, EntregaService::class.java)` con el id del pedido como extra |
| **Explícito** | "Ver todos los pedidos" en Confirmación | Abre `PedidosActivity` |
| **Implícito** | Ícono compartir de cada pedido y botón de Confirmación | `ACTION_SEND` (`text/plain`) con `createChooser`: datos del pedido y enlace de confirmación; el correo del cliente queda precargado (`EXTRA_EMAIL`) |
| **Implícito** | Botón **Exportar** de Pedidos | `ACTION_SEND` con el CSV leído desde `PedidosProvider` |
| **Intent filter** | `ConfirmacionPedidoActivity` | `VIEW` + `DEFAULT` + `BROWSABLE`, `scheme="pizzeriaapp"`, `host="pedido"` |

Prueba del intent filter desde la terminal:

```powershell
$env:Path += ";$env:LOCALAPPDATA\Android\Sdk\platform-tools"
adb shell am start -a android.intent.action.VIEW -d "pizzeriaapp://pedido/1002"
```

## Integración entre componentes

```
PedidosActivity ── Despachar ──► RegistroViewModel ──► PedidoRepository (pedido En camino)
       ▲                               │ pedidoEnCamino (LiveData)
       │                               ▼
       │                 PizzeriaActivity ── intent explícito ──► EntregaService (primer plano)
       │                                                               │ notificación "en camino"
       │                                                               │ … 15 s …
       │                                                               │ entregarPedido() en el repositorio
       │                                                               │ notificación "llegó"
       └──── PedidoActualizadoReceiver ◄── broadcast PEDIDO_ACTUALIZADO┤
                                                                       └──► notifyChange(PedidosProvider)

Botón Exportar ──► ContentResolver ──► PedidosProvider ──► PedidoRepository ──► CSV ──► ACTION_SEND (otra app)
Wi-Fi conectado ──► ConnectivityReceiver ──► MainViewModel.sincronizarPedidos() ──► Snackbar
Enlace pizzeriaapp://pedido/{id} ──► intent filter ──► ConfirmacionPedidoActivity ──► compartir (ACTION_SEND)
```

## Diseño de la interfaz (Jetpack Compose y Material 3)

| Pantalla | Elementos |
|---|---|
| **Principal** (`InicioScreen`) | `Image` con el logotipo (vector `logo_pizzeria`), `Text` con el resumen breve de la app, tarjeta de resumen de la jornada y `Button` hacia Pedidos, Clientes, Repartidores y Productos, organizados con `Column`, `Row` y `LazyColumn` |
| **Formulario de pedido** (`FormularioPedido`) | Selección de cliente y producto, `OutlinedTextField` de cantidad y notas, **validación en tiempo real** (`isError` + `supportingText`) y botón **Crear pedido** habilitado solo con datos válidos |
| **Listado de pedidos** (`PedidosScreen`) | `LazyColumn` dinámica; cada tarjeta muestra **título** (cliente), **descripción breve** (estado con color), botones **Actualizar** (Marcar listo, Despachar, Marcar entregado) y **Cancelar** (con diálogo de confirmación), e ícono de compartir |
| **Repartidores** (`RepartidoresScreen`) | Tarjeta por repartidor con disponibilidad, distancia y pedido en camino |
| **Confirmación** (`ConfirmacionPedidoScreen`) | Detalle del pedido del enlace o aviso si no existe |

**Estados del pedido:** En preparación → Listo → En camino → Entregado (o Entregado directo si es retiro en local). Se puede **Cancelar** antes de salir a reparto. Los pedidos *Entregado*, *Rechazado* y *Cancelado* son finales y no muestran acciones.

**Diseño adaptable:**

| Situación | Comportamiento |
|---|---|
| Teléfono vertical | Una columna desplazable |
| Ancho ≥ 600 dp (teléfono horizontal, tablet) | Inicio en dos columnas (`BoxWithConstraints`): información a la izquierda, navegación a la derecha |
| Tablet | El contenido de todas las pantallas se limita a 840 dp de ancho, centrado (`widthIn`) |
| Formularios en horizontal | Desplazamiento vertical para que ningún campo quede cortado |

El tema, los colores, la tipografía y los componentes (`TopAppBar`, `Card`, `Button`, `OutlinedButton`, `AlertDialog`, `Snackbar`, indicadores de progreso) provienen de Material 3.

## Arquitectura MVVM

```
┌────────────────── APP (módulo :app) ────────────────────────────────────────────────────────┐
│  Activities (PizzeriaActivity) · EntregaService · PedidosProvider · Receivers · AppContainer │
└───────────────────────────────┬─────────────────────────────────────────────────────────────┘
                                │ crea ViewModels (Factory) y entrega callbacks
┌──────────────────── VIEW (módulo :ui, Jetpack Compose) ─────────────────────────────────────┐
│  PizzeriaRoute ─► PizzeriaScreen ─► Inicio · Pedidos · Clientes · Repartidores · Productos · │
│                                     Confirmación · FormularioCliente · FormularioPedido     │
└───────────────▲──────────────────────────────────────────────────────┬──────────────────────┘
                │ LiveData (estado, cargando, mensajes, pedidoEnCamino)│ acciones
┌───────────────┴──────────────── VIEWMODEL (módulo :ui) ──────────────▼──────────────────────┐
│  MainViewModel (resumen, sincronización) · RegistroViewModel (formularios y acciones) ·      │
│  ConsultaViewModel (catálogo) ── BaseViewModel: progreso, mensajes, errores, simultaneidad   │
└───────────────▲──────────────────────────────────────────────────────┬──────────────────────┘
                │ resultados (suspend)                                 │ interfaces
┌───────────────┴──────────────────── MODEL (módulo :data) ────────────▼──────────────────────┐
│  Repositorios (interfaces + Impl) · FuenteDatosPizzeria (Mutex) · EstadoPizzeria ·          │
│  model/ · service/ (Registro, GestionPedidos: avanzarPedido, Despacho, Inventario)          │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
```

| Pantalla (Activity) | ViewModel | Repositorios |
|---|---|---|
| Inicio (`MainActivity`) | `MainViewModel` | `ResumenRepository` |
| Pedidos (`PedidosActivity`) | `RegistroViewModel` (formulario, actualizar, cancelar) · `MainViewModel` (listado y totales) | `PedidoRepository` · `ResumenRepository` |
| Clientes (`ClientesActivity`) | `RegistroViewModel` · `MainViewModel` | `ClienteRepository` · `ResumenRepository` |
| Repartidores (`RepartidoresActivity`) | `MainViewModel` | `ResumenRepository` |
| Productos (`ProductosActivity`) | `ConsultaViewModel` | `ProductoRepository` |
| Confirmación (`ConfirmacionPedidoActivity`) | `MainViewModel` | `ResumenRepository` |

## Principios SOLID y KISS aplicados

| Principio | Aplicación en el proyecto |
|---|---|
| **S** – Responsabilidad única | Una Activity por funcionalidad; `EntregaService` solo sigue entregas; `PedidosProvider` solo expone datos; cada receiver atiende un evento; un repositorio por entidad; un ViewModel por responsabilidad |
| **O** – Abierto/cerrado | Una Activity nueva extiende `PizzeriaActivity` sin modificarla; una fuente de datos nueva se agrega como otra implementación de los repositorios |
| **L** – Sustitución de Liskov | Los repositorios falsos de las pruebas reemplazan a los reales |
| **I** – Segregación de interfaces | Cuatro interfaces de repositorio pequeñas |
| **D** – Inversión de dependencias | ViewModels, Service y Provider dependen de las interfaces de `AppContainer`; el módulo `:ui` no conoce las Activities (recibe callbacks) |
| **KISS** | Inyección manual con `AppContainer`; `LiveData`, visto en clases; provider sobre el repositorio existente (sin base de datos extra); selección del formulario por identificador |
| **DRY** | `PizzeriaActivity` concentra ViewModels, receivers y navegación de las seis Activities; `BaseViewModel.ejecutar()` concentra progreso y errores |

## Estructura modular

```
PizzeriaApp/
├── app/      Módulo principal (Android Application)
│   ├── PizzeriaActivity.kt      Base de las Activities: ViewModels, receivers, navegación e intents
│   ├── MainActivity.kt · PedidosActivity.kt · ClientesActivity.kt · RepartidoresActivity.kt ·
│   │   ProductosActivity.kt · ConfirmacionPedidoActivity.kt
│   ├── componentes/             EntregaService, NotificacionesPedido, PedidosProvider, PedidosContract,
│   │                            ExportadorPedidos, ConnectivityReceiver, PedidoActualizadoReceiver,
│   │                            CompartirPedido
│   ├── PizzeriaApplication.kt · AppContainer.kt
│   └── res/drawable/ic_notificacion.xml
├── ui/       Módulo de UI (Android Library) – View y ViewModel
│   ├── viewmodel/               BaseViewModel, MainViewModel, RegistroViewModel, ConsultaViewModel, Factory
│   ├── screens/                 PizzeriaRoute, PizzeriaScreen, Inicio, Pedidos, Clientes, Repartidores,
│   │                            Productos y ConfirmacionPedido
│   ├── components/              MenuPrincipal, FormularioCliente, FormularioPedido, ResumenCard...
│   ├── navigation/              Pantalla (título, ícono y si aparece en el menú)
│   ├── theme/                   Tema Material 3
│   └── res/drawable/logo_pizzeria.xml
├── data/     Módulo de datos (Kotlin Library) – Model
│   ├── data/ · data/repository/ · model/ · service/ · app/ · annotations/
└── utils/    Módulo de utilidades (Kotlin Library): validaciones, moneda y fecha
```

```
app ──► ui ──► data ──► utils
 └──► data, utils
```

## Configuración de Gradle

| Archivo | Contenido relevante |
|---|---|
| `settings.gradle.kts` | `:app`, `:data`, `:ui`, `:utils` |
| `gradle/libs.versions.toml` | Versiones centralizadas; semana 8: `espresso-intents`, `androidx.test:rules` y `jacoco` |
| `app/build.gradle.kts` | Módulos del proyecto, Compose, `kotlinx-coroutines-android` (Service); pruebas con Compose UI Test, Espresso-Intents y `GrantPermissionRule`; cobertura con `enableAndroidTestCoverage` y `enableUnitTestCoverage` |
| `ui/build.gradle.kts` | Compose + Material 3, ViewModel, LiveData, coroutines; `enableUnitTestCoverage` |
| `data/build.gradle.kts` | Kotlin JVM, coroutines, JUnit 4; plugin `jacoco` con `jacocoTestReport` |
| `utils/build.gradle.kts` | Kotlin JVM, Java 11 |

## Ejecución

1. Abrir el proyecto en Android Studio y esperar el **Gradle sync**.
2. Iniciar el AVD **Pixel 4 API 37** o **Pixel Tablet API 37** desde **Tools > Device Manager**.
3. Presionar **Run 'app'** (`Shift + F10`) y **aceptar el permiso de notificaciones**.
4. Para usar `adb` desde PowerShell: `$env:Path += ";$env:LOCALAPPDATA\Android\Sdk\platform-tools"`.

| Prueba manual | Comando o acción |
|---|---|
| Service | Pedidos → crear pedido → **Marcar listo** → **Despachar** → presionar Home y esperar 15 s |
| Broadcast Receiver (Wi-Fi) | `adb shell svc wifi disable` y luego `adb shell svc wifi enable` con la app abierta |
| Content Provider (acceso externo) | `adb shell content query --uri content://cl.duoc.pizzeriaapp.provider/pedidos` → `SecurityException` (requiere `LEER_PEDIDOS`) |
| Intent filter | `adb shell am start -a android.intent.action.VIEW -d "pizzeriaapp://pedido/1002"` |

## Pruebas

**113 pruebas automatizadas.**

| Tipo | Módulo | Pruebas | Comando |
|---|---|---|---|
| Unitarias del Model | `:data` | 46 | `.\gradlew :data:test` |
| Unitarias de ViewModels e integración Model ↔ ViewModel | `:ui` | 41 | `.\gradlew :ui:testDebugUnitTest` |
| Instrumentadas en el AVD | `:app` | 25 | `.\gradlew :app:connectedDebugAndroidTest` |
| Unitaria de plantilla | `:app` | 1 | `.\gradlew :app:testDebugUnitTest` |

### Pruebas nuevas de la semana 8

| Clase | Módulo | Qué valida |
|---|---|---|
| `AvanzarPedidoTest` | data | Cada etapa del pedido, repartidor más cercano, retiro en local, sin repartidores disponibles y cancelado sin avanzar |
| `PedidoAccionesTest` | data | Qué estados se pueden cancelar y avanzar |
| `EstadoPizzeriaTest` | data | Cancelados fuera del total vendido; búsqueda de pedidos y del pedido de cada repartidor |
| `RepositoriosTest` (+4) | data | Despacho del #1003, cancelación, `entregarPedido` solo en camino y una vez, id inexistente |
| `RegistroTest` (+2) | data | Id correlativo de clientes; un duplicado conserva su id |
| `RegistroViewModelTest` (+6) | ui | Mensajes de actualizar y cancelar, `pedidoEnCamino` para iniciar el servicio, sin repartidores y errores |
| `MainViewModelTest` (+1) | ui | `sincronizarPedidos()` recarga el estado y avisa |
| `PizzeriaAppUiTest` | app | Logotipo y resumen; botones y menú abren la Activity correcta (**intents explícitos**, Espresso-Intents) |
| `ClientesUiTest` · `ProductosUiTest` | app | Registro con validación en tiempo real y catálogo |
| `PedidosUiTest` | app | Validación de cantidad, selección conservada al recrear, Marcar listo → Cancelar con confirmación, despacho de retiro en local, **compartir** y **exportar** (intents implícitos) |
| `ConfirmacionPedidoUiTest` | app | El enlace abre el pedido y uno inexistente se informa |
| `FormularioPedidoTest` | app | La selección se conserva aunque cambie el orden de las listas (retroalimentación semana 7) |
| `ComponentesAndroidTest` | app | Provider (columnas, lista, un pedido, tipo MIME, solo lectura, permiso `signature`), intent filter, lectura del enlace y receivers |
| `EntregaServiceTest` | app | El servicio entrega el pedido en camino y el cambio se ve en el repositorio |

Las pruebas instrumentadas comparten los datos de la app durante una corrida. Por eso cada una actúa sobre pedidos distintos (#1003 se despacha, #1002 lo entrega el servicio, #1001 y #1004 solo se leen).

### Cobertura (JaCoCo)

| Módulo | Pruebas | Instrucciones | Ramas | Detalle |
|---|---|---|---|---|
| `:data` | Unitarias | 79 % | 65 % | `data.repository` 95 %, `data` 92 % |
| `:ui` | Unitarias | 6 % | 6 % | `ui.viewmodel` **94 %** (91 % de ramas) |
| `:app` | Instrumentadas | 92 % | 58 % | `componentes` 92 % (Service, Provider, Receivers e intents) |

| Reporte | Comando | Archivo |
|---|---|---|
| data | `.\gradlew :data:test` | `data/build/reports/jacoco/test/html/index.html` |
| ui | `.\gradlew :ui:createDebugUnitTestCoverageReport` | `ui/build/reports/coverage/test/debug/index.html` |
| app | `.\gradlew :app:createDebugAndroidTestCoverageReport` (emulador encendido) | `app/build/reports/coverage/androidTest/debug/connected/index.html` |

El 6 % total de `:ui` se explica por cómo mide JaCoCo: cada reporte solo considera las clases de su módulo. Las pantallas Compose de `:ui` se validan con las pruebas instrumentadas que viven en `:app`, por lo que no suman en el reporte de `:ui`. La lógica de presentación (ViewModels) tiene 94 % de cobertura.

### Pruebas funcionales en el emulador

| Escenario | Resultado esperado | Pixel 4 | Tablet |
|---|---|---|---|
| Abrir la app | Inicio con logotipo, resumen y botones (dos columnas en tablet y en horizontal) | ✅ | ✅ |
| Botones y menú ⋮ | Cada uno abre su Activity; atrás vuelve a Inicio con el resumen actualizado | ✅ | ✅ |
| Despachar un pedido y dejar la app en segundo plano | Notificaciones "en camino" y "llegó"; el listado se actualiza solo | ✅ | ✅ |
| Cancelar un pedido | Diálogo de confirmación y estado *Cancelado* sin acciones | ✅ | ✅ |
| Apagar y encender el Wi-Fi | Snackbar *"Wi-Fi conectado: N pedidos sincronizados"* | ✅ | ✅ |
| Consultar el provider con adb | `SecurityException`: requiere `LEER_PEDIDOS` | ✅ | ✅ |
| Exportar y compartir | Selector de apps con el CSV o con los datos del pedido y su enlace | ✅ | ✅ |
| Abrir `pizzeriaapp://pedido/1002` | Confirmación del pedido #1002 | ✅ | ✅ |
| Rotar con el formulario de pedido abierto | Se conservan cliente, producto, cantidad y notas | ✅ | ✅ |

## Mejoras aplicadas desde la retroalimentación

### Semana 4

| Recomendación | Implementación |
|---|---|
| Formularios para registrar clientes y pedidos | `FormularioCliente` y `FormularioPedido`, con validación en vivo |
| Pruebas unitarias de descuentos, IVA y estados | Clases de prueba en `data/src/test` |
| ViewModel para administrar el estado de la interfaz | Tres ViewModels MVVM con `LiveData` |

### Semana 5

| Recomendación | Implementación |
|---|---|
| Trasladar estados visuales y Snackbar desde `MainActivity` al módulo UI | `PizzeriaRoute` gestiona Scaffold, barra superior y Snackbar |
| Mantener la actividad principal solo como punto de entrada | Hoy, cada Activity solo declara su pantalla; la configuración común está en `PizzeriaActivity` |
| Evidenciar estructura modular, dependencias y actualización del resumen | Capturas 26, 52, 31 y 53 (semana 6) |

### Semana 6

| Recomendación | Implementación |
|---|---|
| Manejo de excepciones y control de operaciones simultáneas en el ViewModel | `BaseViewModel.ejecutar()` |
| Mantener el indicador activo durante toda la actualización | Resultado publicado dentro de la operación |
| Conservar la selección de cliente y producto al rotar | `rememberSaveable` en `FormularioPedido` (desde la semana 8, por identificador) |
| Trasladar los cálculos del resumen diario a la capa de datos | Propiedades de `EstadoPizzeria` |
| Pruebas instrumentadas de navegación y formularios | Hoy, 25 pruebas instrumentadas |

### Semana 7

| Recomendación | Implementación |
|---|---|
| Conservar la selección mediante identificadores únicos, no índices | `Cliente` tiene un `id` correlativo asignado por `Registro` (un duplicado conserva el suyo). `FormularioPedido` guarda `clienteIdSeleccionado` y `productoSeleccionado` (el nombre, único en el catálogo) con `rememberSaveable` y los busca con `firstOrNull`. Lo valida `FormularioPedidoTest`, y Clientes muestra el `#id` de cada cliente |
| Incorporar JaCoCo para medir la cobertura | Reportes de `:data`, `:ui` y `:app` (sección Cobertura) |

## Mejoras futuras

- **Arquitectura reactiva con StateFlow** (retroalimentación semana 7): exponer la jornada como `StateFlow` desde los repositorios y observarla con `collectAsStateWithLifecycle`. Así se eliminan las actualizaciones manuales entre ViewModels (`actualizarEstado()`, `generarResumen()` en `onRestart`) y el broadcast interno de refresco. No se aplicó en esta entrega porque implica migrar las tres capas y sus pruebas, que hoy usan `LiveData`.
- **Reporte de cobertura agregado:** combinar en un solo reporte de JaCoCo los datos de las pruebas instrumentadas de `:app` con las clases de `:ui`, para medir también las pantallas Compose.
- **Persistencia local (SQLite o Room):** la jornada vive en memoria. Con persistencia, el Content Provider podría responder a apps externas aunque el sistema haya cerrado la app, sin perder los pedidos de la sesión.
- **App Links verificados (`https://`):** los enlaces con esquema propio (`pizzeriaapp://`) no son tocables en todas las apps. Un enlace web verificado abriría la confirmación directamente desde un correo.

## Evidencias (semana 8)

### Componentes y configuración

`AndroidManifest.xml` con las Activities, el intent filter, el Service, el Content Provider y los permisos:
![](capturas/75_manifest.png)

### Activities principales – Pixel 4 API 37

Pantalla principal (`MainActivity`): logotipo, resumen y botones de navegación:
![](capturas/76_inicio_pixel4.png)

Listado de pedidos (`PedidosActivity`) con título, estado y botones Actualizar, Cancelar y compartir:
![](capturas/77_pedidos_pixel4.png)

Seguimiento de repartidores (`RepartidoresActivity`):
![](capturas/78_repartidores_pixel4.png)

### Service en acción

Pedido despachado: notificación fija del servicio y aviso "en camino":
![](capturas/79_servicio_en_camino_pixel4.png)

Con la app en segundo plano, el servicio entrega el pedido y notifica "llegó":
![](capturas/80_servicio_entregado_segundo_plano_pixel4.png)

### Broadcast Receiver en acción

Al reconectar el Wi-Fi, `ConnectivityReceiver` sincroniza los pedidos:
![](capturas/81_receiver_wifi_pixel4.png)

### Content Provider e intents

Acceso externo al provider sin el permiso `LEER_PEDIDOS` (adb):
![](capturas/82_provider_permiso_denegado.png)

Exportación de pedidos leídos desde el provider (intent implícito `ACTION_SEND`):
![](capturas/83_exportar_pedidos_pixel4.png)

Compartir un pedido con su enlace de confirmación (intent implícito):
![](capturas/84_compartir_pedido_pixel4.png)

Enlace `pizzeriaapp://pedido/1002` abierto por el intent filter (`ConfirmacionPedidoActivity`):
![](capturas/85_confirmacion_enlace_pixel4.png)

### Diseño adaptable

Pixel 4 en horizontal (Inicio en dos columnas):
![](capturas/86_inicio_horizontal_pixel4.png)

Pixel Tablet:
![](capturas/87_inicio_tablet.png)
![](capturas/88_pedidos_tablet.png)

### Pruebas y cobertura

Pruebas unitarias del Model (`:data`, 46 pruebas):
![](capturas/89_pruebas_data.png)

Pruebas de ViewModels e integración (`:ui`, 41 pruebas):
![](capturas/90_pruebas_ui.png)

Pruebas instrumentadas en el AVD (`:app`, 25 pruebas):
![](capturas/91_pruebas_instrumentadas.png)

Cobertura con JaCoCo (`:data`, `:ui` y `:app`):
![](capturas/92_cobertura_data.png)
![](capturas/93_cobertura_ui.png)
![](capturas/94_cobertura_app.png)

### Capturas de semanas anteriores

En [`capturas/Capturas antiguas/`](capturas/Capturas%20antiguas/):

- **Semana 4**: instalación (01–07), proyecto (08–09, 13), AVD (10–11) y ejecución (12, 14–15).
- **Semana 5**: estructura modular y dependencias (16–17), resumen, registros y pedidos (18–23), Logcat (24) y pruebas (25).
- **Semana 6**: animaciones, menú y progreso (26–29, 51–52), recorrido en Pixel 4 (30–42, 53), tablet (43–48) y videos (49–50).
- **Semana 7**: estructura MVVM y código (54–60), vistas conectadas a los ViewModels en Pixel 4 (61–69), tablet (70–71) y pruebas (72–74).
