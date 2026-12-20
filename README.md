# PizzeriaApp

Aplicación Android en Kotlin para la gestión de una pizzería, construida durante el curso **Desarrollo de Aplicaciones Móviles I (PMY2201)** a partir de la app de consola PizzeriaKotlin. Esta versión **2.0** corresponde a la **Evaluación Final Transversal (EFT)** e integra todo lo construido en el semestre con las funcionalidades finales:

- **Autenticación** con cuentas guardadas en **Room**, roles (personal y cliente), bloqueo por intentos fallidos y recuperación de contraseña con código.
- **CRUD completo** de pedidos y clientes: tamaños, extras, tipo y hora de entrega, edición y eliminación con validaciones.
- **Búsqueda, filtros y ordenamiento** en pedidos, clientes, repartidores y productos.
- **Historial de actividades** con línea de tiempo por pedido y por cliente, y el responsable de cada acción.
- **Alertas automáticas** para el personal (entregas próximas, pedidos atrasados o detenidos) y para los clientes (promociones vigentes).
- **Portal del cliente** con seguimiento en vivo de sus pedidos e historial.
- **Arquitectura reactiva con StateFlow**, manejo de errores con reintento y optimización del rendimiento.
- **APK de release firmado** y reducido con R8.

Se mantienen los **componentes fundamentales de Android** de la semana 8 (Activities, Service en primer plano, Content Provider, Broadcast Receivers e intents) y la estructura **modular** con **MVVM**, **SOLID** y **KISS**. La interfaz usa **Jetpack Compose** y **Material 3** y se adapta a teléfono y tablet.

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
| Arquitectura | MVVM · ViewModel + StateFlow · Coroutines |
| Persistencia | Room 2.8.4 (KSP 2.3.4) · SharedPreferences (sesión) |
| Pruebas | JUnit 4 · coroutines-test · Compose UI Test · Espresso-Intents · JaCoCo 0.8.13 |

## Configuración del proyecto

| Parámetro | Valor |
|---|---|
| Plantilla | Empty Activity (Jetpack Compose) |
| Paquete | `cl.duoc.pizzeriaapp` |
| Lenguaje | Kotlin · Kotlin DSL (`build.gradle.kts`) · catálogo de versiones `gradle/libs.versions.toml` |
| Minimum SDK | API 24 (Android 7.0), configuración usada en clases; `java.time` mediante *core library desugaring* |
| Target / Compile SDK | API 37 |
| Versión | `versionCode 2` · `versionName "2.0"` |

## Cuentas de prueba

| Rol | Correo | Contraseña | Entra a |
|---|---|---|---|
| Personal (administrador) | `admin@pizzeria.cl` | `Pizza2026` | Gestión de la pizzería |
| Personal (caja) | `caja@pizzeria.cl` | `Caja2026` | Gestión de la pizzería |
| Cliente | `juan@mail.com` | `Cliente2026` | Portal del cliente |
| Cliente | `ana.soto@mail.cl` | `Cliente2026` | Portal del cliente |
| Cliente | `pedro@correo.cl` | `Cliente2026` | Portal del cliente |

Las cuentas se crean en la base de datos Room la primera vez que se abre la app. Las contraseñas se guardan cifradas, nunca en texto plano.

## Funcionalidades de la EFT

### 1. Autenticación y roles

| Elemento | Implementación |
|---|---|
| Inicio de sesión | `LoginActivity` (LAUNCHER) con `LoginScreen` y `AuthViewModel`; validación en tiempo real de correo y contraseña |
| Persistencia de cuentas | **Room**: `UsuarioEntity`, `UsuarioDao` y `PizzeriaDatabase` (`app/persistencia/`), detrás de la interfaz `AuthRepository` del módulo `:data` |
| Contraseñas | SHA-256 con sal aleatoria por usuario e iterado 10.000 veces (`SeguridadContrasena`) |
| Bloqueo | Tras 3 intentos fallidos, la cuenta queda bloqueada 30 segundos con cuenta regresiva en pantalla |
| Recuperación | "¿Olvidaste tu contraseña?" genera un código de 6 dígitos válido por 10 minutos y lo envía como notificación (`EnviadorCodigo` → `EnviadorCodigoNotificacion`); con el código se define una contraseña nueva |
| Sesión | `AlmacenSesion` (SharedPreferences) mantiene la sesión abierta al cerrar la app; **Cerrar sesión** desde el menú ⋮ o el portal |
| Roles | `PERSONAL` entra a la gestión (Inicio, Pedidos, Clientes, Repartidores, Productos); `CLIENTE` entra a `ClienteActivity` (portal). `PizzeriaActivity` impide abrir pantallas del personal sin sesión o con otro rol |

