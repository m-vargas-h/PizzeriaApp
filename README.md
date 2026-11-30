# PizzeriaApp

Aplicación Android en Kotlin que integra la lógica de la pizzería desarrollada en semanas anteriores (PizzeriaKotlin, app de consola) en un proyecto **modular gestionado con Gradle**. La app se organiza en cuatro pantallas (Inicio, Clientes, Productos y Pedidos) a las que se accede desde un **menú desplegable** en la barra superior. Incorpora **animaciones Fade In/Out** con `AnimatedVisibility` al iniciar y al navegar, y **notificaciones de progreso** con mensajes personalizados mientras se cargan o procesan datos del módulo `:data`.

## Entorno

| Componente | Versión |
|---|---|
| Android Studio | Rabbit 2 \| 2026.2.2 Patch 1 (Build AI-262.10968.63.2622.16840690) |
| Android SDK | `C:\Users\Miguel\AppData\Local\Android\Sdk` |
| SDK Platform | Android 17.0 (API 37) |
| SDK Tools | Android Emulator 37.2.13 · Platform-Tools 37.0.1 · Emulator hypervisor driver 2.2.0 |
| AVD | Pixel 4 · API 37 · Portrait (teléfono) · Pixel Tablet · API 37 · Landscape (tablet) |
| Kotlin / AGP | Kotlin 2.2.10 · Android Gradle Plugin 9.5.1 |
| UI | Jetpack Compose (BOM 2026.02.01) · Material 3 |

## Configuración del proyecto

| Parámetro | Valor |
|---|---|
| Plantilla | Empty Activity (Jetpack Compose) |
| Paquete | `cl.duoc.pizzeriaapp` |
| Lenguaje | Kotlin · Kotlin DSL (`build.gradle.kts`) · catálogo de versiones `gradle/libs.versions.toml` |
| Minimum SDK | API 24 (Android 7.0), configuración usada en clases |
| Target / Compile SDK | API 37 |

## Estructura modular

```
PizzeriaApp/
├── app/      Módulo principal (Android Application)
│   └── MainActivity.kt          Punto de entrada: crea el ViewModel y delega la interfaz a PizzeriaRoute
├── ui/       Módulo de UI (Android Library)
│   ├── navigation/              Pantalla: enum con título, descripción e ícono de cada pantalla
│   ├── screens/                 PizzeriaRoute (observa el ViewModel: Scaffold, Snackbar y navegación),
│   │                            PizzeriaScreen (contenedor con animaciones y progreso), InicioScreen,
│   │                            ClientesScreen, ProductosScreen, PedidosScreen
│   ├── components/              MenuPrincipal (TopAppBar + DropdownMenu), IndicadorCarga, TituloSeccion,
│   │                            Greeting, ResumenCard, FormularioCliente, FormularioPedido
│   ├── viewmodel/               PizzeriaViewModel: estado, mensajes y estado de carga expuestos con LiveData
│   └── theme/                   Tema Material 3
├── data/     Módulo de datos (Kotlin Library)
│   ├── model/                   Cliente, Producto (Pizza, Bebida, Combo...), Pedido, ItemPedido, Repartidor...
│   ├── service/                 Inventario, Registro, GestionPedidos, Despacho, Notificaciones
│   ├── data/                    Datos iniciales, EstadoPizzeria y PizzeriaRepositorio (suspend + coroutines)
│   ├── app/                     Jornada: estado del día (inventario, menú, repartidores, pedidos)
│   └── annotations/             @Promocionable e Inspector (lectura por reflection)
└── utils/    Módulo de utilidades (Kotlin Library)
    └── utils/                   Validaciones (Regex), formato de moneda y fecha
```

**Dependencias entre módulos** (`settings.gradle.kts` declara `:app`, `:data`, `:ui` y `:utils`):

```
app ──► ui ──► data ──► utils
 │       └──────────────► utils
 └──► data, utils
```

- `:utils` no depende de ningún otro módulo ni del dominio: se puede reutilizar tal cual.
- `:data` es Kotlin puro (sin Android): contiene la lógica de negocio y puede probarse con pruebas unitarias en la JVM.
- `:ui` expone `:data`, ViewModel y LiveData como `api`, porque sus clases públicas usan esos tipos.
- `Inspector.kt` se movió de `utils` a `data/annotations`: conoce `Producto` y `@Promocionable`, y dejarlo en `:utils` habría creado una dependencia circular.

## Configuración de Gradle