**Decisión de diseño:** Room se usa solo para las cuentas de usuario. La jornada (pedidos, clientes, historial) sigue en memoria, como en las semanas anteriores, para no migrar todo el modelo y sus pruebas. El módulo `:data` es Kotlin puro y solo conoce la interfaz `AuthRepository`; la implementación con Room vive en `:app` (inversión de dependencias).

### 2. Gestión de pedidos y clientes (CRUD)

| Operación | Pedidos | Clientes |
|---|---|---|
| **Crear** | Formulario con cliente, producto, **tamaño** (Personal, Mediana, Familiar), **extras**, cantidad, **tipo de entrega** (despacho o retiro), hora programada y notas | Formulario con nombre, correo, dirección y preferencias |
| **Leer** | Listado con detalle de productos, total, estado, entrega y promoción aplicada | Listado de clientes y repartidores con su `#id` |
| **Actualizar** | Avanzar estado (Marcar listo, Despachar, Marcar entregado) y **editar entrega** (tipo, hora y notas) mientras el pedido no haya salido | **Editar** datos del cliente (el correo identifica la cuenta y no cambia) |
| **Eliminar** | Solo pedidos cancelados o rechazados, con diálogo de confirmación | Con confirmación; se impide si el cliente tiene pedidos activos |

| Tamaño | Precio | Ingredientes |
|---|---|---|
| Personal | 75 % del precio base | ×1 |
| Mediana | 100 % | ×1 |
| Familiar | 150 % | ×2 |

Cada operación devuelve un `ResultadoOperacion` con el mensaje para el usuario. Las validaciones están en el modelo (`Pedido.puedeEditarseEntrega`, `puedeEliminarse`, `Jornada.eliminarCliente`), no en la pantalla.

### 3. Búsqueda, filtros y ordenamiento

| Pantalla | Búsqueda | Filtros | Orden |
|---|---|---|---|
| Pedidos | Cliente, número o producto | Estado; en "Más filtros": tipo de entrega, repartidor y rango de fecha (hoy, 7, 30 o 90 días) | N° de pedido, más recientes, mayor o menor total, cliente (A-Z) |
| Clientes y repartidores | Nombre o correo | Tipo de usuario (clientes o repartidores) | Orden de registro, nombre (A-Z o Z-A) |
| Productos | Nombre | Categoría, solo promocionables | Orden del menú, menor o mayor precio, nombre (A-Z) |

Los filtros son **funciones puras** en `FiltrosListado.kt` (fáciles de probar), su estado vive en `MainViewModel` y `ConsultaViewModel`, y se muestran con los componentes reutilizables `BarraBusqueda`, `FilaChipsFiltro`, `ResumenFiltro` y `SinResultados`.

### 4. Historial y seguimiento

- `RegistroActividades` (en `Jornada`) guarda cada evento: pedido creado, cambio de estado, repartidor asignado, entrega editada, pedido eliminado y cliente registrado, actualizado o eliminado.
- Cada `EventoActividad` registra **qué pasó, cuándo y quién lo hizo**: el responsable se toma de la sesión iniciada.
- Inicio muestra la **actividad reciente**; cada pedido abre su **línea de tiempo** (`LineaTiempo`, coloreada por estado); cada cliente abre su **historial** (`HistorialClienteDialogo`) con sus pedidos y eventos.

### 5. Alertas y notificaciones automáticas

`MonitorAlertas` corre en el *scope* de la aplicación: revisa la jornada cada 30 segundos y también cuando cambia el `StateFlow`. Las reglas están en `EvaluadorAlertas` (lógica pura del módulo `:data`) y `ControlAlertas` evita repetir una alerta ya enviada.

| Alerta | Condición | Canal | Destinatario |
|---|---|---|---|
| Entrega programada próxima | Faltan 15 minutos o menos para la hora programada | `alertas_personal` | Personal |
| Pedido atrasado | Pasó la hora programada y el pedido sigue en el local (en preparación o listo) | `alertas_personal` | Personal |
| Pedido detenido | El pedido lleva 2 minutos o más sin cambiar de estado (en preparación o listo) | `alertas_personal` | Personal |
| Promoción vigente | Hay una promoción activa en el calendario | `promociones` | Clientes |

Se mantienen las notificaciones de entrega de `EntregaService`: "en camino", **"por llegar"** (5 segundos antes del final) y "entregado".

### 6. Portal del cliente y promociones

| Elemento | Implementación |
|---|---|
| Portal | `ClienteActivity` + `PortalClienteScreen` + `PortalClienteViewModel`: pedidos en curso con barra de progreso por etapa, historial de pedidos finalizados y banner de la promoción vigente |
| Seguimiento en vivo | El portal observa el mismo `StateFlow` que la gestión: cuando el personal avanza un pedido, el cliente lo ve sin recargar |
| Calendario de promociones | `PeriodoPromocion`: **Promo Noviembre** (15 %, 1–30 de noviembre de 2026) y **Promo Navidad** (20 %, 1–31 de diciembre de 2026) |
| Aplicación del descuento | El pedido guarda la promoción vigente al crearse; los productos con `@Promocionable` muestran "★ Aplica Promo Navidad (-20%)" |

### 7. Manejo de errores

| Situación | Respuesta |
|---|---|
| Falla la carga de la jornada | Pantalla `ErrorCarga` con botón **Reintentar** (`MainViewModel.cargarDatos()`) |
| Falla una operación | `BaseViewModel.ejecutar(..., alFallar)` publica el error, apaga el indicador de carga y la app sigue usable |
| No hay app para un intent implícito | Se captura `ActivityNotFoundException` y se avisa con un Snackbar |
| Enlace `pizzeriaapp://pedido/{id}` inválido o inexistente | `CompartirPedido.idDesdeEnlace` exige un id positivo; la confirmación informa que el pedido no existe |
| `EntregaService` | `try` / `catch (CancellationException)` que se relanza / `catch (Exception)` con `Log.e` / `finally` que detiene el servicio (retroalimentación semana 8) |
| Receivers y provider | `ConnectivityReceiver` captura `SecurityException`; `PedidosProvider` valida el contexto y las URI |
| Formularios | Los errores aparecen después de tocar el campo y una ayuda indica qué falta para crear el pedido |

### 8. Optimización y APK de release

| Mejora | Detalle |
|---|---|
| Cálculos una sola vez | `EstadoPizzeria` agrupa el historial por pedido y por cliente con `by lazy` |
| Recomposición | Archivo `compose_estabilidad.conf` (modelos y tipos `java.time` estables) y `contentType` en las listas |
| Tiempos de espera | Demoras simuladas más cortas (carga 1 s, operaciones 0,3–0,6 s) |
| R8 | `isMinifyEnabled` + `isShrinkResources` con `proguard-android-optimize.txt`; `app/proguard-rules.pro` conserva el código propio porque `@Promocionable` se lee por reflection. APK final de ~1,7 MB |
| Firma | `signingConfigs.entrega` lee la llave desde `keystore.properties` (fuera de git); plantilla en `keystore.properties.ejemplo` |

## Arquitectura reactiva con StateFlow

`FuenteDatosPizzeria` publica un `StateFlow<EstadoPizzeria?>` después de cada operación. `ResumenRepository` lo expone, los ViewModels lo transforman y las pantallas lo observan con `collectAsState`. Ya no hay actualizaciones manuales entre ViewModels ni recargas en `onRestart`: un cambio hecho en cualquier pantalla, en `EntregaService` o en el monitor de alertas se ve de inmediato en todas.

```
FuenteDatosPizzeria ── StateFlow<EstadoPizzeria?> ──► ResumenRepository.estado
        ▲                                                   │
        │ ejecutar { … } (Mutex)                            ├──► MainViewModel ──► Inicio · Pedidos · Clientes · Repartidores
        │                                                   ├──► PortalClienteViewModel ──► Portal del cliente
 RegistroViewModel · EntregaService · Provider              └──► MonitorAlertas ──► notificaciones
```

## Componentes de Android

Todos se declaran en `app/src/main/AndroidManifest.xml`. Siguiendo la retroalimentación de la semana 8, el paquete `componentes/` se divide por tipo.

### Activities

Todas las pantallas de gestión extienden `PizzeriaActivity`, que crea los ViewModels con la Factory, verifica la sesión y el rol, registra los receivers y resuelve la navegación.

| Activity | Pantalla | `exported` | Función |
|---|---|---|---|
| `LoginActivity` | Inicio de sesión | `true` (LAUNCHER) | Login, bloqueo y recuperación; redirige según el rol |
| `ClienteActivity` | Portal del cliente | `false` | Pedidos en curso, historial y promoción del cliente |
| `MainActivity` | Inicio | `false` | Logotipo, resumen de la jornada, actividad reciente y navegación |
| `PedidosActivity` | Pedidos | `false` | Formulario, listado con filtros, acciones, línea de tiempo y exportación |
| `ClientesActivity` | Clientes | `false` | Registro, edición, eliminación e historial de clientes; repartidores |
| `RepartidoresActivity` | Repartidores | `false` | Disponibilidad, distancia y pedido que lleva cada repartidor |
| `ProductosActivity` | Productos | `false` | Menú por categoría, filtros y productos promocionables |
| `ConfirmacionPedidoActivity` | Confirmación | `true` | Detalle de un pedido abierto desde `pizzeriaapp://pedido/{id}` |