| Archivo | Contenido relevante |
|---|---|
| `settings.gradle.kts` | `include(":app")`, `include(":data")`, `include(":ui")`, `include(":utils")` |
| `build.gradle.kts` (raíz) | Plugins `android.application`, `android.library`, `kotlin.compose` y `jetbrains.kotlin.jvm` (`apply false`) |
| `gradle/libs.versions.toml` | Versiones centralizadas; el plugin Kotlin JVM usa la misma versión `kotlin` que el plugin de Compose |
| `app/build.gradle.kts` | `project(":ui")`, `project(":data")`, `project(":utils")`, Compose, `activity-compose` (`setContent`) |
| `ui/build.gradle.kts` | Compose + Material 3, `material-icons-core` (íconos del menú), `lifecycle-viewmodel-ktx`, `lifecycle-livedata-ktx`, `runtime-livedata` (`observeAsState`), `activity-compose` (`BackHandler`), `kotlinx-coroutines-android` |
| `data/build.gradle.kts` | `project(":utils")`, `kotlinx-coroutines-core`, JUnit 4 (`testImplementation`) |
| `utils/build.gradle.kts` | Kotlin JVM, Java 11 |

Los módulos Android (`app`, `ui`) habilitan *core library desugaring* para usar `java.time.LocalDate` con minSdk 24.

## Flujo de datos: lógica → UI

```
MainActivity (app) ──crea──► PizzeriaViewModel (ui) ──se entrega a──► PizzeriaRoute (ui)

PizzeriaRepositorio (data)  ──suspend──►  PizzeriaViewModel (ui)  ──LiveData──►  PizzeriaRoute (ui)  ──estado──►  PizzeriaScreen (ui)
        ▲                                         │                                                                │
        └──────────── registrarCliente / crearPedido ◄──────────────── callbacks de los formularios ◄──────────────┘
```

1. `PizzeriaRepositorio` procesa la jornada en `Dispatchers.Default` (funciones `suspend`, con `Mutex` para operaciones consecutivas) y entrega un `EstadoPizzeria`.
2. `PizzeriaViewModel` llama al repositorio con `viewModelScope.launch` y publica el resultado en `LiveData<EstadoPizzeria>`, además de un `LiveData` con el mensaje de cada operación.
3. `MainActivity` es solo el punto de entrada: obtiene el ViewModel con `by viewModels()` (sobrevive a la rotación) y se lo entrega a `PizzeriaRoute`, que lo observa con `observeAsState()` y gestiona el Scaffold, el Snackbar y la navegación.
4. `PizzeriaScreen` se recompone con cada estado nuevo; los formularios envían sus datos de vuelta al ViewModel.
5. Mientras el repositorio responde, el ViewModel publica `cargando = true` y un `mensajeCarga`; la UI muestra el indicador de progreso y lo oculta al recibir el resultado.

## Pantallas y navegación

El botón **⋮** de la barra superior abre un `DropdownMenu` con las cuatro pantallas, cada una con su ícono y descripción; la pantalla actual se marca con ✓ y su ícono y título se muestran en la barra. La navegación se controla con una variable de estado (`rememberSaveable`, se conserva al rotar) y el botón atrás del sistema vuelve a Inicio.

| Pantalla | Ícono | Contenido |
|---|---|---|
| **Inicio** | Home | Bienvenida, resumen de la jornada (clientes, pedidos y último cliente) y banner de Promo Noviembre |
| **Clientes** | Person | Botón **Registrar cliente** (formulario con validación en vivo de teléfono y correo) y listado de usuarios: clientes y repartidores |
| **Productos** | List | Menú del día con precios, contenido de los combos y productos promocionables ("★ Aplica Promo Noviembre") |
| **Pedidos** | ShoppingCart | Botón **Nuevo pedido** (cliente, producto, cantidad 1–100 y notas), pedidos del día con descuentos, IVA, estado y repartidor, y totales del día |