### Service, Content Provider, Receivers e intents

| Componente | Paquete | Función |
|---|---|---|
| `EntregaService` | `componentes/services` | Service en primer plano (`dataSync`): simula el reparto de 15 s, notifica "en camino", "por llegar" y "entregado", y marca el pedido como entregado |
| `PedidosProvider` | `componentes/providers` | Content Provider de solo lectura (`content://cl.duoc.pizzeriaapp.provider/pedidos`), protegido con el permiso `signature` `LEER_PEDIDOS`; lo usa el botón **Exportar** |
| `ConnectivityReceiver` | `componentes/receivers` | Al conectarse a Wi-Fi sincroniza la jornada |
| `PedidoActualizadoReceiver` | `componentes/receivers` | Aviso interno cuando el servicio entrega un pedido |
| `NotificacionesPedido`, `MonitorAlertas`, `EnviadorCodigoNotificacion` | `componentes/notifications` | Canales y notificaciones de entregas, alertas y códigos de recuperación |
| `CompartirPedido` | `componentes/intents` | Intents implícitos `ACTION_SEND` y lectura del enlace de confirmación |

| Tipo de intent | Uso |
|---|---|
| Explícito | Navegación entre Activities, redirección por rol e inicio de `EntregaService` |
| Implícito | Compartir un pedido con su enlace y exportar los pedidos en CSV (`ACTION_SEND` + `createChooser`) |
| Intent filter | `VIEW` + `BROWSABLE`, `scheme="pizzeriaapp"`, `host="pedido"` en `ConfirmacionPedidoActivity` |

### Permisos

| Permiso | Uso |
|---|---|
| `POST_NOTIFICATIONS` | Notificaciones de entrega, alertas, promociones y códigos (se pide en Android 13+) |
| `FOREGROUND_SERVICE` · `FOREGROUND_SERVICE_DATA_SYNC` | `EntregaService` en primer plano |
| `ACCESS_NETWORK_STATE` · `ACCESS_WIFI_STATE` | `ConnectivityReceiver` |
| `cl.duoc.pizzeriaapp.permission.LEER_PEDIDOS` (`signature`) | Protege la lectura de `PedidosProvider` |

## Arquitectura MVVM

```
┌────────────────── APP (módulo :app) ─────────────────────────────────────────────────────────┐
│  Activities · componentes/ (services, providers, receivers, notifications, intents) ·        │
│  persistencia/ (Room y sesión) · AppContainer (inyección manual)                             │
└───────────────────────────────┬──────────────────────────────────────────────────────────────┘
                                │ crea ViewModels (Factory) y entrega callbacks
┌──────────────────── VIEW (módulo :ui, Jetpack Compose) ──────────────────────────────────────┐
│  LoginScreen · PortalClienteScreen · PizzeriaRoute ─► Inicio · Pedidos · Clientes ·          │
│  Repartidores · Productos · Confirmación   components/ (formularios, tarjetas, comunes, …)   │
└───────────────▲──────────────────────────────────────────────────────┬───────────────────────┘
                │ StateFlow (collectAsState)                           │ acciones
┌───────────────┴──────────────── VIEWMODEL (módulo :ui) ──────────────▼───────────────────────┐
│  AuthViewModel · MainViewModel · RegistroViewModel · ConsultaViewModel ·                     │
│  PortalClienteViewModel ── BaseViewModel: carga, mensajes, errores y simultaneidad           │
└───────────────▲──────────────────────────────────────────────────────┬───────────────────────┘
                │ StateFlow / resultados (suspend)                     │ interfaces
┌───────────────┴──────────────────── MODEL (módulo :data) ────────────▼───────────────────────┐
│  Repositorios (interfaces + Impl) · FuenteDatosPizzeria (StateFlow + Mutex) · EstadoPizzeria │
│  model/ · service/ (Registro, GestionPedidos, RegistroActividades, EvaluadorAlertas) ·       │
│  seguridad/ (contraseñas y códigos)                                                          │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
```

| Pantalla | ViewModel | Repositorios |
|---|---|---|
| Login | `AuthViewModel` | `AuthRepository` (Room) |
| Portal del cliente | `PortalClienteViewModel` | `ResumenRepository` |
| Inicio | `MainViewModel` | `ResumenRepository` |
| Pedidos | `RegistroViewModel` · `MainViewModel` | `PedidoRepository` · `ResumenRepository` |
| Clientes | `RegistroViewModel` · `MainViewModel` | `ClienteRepository` · `ResumenRepository` |
| Repartidores · Confirmación | `MainViewModel` | `ResumenRepository` |
| Productos | `ConsultaViewModel` | `ProductoRepository` |

## Principios SOLID y KISS aplicados

| Principio | Aplicación en el proyecto |
|---|---|
| **S** – Responsabilidad única | Una Activity por funcionalidad; `EvaluadorAlertas` decide y `MonitorAlertas` notifica; `RegistroActividades` solo guarda eventos; un repositorio por entidad |
| **O** – Abierto/cerrado | Una regla de alerta o una promoción nueva se agrega sin tocar a quienes las usan; una Activity nueva extiende `PizzeriaActivity` |
| **L** – Sustitución de Liskov | Los repositorios falsos de las pruebas reemplazan a los reales, incluido `AuthRepository` |
| **I** – Segregación de interfaces | Cinco interfaces de repositorio pequeñas; `EnviadorCodigo` con un solo método |
| **D** – Inversión de dependencias | `:data` define `AuthRepository` y `EnviadorCodigo`; Room y las notificaciones se implementan en `:app` |
| **KISS** | Inyección manual con `AppContainer`; Room solo para cuentas; filtros como funciones puras; monitor con corrutinas en vez de WorkManager |
| **DRY** | `PizzeriaActivity` concentra sesión, ViewModels, receivers y navegación; `BaseViewModel.ejecutar()` concentra carga y errores; componentes de UI reutilizables |

## Estructura modular

```
PizzeriaApp/
├── app/      Módulo principal (Android Application)
│   ├── LoginActivity · ClienteActivity · PizzeriaActivity (base) · MainActivity · PedidosActivity ·
│   │   ClientesActivity · RepartidoresActivity · ProductosActivity · ConfirmacionPedidoActivity
│   ├── componentes/
│   │   ├── services/            EntregaService
│   │   ├── providers/           PedidosProvider, PedidosContract, ExportadorPedidos
│   │   ├── receivers/           ConnectivityReceiver, PedidoActualizadoReceiver
│   │   ├── notifications/       NotificacionesPedido, MonitorAlertas, EnviadorCodigoNotificacion, PermisoNotificaciones
│   │   └── intents/             CompartirPedido
│   ├── persistencia/            UsuarioEntity, UsuarioDao, PizzeriaDatabase, AuthRepositoryImpl, AlmacenSesion
│   ├── PizzeriaApplication · AppContainer
│   └── proguard-rules.pro
├── ui/       Módulo de UI (Android Library) – View y ViewModel
│   ├── viewmodel/               BaseViewModel, Auth, Main, Registro, Consulta, PortalCliente, FiltrosListado, Factory
│   ├── screens/                 Login, PortalCliente, PizzeriaRoute, Inicio, Pedidos, Clientes, Repartidores,
│   │                            Productos, ConfirmacionPedido
│   ├── components/
│   │   ├── formularios/         FormularioPedido, FormularioCliente, FormularioEntrega, CamposEntrega
│   │   ├── tarjetas/            ResumenCard, LineaTiempo, HistorialCliente, BannerPromocion
│   │   ├── comunes/             MenuPrincipal, BarraBusqueda, ControlesFiltro, Selector, DialogoConfirmacion…
│   │   ├── progreso/            IndicadorCarga, ErrorCarga
│   │   └── animaciones/         FadeVisible
│   ├── navigation/ · theme/
├── data/     Módulo de datos (Kotlin Library) – Model
│   ├── data/ · data/repository/ · model/ · service/ · seguridad/ · app/ · annotations/
├── utils/    Módulo de utilidades (Kotlin Library): validaciones, moneda, fecha y hora
├── compose_estabilidad.conf     Clases estables para el compilador de Compose
└── keystore.properties.ejemplo  Plantilla de la firma del APK (keystore.properties no se sube)
```

```
app ──► ui ──► data ──► utils
 └──► data, utils
```

## Ejecución