Cada operación muestra su resultado en un **Snackbar**. Un pedido nuevo toma el siguiente correlativo (#1005 en adelante) y queda *En preparación* o *Rechazado* según el inventario.

## Experiencia de usuario (semana 6)

### Animaciones Fade In/Out (`AnimatedVisibility`)

| Momento | Animación |
|---|---|
| Inicio de la app | Al terminar la carga, Inicio aparece con **Fade In** (500 ms): el `MutableTransitionState` parte en `false` y apunta a `true` |
| Cambio de pantalla | **Fade Out** (300 ms) de la pantalla actual → cambio de pantalla → **Fade In** de la nueva. Un `LaunchedEffect` espera a que termine la salida (`isIdle`) antes de cambiar |
| Pedido nuevo | La tarjeta aparece con fade en la lista (`key` + `Modifier.animateItem()`) |
| Notificación de progreso | La barra de progreso entra y sale con fade y expand/shrink |

### Notificaciones de progreso

`PizzeriaViewModel` expone `cargando: LiveData<Boolean>` y `mensajeCarga: LiveData<String?>`. La función `conProgreso` activa el indicador antes de llamar al repositorio y lo desactiva en un `finally`, así se oculta aunque la operación falle. `PizzeriaRepositorio` simula con `delay` el tiempo de respuesta de una fuente de datos real.

| Operación | Indicador | Mensaje | Demora simulada |
|---|---|---|---|
| Carga inicial | `CircularProgressIndicator` a pantalla completa | Cargando datos... | 1,5 s |
| Entrar a Inicio o Pedidos | `LinearProgressIndicator` bajo la barra superior | Generando resumen... | 0,8 s |
| Registrar cliente | `LinearProgressIndicator` | Registrando cliente... | 0,6 s |
| Crear pedido | `LinearProgressIndicator` | Procesando pedido... | 1,0 s |

Mientras hay una operación en curso, los botones **Registrar cliente** y **Nuevo pedido** quedan deshabilitados para evitar registros duplicados.

## Ejecución

1. Abrir la carpeta del proyecto en Android Studio y esperar el **Gradle sync**.
2. Iniciar el AVD **Pixel 4 API 37** desde **Tools > Device Manager**.
3. Seleccionar el dispositivo y presionar **Run 'app'** (`Shift + F10`).
4. Los mensajes de la lógica (inventario, notificaciones y despacho) se ven en **Logcat** con el filtro `tag:System.out`.

## Pruebas

### Pruebas en el emulador

Se ejecutaron en dos dispositivos virtuales: **Pixel 4 API 37** (teléfono, vertical y horizontal) y **Pixel Tablet API 37** (tablet, horizontal).

| Prueba | Resultado esperado | Pixel 4 | Tablet |
|---|---|---|---|
| Abrir la app | "Cargando datos..." con indicador circular; luego Inicio con Fade In y resumen (4 clientes, 4 pedidos, último cliente Sofía Díaz) | ✅ | ✅ |
| Abrir el menú ⋮ | 4 opciones con ícono y descripción, ✓ en la pantalla actual, anclado a la esquina superior derecha | ✅ | ✅ |
| Navegar entre pantallas | Fade Out → Fade In; título e ícono de la barra cambian; sin pantallas en blanco al cambiar rápido | ✅ | ✅ |
| Entrar a Inicio o Pedidos | Barra "Generando resumen..." que aparece y desaparece suavemente | ✅ | ✅ |
| Registrar un cliente con datos válidos | "Registrando cliente...", botón deshabilitado; Snackbar y cliente en Usuarios registrados | ✅ | ✅ |
| Crear un pedido de 1 Pepperoni | "Procesando pedido..."; Snackbar y pedido #1005 *En preparación* que aparece con fade | ✅ | ✅ |
| Crear un pedido de 2 Vegetarianas | *Rechazado* por falta de ingredientes; Snackbar de error y barra de progreso oculta | ✅ | ✅ |
| Rotar la pantalla | Se conserva la pantalla actual; barra superior, menú y tarjetas se adaptan al ancho | ✅ | ✅ |
| Botón atrás del sistema | Desde cualquier sección vuelve a Inicio (con animación) | ✅ | ✅ |

### Pruebas unitarias (módulo `:data`)

Ejecutar desde Android Studio (clic derecho en `data/src/test/java` > **Run 'Tests in ...'**) o por terminal:

```
.\gradlew :data:test
```

| Clase | Qué valida |
|---|---|
| `PedidoCalculosTest` | Subtotal, descuento del 10% con más de 3 pizzas (cuentan las de los combos), Promo Noviembre del 15% sobre productos promocionables, desglose y redondeo del IVA, rango de cantidades |
| `PedidoEstadosTest` | Estado inicial, estados finales sin cambios, asignación de repartidor solo a pedidos listos, flujo de despacho y entrega |
| `InventarioTest` | Aceptación con descuento de stock, rechazo sin descontar, reabastecimiento inválido |
| `RegistroTest` | Normalización de nombre, teléfono y correo, valores por defecto, retiro en local, clientes duplicados, orden de registro |
| `PizzeriaRepositorioTest` | Datos del resumen inicial, carga sin duplicados, actualización al registrar clientes y pedidos, rechazo por inventario |

Las 28 pruebas siguen aprobadas tras la semana 6; `PizzeriaRepositorioTest` tarda algunos segundos más por las demoras simuladas del repositorio.

## Mejoras aplicadas desde la retroalimentación de la semana 4

| Recomendación | Implementación |
|---|---|
| Formularios para registrar clientes y pedidos | `FormularioCliente` y `FormularioPedido`, con validación en vivo |
| Pruebas unitarias de descuentos, IVA y estados | 5 clases de prueba en `data/src/test` |
| ViewModel para administrar el estado de la interfaz | `PizzeriaViewModel` con `LiveData` (tecnología solicitada en la semana 5) y repositorio con coroutines |

## Mejoras aplicadas desde la retroalimentación de la semana 5

| Recomendación | Implementación |
|---|---|
| Trasladar la gestión de estados visuales y mensajes Snackbar desde `MainActivity` al módulo UI | `PizzeriaRoute` (`ui/screens`) observa los LiveData del ViewModel y gestiona el Scaffold, la barra superior, el Snackbar y la navegación |
| Mantener la actividad principal únicamente como punto de entrada | `MainActivity` solo crea el ViewModel y llama a `PizzeriaRoute(viewModel)` dentro del tema |
| Adjuntar directamente las capturas de funcionamiento | Además de la carpeta `capturas/`, la entrega incluye el PDF `PMY2201_Semana6_Evidencias.pdf` con todas las capturas |
| Evidenciar visualmente la estructura modular y las dependencias de Gradle | Capturas 26 (estructura del módulo `:ui`) y 52 (dependencias de `ui/build.gradle.kts`) |
| Demostrar la actualización del resumen después de registrar clientes y pedidos | Capturas 31 (resumen inicial) y 53 (resumen actualizado) |
| Presentar evidencias del rechazo de pedidos por falta de inventario | Captura 41 |

## Evidencias (semana 6)

### Proyecto

Nuevos archivos del módulo `:ui` (navegación, menú, indicadores de carga, `PizzeriaRoute` y pantallas):
![](capturas/26_estructura_semana6.png)

`MainActivity` como punto de entrada, que delega la interfaz a `PizzeriaRoute`:
![](capturas/51_main_activity.png)

Dependencias de Gradle del módulo `:ui`:
![](capturas/52_gradle_dependencias_ui.png)

Transición Fade Out → Fade In con `AnimatedVisibility` y `LaunchedEffect`:
![](capturas/27_codigo_animated_visibility.png)

Menú con `DropdownMenu` y `DropdownMenuItem` con íconos:
![](capturas/28_codigo_dropdown_menu.png)

Estado de carga en el ViewModel (`cargando`, `mensajeCarga` y `conProgreso`):
![](capturas/29_codigo_progreso_viewmodel.png)

### Teléfono: Pixel 4 API 37

Carga inicial con indicador circular e Inicio:
![](capturas/30_carga_inicial_pixel4.png)
![](capturas/31_inicio_pixel4.png)

Menú desplegable con íconos:
![](capturas/32_menu_desplegable_pixel4.png)

Pantallas Clientes y Productos:
![](capturas/33_pantalla_clientes_pixel4.png)
![](capturas/34_pantalla_productos_pixel4.png)

"Generando resumen..." al entrar a Pedidos y pantalla Pedidos:
![](capturas/35_generando_resumen_pixel4.png)
![](capturas/36_pantalla_pedidos_pixel4.png)

Registro de un cliente con notificación de progreso y resultado:
![](capturas/37_registrando_cliente_pixel4.png)
![](capturas/38_cliente_registrado_pixel4.png)

Creación de un pedido con notificación de progreso y resultado:
![](capturas/39_procesando_pedido_pixel4.png)
![](capturas/40_pedido_creado_pixel4.png)

Resumen actualizado en Inicio después de registrar un cliente y crear un pedido:
![](capturas/53_resumen_actualizado_pixel4.png)

Pedido rechazado por falta de ingredientes:
![](capturas/41_pedido_invalido_pixel4.png)

Orientación horizontal:
![](capturas/42_horizontal_pixel4.png)

### Tablet: Pixel Tablet API 37 (horizontal)

Carga inicial e Inicio:
![](capturas/43_carga_inicial_tablet.png)
![](capturas/44_inicio_tablet.png)

Menú desplegable:
![](capturas/45_menu_desplegable_tablet.png)

Productos:
![](capturas/46_pantalla_productos_tablet.png)

"Generando resumen..." y pedido creado:
![](capturas/47_generando_resumen_tablet.png)
![](capturas/48_pedido_creado_tablet.png)

### Videos de las animaciones

- [Teléfono (vertical)](capturas/49_video_pixel4.webm): carga inicial, Fade In de Inicio, navegación con Fade Out/In, "Generando resumen..." y creación de un pedido.
- [Tablet (horizontal)](capturas/50_video_tablet.webm): el mismo recorrido en pantalla grande.

Capturas de semanas anteriores en [`capturas/`](capturas/):

- **Semana 4**: instalación (01–07), proyecto (08–09, 13), AVD (10–11) y ejecución (12, 14–15).
- **Semana 5**: estructura modular y dependencias de Gradle (16–17), resumen inicial (18), registro de cliente (19–20), creación y rechazo de pedidos (21–23), Logcat (24) y pruebas unitarias (25).