1. Abrir el proyecto en Android Studio y esperar el **Gradle sync**.
2. Iniciar el AVD **Pixel 4 API 37** o **Pixel Tablet API 37** desde **Tools > Device Manager**.
3. Presionar **Run 'app'** (`Shift + F10`), **aceptar el permiso de notificaciones** e iniciar sesión con una de las [cuentas de prueba](#cuentas-de-prueba).

### APK de release

El APK firmado se entrega junto al código. Para instalarlo:

```powershell
Set-Alias adb "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
adb uninstall cl.duoc.pizzeriaapp
adb install app-release.apk
```

El `uninstall` es necesario si antes se instaló la versión de debug, porque está firmada con otra llave.

Para generarlo de nuevo se necesita una llave propia:

1. Crear la llave en **Build > Generate Signed App Bundle or APK > APK > Create new** (fuera de la carpeta del proyecto).
2. Copiar `keystore.properties.ejemplo` como `keystore.properties` y completar la ruta, el alias y las contraseñas.
3. Ejecutar `.\gradlew :app:assembleRelease`. El APK queda en `app/build/outputs/apk/release/app-release.apk`.

`keystore.properties`, `*.jks` y `*.keystore` están en `.gitignore`: las contraseñas nunca llegan al repositorio.

### Pruebas manuales

| Prueba | Comando o acción |
|---|---|
| Bloqueo de cuenta | Ingresar 3 veces una contraseña incorrecta |
| Recuperación | "¿Olvidaste tu contraseña?" → código en la notificación → contraseña nueva |
| Service | Pedidos → crear pedido con despacho → **Marcar listo** → **Despachar** → Home y esperar 15 s |
| Alerta de pedido detenido | Crear un pedido y dejarlo 2 minutos sin avanzar |
| Seguimiento del cliente | Avanzar un pedido de `ana.soto@mail.cl` y revisar su portal |
| Broadcast Receiver (Wi-Fi) | `adb shell svc wifi disable` y luego `adb shell svc wifi enable` con la app abierta |
| Content Provider | `adb shell content query --uri content://cl.duoc.pizzeriaapp.provider/pedidos` → `SecurityException` |
| Intent filter | `adb shell am start -a android.intent.action.VIEW -d "pizzeriaapp://pedido/1002"` |

## Pruebas

**238 pruebas automatizadas.**

| Tipo | Módulo | Pruebas | Comando |
|---|---|---|---|
| Unitarias del Model | `:data` | 101 | `.\gradlew :data:test` |
| Unitarias de ViewModels, filtros e integración | `:ui` | 90 | `.\gradlew :ui:testDebugUnitTest` |
| Instrumentadas en el AVD | `:app` | 46 | `.\gradlew :app:connectedDebugAndroidTest` |
| Unitaria de plantilla | `:app` | 1 | `.\gradlew :app:testDebugUnitTest` |

### Pruebas nuevas de la EFT

| Clase | Módulo | Qué valida |
|---|---|---|
| `SeguridadContrasenaTest` | data | Hash con sal, verificación, contraseñas distintas y códigos de 6 dígitos |
| `ItemPedidoTest` · `PedidoEntregaTest` · `FormatoHoraTest` | data | Precios por tamaño y extras, edición de la entrega, eliminación permitida y formato de horas |
| `HistorialTest` | data | Eventos registrados con su responsable; historial por pedido y por cliente |
| `EvaluadorAlertasTest` | data | Cada regla de alerta, sus límites de tiempo y que no se repitan |
| `RegistroTest` · `RepositoriosTest` (ampliadas) | data | Actualizar y eliminar clientes; eliminar pedidos; cliente con pedidos activos |
| `AuthViewModelTest` | ui | Login por rol, errores, bloqueo, recuperación y restablecimiento |
| `RegistroCrudViewModelTest` | ui | Crear con tamaño y extras, editar entrega y eliminar pedidos y clientes |
| `FiltrosListadoTest` | ui | Búsqueda, cada filtro, combinaciones y ordenamientos |
| `PortalClienteTest` | ui | Pedidos del cliente, progreso por etapa y error de carga |
| `MainViewModelTest` (ampliada) | ui | Error de carga con reintento y reacción al `StateFlow` |
| `LoginUiTest` | app | Login de personal y de cliente, errores y redirección |
| `CrudUiTest` · `FiltrosUiTest` · `HistorialUiTest` | app | CRUD, filtros e historial en pantalla |
| `PortalClienteUiTest` | app | Portal con pedidos en curso e historial |
| `ErroresUiTest` · `ErrorCargaTest` | app | Formularios que guían al usuario y pantalla de error con reintento |

Las pruebas instrumentadas usan `PizzeriaTestRunner`, que abre una sesión de administrador antes de cada corrida para entrar directo a la gestión.

### Cobertura consolidada (JaCoCo)

La tarea `reporteCobertura` del `build.gradle.kts` raíz junta en **un solo reporte** las pruebas unitarias de `:data` y `:ui` y las instrumentadas de `:app`, sobre las clases de los cuatro módulos (retroalimentación semana 8).

```powershell
.\gradlew :data:test :ui:testDebugUnitTest :app:connectedDebugAndroidTest reporteCobertura
```

Reporte: `build/reports/jacoco/reporteCobertura/html/index.html`

| Métrica | Cobertura |
|---|---|
| Instrucciones | **86 %** (37.502 de 43.474) |
| Ramas | **66 %** (2.284 de 3.434) |
| Líneas | 90 % (3.321 de 3.693) |
| Métodos | 86 % (1.083 de 1.259) |
| Clases | 96 % (192 de 200) |

Las pantallas Compose de `:ui` ahora sí suman en la cobertura, porque el reporte consolidado incluye las pruebas instrumentadas que las recorren.

### Pruebas funcionales en el emulador (APK de release)

| Escenario | Resultado esperado | Pixel 4 | Tablet |
|---|---|---|---|
| Login de personal y de cliente | Cada rol entra a su pantalla; la sesión se mantiene al reabrir | ✅ | ✅ |
| 3 contraseñas incorrectas | Bloqueo de 30 s con cuenta regresiva | ✅ | ✅ |
| Recuperar contraseña | Notificación con el código y cambio de contraseña | ✅ | ✅ |
| Crear pedido Familiar con extra | Precio con tamaño, extra y Promo Navidad | ✅ | ✅ |
| Editar entrega y eliminar pedido cancelado | Cambios guardados y confirmación antes de eliminar | ✅ | ✅ |
| Editar cliente / eliminar cliente con pedidos | Datos actualizados / eliminación bloqueada con aviso | ✅ | ✅ |
| Buscar y filtrar | El listado y el resumen del filtro cambian al instante | ✅ | ✅ |
| Línea de tiempo e historial | Eventos con hora y responsable | ✅ | ✅ |
| Despachar con la app en segundo plano | Notificaciones "en camino", "por llegar" y "entregado" | ✅ | ✅ |
| Pedido detenido 2 minutos | Alerta para el personal | ✅ | ✅ |
| Portal del cliente | El avance hecho por el personal aparece sin recargar | ✅ | ✅ |
| Enlace a un pedido inexistente | Aviso de que el pedido no existe | ✅ | ✅ |
| Rotar con formularios abiertos | Se conservan los datos ingresados | ✅ | ✅ |

## Mejoras aplicadas desde la retroalimentación

### Semanas 4 a 7

| Semana | Recomendación | Implementación |
|---|---|---|
| 4 | Formularios, pruebas unitarias y ViewModel | `FormularioCliente`, `FormularioPedido`, pruebas en `data/src/test` y ViewModels MVVM |
| 5 | Estados visuales en el módulo UI y actividad principal como punto de entrada | `PizzeriaRoute` gestiona Scaffold y Snackbar; las Activities solo declaran su pantalla |
| 6 | Excepciones y simultaneidad en el ViewModel; selección al rotar; cálculos en la capa de datos | `BaseViewModel.ejecutar()`, `rememberSaveable`, propiedades de `EstadoPizzeria` |
| 7 | Selección por identificador; JaCoCo; StateFlow | Selección por `id`; reportes de cobertura; StateFlow aplicado en la EFT (ver abajo) |

### Semana 8

| Recomendación | Implementación |
|---|---|
| Arquitectura reactiva con StateFlow, sin actualizaciones manuales entre ViewModels | `FuenteDatosPizzeria` publica un `StateFlow`; se eliminaron `actualizarEstado()`, las recargas en `onRestart` y la dependencia de LiveData |
| Reportes de JaCoCo consolidados | Tarea raíz `reporteCobertura` con los cuatro módulos (86 % de instrucciones) |
| Manejo explícito de excepciones en `EntregaService` | `catch (CancellationException)` que se relanza, `catch (Exception)` con `Log.e` y `finally` |
| Dividir `componentes` en subpaquetes, y lo mismo para la UI | `componentes/{services, providers, receivers, notifications, intents}` y `components/{formularios, tarjetas, comunes, progreso, animaciones}` |

## Mejoras futuras

- **Persistencia completa de la jornada en Room:** hoy Room guarda solo las cuentas. Llevar pedidos, clientes e historial a la base permitiría conservarlos al cerrar la app y que el Content Provider responda aunque la app no esté abierta.
- **Backend y sincronización:** una API remota permitiría que varios dispositivos del personal y los clientes compartan la misma jornada en tiempo real.
- **Notificaciones push (FCM):** las alertas dependen hoy de que el proceso de la app esté activo; con push llegarían siempre.
- **App Links verificados (`https://`):** los enlaces con esquema propio no son tocables en todas las apps; un enlace web verificado abriría la confirmación desde un correo.

## Evidencias (EFT)

### Estructura y código

Paquetes de `componentes/` y `components/` divididos por tipo (retroalimentación semana 8):
![](capturas/95_estructura_paquetes.png)

`FuenteDatosPizzeria` con el `StateFlow` de la jornada:
![](capturas/96_codigo_stateflow.png)

Manejo de excepciones en `EntregaService`:
![](capturas/97_codigo_entrega_service.png)

Room: entidad, DAO y base de datos de las cuentas:
![](capturas/98_codigo_room.png)

### Autenticación – Pixel 4 API 37

Inicio de sesión:
![](capturas/99_login_pixel4.png)

Cuenta bloqueada tras 3 intentos fallidos:
![](capturas/100_login_bloqueo_pixel4.png)

Código de recuperación recibido como notificación:
![](capturas/101_codigo_recuperacion_pixel4.png)

Definir una contraseña nueva con el código:
![](capturas/102_restablecer_contrasena_pixel4.png)

### Gestión de pedidos y clientes (CRUD)

Formulario de pedido con tamaño, extras y tipo de entrega:
![](capturas/103_formulario_pedido_pixel4.png)

Edición de la entrega de un pedido:
![](capturas/104_editar_entrega_pixel4.png)

Confirmación antes de eliminar un pedido cancelado:
![](capturas/105_eliminar_pedido_pixel4.png)

Edición de un cliente:
![](capturas/106_editar_cliente_pixel4.png)

Eliminación bloqueada de un cliente con pedidos activos:
![](capturas/107_eliminar_cliente_bloqueado_pixel4.png)

### Búsqueda y filtros

Búsqueda y filtros por estado en Pedidos:
![](capturas/108_filtros_pedidos_pixel4.png)

Panel "Más filtros" (tipo de entrega, repartidor y fecha):
![](capturas/109_mas_filtros_pixel4.png)

Filtros de clientes y repartidores:
![](capturas/110_filtros_clientes_pixel4.png)

Productos por categoría y promocionables:
![](capturas/111_filtros_productos_pixel4.png)

### Historial y seguimiento

Actividad reciente en Inicio:
![](capturas/112_actividad_reciente_pixel4.png)

Línea de tiempo de un pedido con el responsable de cada evento:
![](capturas/113_linea_tiempo_pedido_pixel4.png)

Historial de un cliente:
![](capturas/114_historial_cliente_pixel4.png)

### Alertas y notificaciones automáticas

Alerta de entrega programada próxima:
![](capturas/115_alerta_entrega_proxima_pixel4.png)

Alerta de pedido detenido:
![](capturas/116_alerta_pedido_detenido_pixel4.png)

Notificaciones de entrega "en camino" y "por llegar" de `EntregaService`:
![](capturas/117_servicio_por_llegar_pixel4.png)

### Portal del cliente y promociones

Portal del cliente con pedidos en curso y Promo Navidad:
![](capturas/118_portal_cliente_pixel4.png)

Seguimiento en vivo después de que el personal avanza el pedido:
![](capturas/119_seguimiento_cliente_pixel4.png)

Notificación de promoción vigente para el cliente:
![](capturas/120_notificacion_promocion_pixel4.png)

### Manejo de errores

Formularios que guían al usuario:
![](capturas/121_validacion_formularios_pixel4.png)

Enlace a un pedido inexistente:
![](capturas/122_enlace_invalido_pixel4.png)

### Diseño adaptable – Pixel Tablet API 37

![](capturas/123_inicio_tablet.png)
![](capturas/124_pedidos_tablet.png)
![](capturas/125_portal_cliente_tablet.png)

### Pruebas y cobertura

Pruebas unitarias del Model (`:data`, 101 pruebas):
![](capturas/126_pruebas_data.png)

Pruebas de ViewModels, filtros e integración (`:ui`, 90 pruebas):
![](capturas/127_pruebas_ui.png)

Pruebas instrumentadas en el AVD (`:app`, 46 pruebas):
![](capturas/128_pruebas_instrumentadas.png)

Reporte consolidado de JaCoCo:
![](capturas/129_cobertura_consolidada.png)

### APK de release

Generación del APK firmado (`assembleRelease`):
![](capturas/130_apk_release.png)

Instalación del APK de release en el emulador:
![](capturas/131_apk_instalado.png)

### Capturas de semanas anteriores

En [`capturas/Capturas antiguas/`](capturas/Capturas%20antiguas/):

- **Semana 4**: instalación (01–07), proyecto (08–09, 13), AVD (10–11) y ejecución (12, 14–15).
- **Semana 5**: estructura modular y dependencias (16–17), resumen, registros y pedidos (18–23), Logcat (24) y pruebas (25).
- **Semana 6**: animaciones, menú y progreso (26–29, 51–52), recorrido en Pixel 4 (30–42, 53), tablet (43–48) y videos (49–50).
- **Semana 7**: estructura MVVM y código (54–60), vistas conectadas a los ViewModels en Pixel 4 (61–69), tablet (70–71) y pruebas (72–74).
- **Semana 8**: manifest (75), Activities (76–78), Service (79–80), Receiver (81), Provider e intents (82–85), diseño adaptable (86–88), pruebas y cobertura (89–94).
