# PizzeriaApp

Aplicación Android en Kotlin que integra la lógica de la pizzería desarrollada en semanas anteriores (PizzeriaKotlin, app de consola) en un proyecto **modular gestionado con Gradle** y estructurado con el patrón arquitectónico **MVVM (Model-View-ViewModel)**, aplicando los principios **SOLID** y **KISS**.

La app tiene cuatro pantallas (Inicio, Clientes, Productos y Pedidos) a las que se accede desde un **menú desplegable** en la barra superior, con **animaciones Fade In/Out** al navegar y **notificaciones de progreso** mientras se cargan o procesan los datos.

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
| Arquitectura | MVVM · ViewModel + LiveData · Coroutines |

## Configuración del proyecto

| Parámetro | Valor |
|---|---|
| Plantilla | Empty Activity (Jetpack Compose) |
| Paquete | `cl.duoc.pizzeriaapp` |
| Lenguaje | Kotlin · Kotlin DSL (`build.gradle.kts`) · catálogo de versiones `gradle/libs.versions.toml` |
| Minimum SDK | API 24 (Android 7.0), configuración usada en clases |
| Target / Compile SDK | API 37 |

## Arquitectura MVVM (semana 7)

```
┌──────────────────────────── VIEW (módulo :ui, Jetpack Compose) ─────────────────────────────┐
│  PizzeriaRoute ─► PizzeriaScreen ─► InicioScreen · ClientesScreen · ProductosScreen ·       │
│                                     PedidosScreen · FormularioCliente · FormularioPedido    │
│  Solo presentación: observa LiveData (observeAsState) y avisa acciones con callbacks        │
└───────────────▲──────────────────────────────────────────────────────┬──────────────────────┘
                │ LiveData (estado, cargando, mensajes)                │ acciones (registrar, crear, navegar)
┌───────────────┴──────────────── VIEWMODEL (módulo :ui) ──────────────▼──────────────────────┐
│  MainViewModel          RegistroViewModel              ConsultaViewModel                    │
│  (Inicio y resumen)     (formularios Cliente/Pedido)   (Productos)                          │
│              └──────────── BaseViewModel: progreso, mensajes, errores, simultaneidad ────────┘
└───────────────▲──────────────────────────────────────────────────────┬──────────────────────┘
                │ resultados (suspend)                                 │ llamadas a interfaces
┌───────────────┴──────────────────── MODEL (módulo :data) ────────────▼──────────────────────┐
│  Interfaces:   ResumenRepository · ClienteRepository · ProductoRepository · PedidoRepository │
│  Impl:         ResumenRepositoryImpl · ClienteRepositoryImpl · ProductoRepositoryImpl · ...  │
│  Fuente:       FuenteDatosPizzeria (jornada en memoria, Mutex, dispatcher inyectable)         │
│  Dominio:      model/ · service/ · EstadoPizzeria (resumen y totales calculados)              │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
        AppContainer (módulo :app): crea una sola fuente y los repositorios que comparten todos
```

### Pantalla → ViewModel → Repositorio

| Pantalla | ViewModel | Repositorios (interfaces) | Responsabilidad del ViewModel |
|---|---|---|---|
| Inicio | `MainViewModel` | `ResumenRepository` | Carga inicial, resumen de la jornada y refresco tras cada registro |
| Clientes | `RegistroViewModel` (formulario) · `MainViewModel` (listado) | `ClienteRepository` | Validar el formulario, registrar y traducir el resultado a un mensaje |
| Pedidos | `RegistroViewModel` (formulario) · `MainViewModel` (listado y totales) | `PedidoRepository` | Validar el formulario, crear el pedido e informar si fue aceptado o rechazado |
| Productos | `ConsultaViewModel` | `ProductoRepository` | Consultar el catálogo y marcar los productos promocionables |

### Componentes por capa

| Capa | Archivo | Responsabilidad |
|---|---|---|
| Model | `data/repository/*Repository.kt` | Interfaces de acceso a datos por entidad (cliente, producto, pedido, resumen) |
| Model | `data/repository/*RepositoryImpl.kt` | Implementación sobre la jornada local; se podría cambiar por una API sin tocar los ViewModels |
| Model | `data/FuenteDatosPizzeria.kt` | Ejecuta las operaciones sobre la jornada fuera del hilo principal, de a una (`Mutex`), con demoras simuladas |
| Model | `data/EstadoPizzeria.kt` | Fotografía de la jornada con el resumen y los totales del día ya calculados |
| ViewModel | `ui/viewmodel/BaseViewModel.kt` | `ejecutar()`: indicador de progreso, control de operaciones simultáneas y manejo de excepciones |
| ViewModel | `ui/viewmodel/MainViewModel.kt` · `RegistroViewModel.kt` · `ConsultaViewModel.kt` | Lógica de presentación de cada pantalla, expuesta con `LiveData` |
| ViewModel | `ui/viewmodel/ValidacionFormulario.kt` | Resultado de validar un formulario (`ValidacionCliente`, `ValidacionPedido`) |
| ViewModel | `ui/viewmodel/PizzeriaViewModelFactory.kt` | Crea cada ViewModel con los repositorios que necesita |
| View | `ui/screens/` · `ui/components/` | Composables sin lógica de negocio: dibujan el estado y avisan acciones |
| App | `app/AppContainer.kt` · `PizzeriaApplication.kt` | Inyección de dependencias manual: único lugar donde se eligen las implementaciones |
| App | `app/MainActivity.kt` | Punto de entrada: obtiene los ViewModels con la Factory y llama a `PizzeriaRoute` |

### Flujo de datos

1. `PizzeriaApplication` crea un único `AppContainer`, con una `FuenteDatosPizzeria` compartida por los cuatro repositorios. Así, un cliente registrado aparece en todas las pantallas.
2. `MainActivity` obtiene `MainViewModel`, `RegistroViewModel` y `ConsultaViewModel` con `by viewModels { factory }` (sobreviven a la rotación) y los entrega a `PizzeriaRoute`.
3. `PizzeriaRoute` observa los `LiveData` con `observeAsState()`, gestiona el Scaffold, el Snackbar y la navegación, y pasa a cada pantalla solo los datos y callbacks que necesita.
4. Al navegar, cada pantalla pide datos a su ViewModel: Inicio y Pedidos → `MainViewModel.generarResumen()`; Productos → `ConsultaViewModel.cargarCatalogo()`.
5. Al enviar un formulario, `RegistroViewModel` llama al repositorio y publica un mensaje; `PizzeriaRoute` lo muestra en el Snackbar y pide a `MainViewModel.actualizarEstado()` que refresque el resumen.

## Principios SOLID y KISS aplicados

| Principio | Aplicación en el proyecto |
|---|---|
| **S** – Responsabilidad única | Un repositorio por entidad; `FuenteDatosPizzeria` solo ejecuta operaciones sobre la jornada; un ViewModel por pantalla; `BaseViewModel` concentra progreso y errores; `EstadoPizzeria` calcula los totales; las vistas solo presentan |
| **O** – Abierto/cerrado | Una fuente de datos nueva (por ejemplo, una API) se agrega como otra implementación de las interfaces sin modificar los ViewModels; los ViewModels extienden `BaseViewModel` sin cambiarlo |
| **L** – Sustitución de Liskov | Los repositorios falsos de las pruebas reemplazan a los reales sin cambiar el comportamiento esperado de los ViewModels |
| **I** – Segregación de interfaces | Cuatro interfaces pequeñas: `RegistroViewModel` solo conoce clientes y pedidos, y `ConsultaViewModel` solo productos |
| **D** – Inversión de dependencias | Los ViewModels dependen de interfaces, no de implementaciones; `AppContainer` decide qué implementación usar; el `CoroutineDispatcher` de la fuente se inyecta (las pruebas usan uno de prueba) |
| **KISS** | Inyección manual con `AppContainer` (sin Hilt); se mantiene `LiveData`, usado desde la semana 5; la selección del formulario se conserva guardando un índice; Composables sin reglas de negocio |
| **DRY** | El patrón progreso + simultaneidad + manejo de errores se escribe una sola vez en `BaseViewModel.ejecutar()` |

### Lógica que salió de las vistas

| Antes (en el Composable) | Ahora |
|---|---|
| Validación de nombre, teléfono y correo en `FormularioCliente` | `RegistroViewModel.validarCliente()` |
| Rango de cantidad en `FormularioPedido` | `RegistroViewModel.validarPedido()` |
| Entregados, en curso, rechazados y total vendido en `PedidosScreen` | Propiedades de `EstadoPizzeria` (Model) |
| Unión de clientes y repartidores en `ClientesScreen` | `EstadoPizzeria.usuarios` |
| Lectura de `@Promocionable` con reflection en `ProductosScreen` | `ConsultaViewModel` entrega `ProductoConsulta(producto, aplicaPromocion)` |

## Estructura modular

```
PizzeriaApp/
├── app/      Módulo principal (Android Application)
│   ├── MainActivity.kt          Punto de entrada: ViewModels con la Factory y PizzeriaRoute
│   ├── PizzeriaApplication.kt   Conserva el AppContainer durante toda la vida de la app
│   └── AppContainer.kt          Inyección de dependencias manual (fuente + repositorios)
├── ui/       Módulo de UI (Android Library) – View y ViewModel
│   ├── viewmodel/               BaseViewModel, MainViewModel, RegistroViewModel, ConsultaViewModel,
│   │                            PizzeriaViewModelFactory, ValidacionFormulario
│   ├── screens/                 PizzeriaRoute, PizzeriaScreen, InicioScreen, ClientesScreen,
│   │                            ProductosScreen, PedidosScreen
│   ├── components/              MenuPrincipal, IndicadorCarga, TituloSeccion, Greeting, ResumenCard,
│   │                            FormularioCliente, FormularioPedido
│   ├── navigation/              Pantalla: título, descripción e ícono de cada pantalla
│   └── theme/                   Tema Material 3
├── data/     Módulo de datos (Kotlin Library) – Model
│   ├── data/repository/         Interfaces e implementaciones de los repositorios
│   ├── data/                    FuenteDatosPizzeria, EstadoPizzeria, datos y escenarios iniciales
│   ├── model/                   Cliente, Producto (Pizza, Bebida, Combo...), Pedido, ItemPedido, Repartidor...
│   ├── service/                 Inventario, Registro, GestionPedidos, Despacho, Notificaciones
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

- `:utils` no depende de ningún otro módulo: se puede reutilizar tal cual.
- `:data` es Kotlin puro (sin Android): el Model no conoce la capa de presentación y se prueba en la JVM.
- `:ui` expone `:data`, ViewModel y LiveData como `api`, porque sus clases públicas usan esos tipos.

## Configuración de Gradle

| Archivo | Contenido relevante |
|---|---|
| `settings.gradle.kts` | `include(":app")`, `include(":data")`, `include(":ui")`, `include(":utils")` |
| `build.gradle.kts` (raíz) | Plugins `android.application`, `android.library`, `kotlin.compose` y `jetbrains.kotlin.jvm` (`apply false`) |
| `gradle/libs.versions.toml` | Versiones centralizadas, incluidas `kotlinx-coroutines-test` y `androidx.arch.core:core-testing` (semana 7) |
| `app/build.gradle.kts` | `project(":ui")`, `project(":data")`, `project(":utils")`, Compose; pruebas instrumentadas con `ui-test-junit4` y Espresso |
| `ui/build.gradle.kts` | Compose + Material 3, `material-icons-core`, `lifecycle-viewmodel-ktx`, `lifecycle-livedata-ktx`, `runtime-livedata`, `activity-compose`, `kotlinx-coroutines-android`; pruebas con JUnit, `coroutines-test` y `core-testing` |
| `data/build.gradle.kts` | `project(":utils")`, `kotlinx-coroutines-core`, JUnit 4 |
| `utils/build.gradle.kts` | Kotlin JVM, Java 11 |

Los módulos Android (`app`, `ui`) habilitan *core library desugaring* para usar `java.time.LocalDate` con minSdk 24.

## Pantallas y navegación

El botón **⋮** de la barra superior abre un `DropdownMenu` con las cuatro pantallas, cada una con su ícono y descripción. La pantalla actual se marca con ✓, se conserva al rotar (`rememberSaveable`) y el botón atrás del sistema vuelve a Inicio.

| Pantalla | Contenido |
|---|---|
| **Inicio** | Bienvenida, resumen de la jornada (clientes, pedidos y último cliente) y banner de Promo Noviembre |
| **Clientes** | Botón **Registrar cliente** (formulario con validación en vivo de nombre, teléfono y correo) y listado de clientes y repartidores |
| **Productos** | Menú del día con precios, contenido de los combos y productos promocionables ("★ Aplica Promo Noviembre") |
| **Pedidos** | Botón **Nuevo pedido** (cliente, producto, cantidad 1–100 y notas), pedidos del día con descuentos, IVA, estado y repartidor, y totales del día |

## Experiencia de usuario

### Animaciones Fade In/Out (`AnimatedVisibility`)

| Momento | Animación |
|---|---|
| Inicio de la app | Al terminar la carga, Inicio aparece con **Fade In** (500 ms) |
| Cambio de pantalla | **Fade Out** (300 ms) → cambio de pantalla → **Fade In**; un `LaunchedEffect` espera a que termine la salida |
| Pedido nuevo | La tarjeta aparece con fade en la lista (`key` + `Modifier.animateItem()`) |
| Notificación de progreso | La barra de progreso entra y sale con fade y expand/shrink |

### Notificaciones de progreso y manejo de errores

Cada ViewModel ejecuta sus operaciones con `BaseViewModel.ejecutar()`, que:

- ignora una operación nueva si hay otra en curso (evita registros o pedidos duplicados);
- mantiene el indicador visible durante toda la operación, incluida la publicación del resultado;
- relanza `CancellationException` y convierte cualquier otro error inesperado en un mensaje para el Snackbar.

| Operación | ViewModel | Indicador | Mensaje | Demora simulada | Mensaje de error |
|---|---|---|---|---|---|
| Carga inicial | Main | Circular a pantalla completa | Cargando datos... | 1,5 s | No se pudieron cargar los datos. Vuelve a Inicio desde el menú para reintentar. |
| Entrar a Inicio o Pedidos | Main | Barra bajo la barra superior | Generando resumen... | 0,8 s | No se pudo generar el resumen. |
| Entrar a Productos | Consulta | Barra | Cargando productos... | 0,5 s | No se pudo cargar el catálogo. |
| Registrar cliente | Registro | Barra | Registrando cliente... | 0,6 s | Error al registrar el cliente. |
| Crear pedido | Registro | Barra | Procesando pedido... | 1,0 s | Error al procesar el pedido. |

Mientras hay una operación en curso, los botones **Registrar cliente** y **Nuevo pedido** quedan deshabilitados.

## Ejecución

1. Abrir la carpeta del proyecto en Android Studio y esperar el **Gradle sync**.
2. Iniciar el AVD **Pixel 4 API 37** desde **Tools > Device Manager**.
3. Seleccionar el dispositivo y presionar **Run 'app'** (`Shift + F10`).
4. Los mensajes de la lógica (inventario, notificaciones y despacho) se ven en **Logcat** con el filtro `tag:System.out`.

## Pruebas

| Tipo | Módulo | Pruebas | Comando |
|---|---|---|---|
| Unitarias del Model | `:data` | 29 | `.\gradlew :data:test` |
| Unitarias de ViewModels e integración Model ↔ ViewModel | `:ui` | 34 | `.\gradlew :ui:testDebugUnitTest` |
| Instrumentadas (Vista → ViewModel → Model) en el AVD | `:app` | 7 | `.\gradlew :app:connectedDebugAndroidTest` |

También se pueden ejecutar desde Android Studio con clic derecho en la carpeta de pruebas → **Run 'Tests in ...'**.

### Unitarias del Model (`data/src/test`)

| Clase | Qué valida |
|---|---|
| `PedidoCalculosTest` | Subtotal, descuento por cantidad, Promo Noviembre, IVA y rango de cantidades |
| `PedidoEstadosTest` | Estado inicial, estados finales, asignación de repartidor, despacho y entrega |
| `InventarioTest` | Aceptación con descuento de stock, rechazo sin descontar, reabastecimiento inválido |
| `RegistroTest` | Normalización de datos, valores por defecto, retiro en local, duplicados y orden de registro |
| `RepositoriosTest` | Los cuatro repositorios sobre una misma fuente: carga inicial sin duplicados, carga al primer uso, registro reflejado en el resumen, correlativo de pedidos y rechazo por inventario |

### ViewModels con repositorios falsos (`ui/src/test`)

`FakeRepositorios.kt` implementa las mismas interfaces que los repositorios reales con datos controlados y la opción `fallar = true` para simular errores. `MainDispatcherRule` reemplaza `Dispatchers.Main` por un dispatcher de prueba, e `InstantTaskExecutorRule` permite usar `LiveData` en la JVM.

| Clase | Qué valida |
|---|---|
| `MainViewModelTest` | Carga inicial, indicador de progreso, `generarResumen`, `actualizarEstado`, error de carga, reintento y resumen ignorado durante la carga |
| `RegistroViewModelTest` | Validación de ambos formularios, mensajes de cada escenario (cliente nuevo, sin teléfono, repetido, pedido aceptado, rechazado, cantidad inválida), errores inesperados, operación simultánea ignorada y `mensajeMostrado` |
| `ConsultaViewModelTest` | Catálogo completo, marca de promoción (pizzas y combos sí, bebidas no) y error de carga |
| `IntegracionMvvmTest` | Los tres ViewModels con los repositorios reales, armados igual que en `AppContainer`: lo que registra `RegistroViewModel` aparece en `MainViewModel`, rechazos y total vendido actualizados, mismo catálogo en Consulta y en la jornada |

### Instrumentadas (`app/src/androidTest`)

`PizzeriaAppUiTest` ejecuta la app completa en el emulador con `createAndroidComposeRule<MainActivity>()`:

| Prueba | Qué valida |
|---|---|
| `inicioMuestraElResumenEntregadoPorMainViewModel` | Inicio muestra el resumen publicado por `MainViewModel` |
| `productosMuestraElCatalogoEntregadoPorConsultaViewModel` | Navegación a Productos y catálogo de `ConsultaViewModel` |
| `registrarClienteSeReflejaEnElResumenDeInicio` | Formulario → Snackbar → Camila Torres aparece como último cliente en Inicio |
| `navegarReemplazaLaPantallaConTransicionFade` | Fade Out de Inicio y Fade In de Productos |
| `formularioClienteBloqueaRegistroConTelefonoInvalido` | Error de formato visible y botón **Registrar** deshabilitado |
| `formularioPedidoValidaLaCantidad` | Error "Entre 1 y 100" con cantidad 0 y botón habilitado con cantidad 2 |
| `formularioPedidoConservaLaSeleccionAlRecrearLaActivity` | Cliente y producto elegidos se conservan al recrear la Activity (rotación) |

### Pruebas funcionales en el emulador

| Escenario | Resultado esperado | Pixel 4 | Tablet |
|---|---|---|---|
| Abrir la app | "Cargando datos..." y luego Inicio con Fade In y el resumen de `MainViewModel` | ✅ | ✅ |
| Entrar a Productos | "Cargando productos..." y catálogo con productos promocionables marcados | ✅ | ✅ |
| Teléfono o correo inválido en el formulario de cliente | Mensaje de formato bajo el campo y botón **Registrar** deshabilitado | ✅ | ✅ |
| Registrar un cliente válido | Snackbar de confirmación y resumen de Inicio actualizado | ✅ | ✅ |
| Cantidad fuera de rango en el formulario de pedido | "Entre 1 y 100" y botón **Crear pedido** deshabilitado | ✅ | ✅ |
| Rotar con el formulario de pedido abierto | Se conservan cliente, producto, cantidad y notas | ✅ | ✅ |
| Pedido de 2 Vegetarianas | *Rechazado* por falta de ingredientes y totales del día actualizados | ✅ | ✅ |
| Doble toque en **Registrar** o **Crear pedido** | Se registra una sola vez (operación simultánea ignorada) | ✅ | ✅ |
| Navegar entre pantallas y botón atrás | Fade Out → Fade In y regreso a Inicio | ✅ | ✅ |

## Mejoras aplicadas desde la retroalimentación

### Semana 4

| Recomendación | Implementación |
|---|---|
| Formularios para registrar clientes y pedidos | `FormularioCliente` y `FormularioPedido`, con validación en vivo |
| Pruebas unitarias de descuentos, IVA y estados | Clases de prueba en `data/src/test` |
| ViewModel para administrar el estado de la interfaz | ViewModel con `LiveData` y repositorio con coroutines (hoy, tres ViewModels MVVM) |

### Semana 5

| Recomendación | Implementación |
|---|---|
| Trasladar estados visuales y Snackbar desde `MainActivity` al módulo UI | `PizzeriaRoute` (`ui/screens`) gestiona Scaffold, barra superior, Snackbar y navegación |
| Mantener la actividad principal solo como punto de entrada | `MainActivity` solo obtiene los ViewModels y llama a `PizzeriaRoute` |
| Evidenciar estructura modular, dependencias y actualización del resumen | Capturas 26, 52, 31 y 53 (semana 6) |

### Semana 6

| Recomendación | Implementación |
|---|---|
| Manejo de excepciones en el ViewModel | `BaseViewModel.ejecutar()` relanza `CancellationException` y convierte otros errores en mensajes; usado por los tres ViewModels |
| Control de operaciones simultáneas | `ejecutar()` ignora una operación nueva mientras el `Job` anterior siga activo |
| Mantener el indicador activo durante toda la actualización | El resultado y el mensaje se publican dentro de la operación, con el indicador visible |
| Conservar los avisos de teléfono y correo inválidos | El mensaje mantiene "(sin teléfono ni correo válido)" |
| Conservar la selección de cliente y producto al rotar | `FormularioPedido` guarda el índice elegido con `rememberSaveable` |
| Trasladar los cálculos del resumen diario a la capa de datos | `EstadoPizzeria`: `pedidosEntregados`, `pedidosEnCurso`, `pedidosRechazados` y `totalVendido` |
| Pruebas instrumentadas de navegación, formularios y transiciones | `PizzeriaAppUiTest` (7 pruebas) |

## Evidencias (semana 7)

### Estructura MVVM y código

Estructura del proyecto en MVVM (paquetes `ui/viewmodel`, `data/repository` y `AppContainer` en `app`):
![](capturas/54_estructura_mvvm.png)

Interfaz `ClienteRepository` y su implementación `ClienteRepositoryImpl` (Model):
![](capturas/55_codigo_repositorio.png)

`AppContainer` y `PizzeriaApplication` (inyección de dependencias manual):
![](capturas/56_codigo_app_container.png)

`BaseViewModel.ejecutar()`: progreso, operaciones simultáneas y manejo de excepciones:
![](capturas/57_codigo_base_viewmodel.png)

`RegistroViewModel`: validación de formularios y registro de clientes:
![](capturas/58_codigo_registro_viewmodel.png)

`PizzeriaViewModelFactory` y `MainActivity` creando los tres ViewModels:
![](capturas/59_codigo_factory_main_activity.png)

`FormularioCliente` como vista simple (KISS) que usa la validación del ViewModel:
![](capturas/60_codigo_formulario_cliente.png)

### Vistas conectadas a los ViewModels – Pixel 4 API 37

Inicio con el resumen de `MainViewModel`:
![](capturas/61_inicio_pixel4.png)

Productos con el catálogo de `ConsultaViewModel` y "★ Aplica Promo Noviembre":
![](capturas/62_productos_pixel4.png)

Formulario de cliente con teléfono inválido y botón deshabilitado:
![](capturas/63_formulario_cliente_validacion_pixel4.png)

Cliente registrado (Snackbar de `RegistroViewModel`) y resumen actualizado en Inicio:
![](capturas/64_cliente_registrado_pixel4.png)
![](capturas/65_resumen_actualizado_pixel4.png)

Formulario de pedido con cantidad fuera de rango:
![](capturas/66_formulario_pedido_validacion_pixel4.png)

Formulario de pedido en horizontal con la selección conservada tras rotar:
![](capturas/67_formulario_pedido_rotado_pixel4.png)

Pedido rechazado y totales del día calculados en `EstadoPizzeria`:
![](capturas/68_pedido_rechazado_pixel4.png)
![](capturas/69_totales_pedidos_pixel4.png)

### Tablet – Pixel Tablet API 37 (horizontal)

![](capturas/70_inicio_tablet.png)
![](capturas/71_pedido_creado_tablet.png)

### Pruebas

Pruebas unitarias del Model (`:data`, 29 pruebas):
![](capturas/72_pruebas_data.png)

Pruebas de ViewModels e integración (`:ui`, 34 pruebas):
![](capturas/73_pruebas_ui.png)

Pruebas instrumentadas en el AVD (`PizzeriaAppUiTest`, 7 pruebas):
![](capturas/74_pruebas_instrumentadas.png)

### Capturas de semanas anteriores

En [`capturas/`](capturas/):

- **Semana 4**: instalación (01–07), proyecto (08–09, 13), AVD (10–11) y ejecución (12, 14–15).
- **Semana 5**: estructura modular y dependencias de Gradle (16–17), resumen inicial (18), registro de cliente (19–20), creación y rechazo de pedidos (21–23), Logcat (24) y pruebas unitarias (25).
- **Semana 6**: estructura y código de animaciones, menú y progreso (26–29, 51–52), recorrido en Pixel 4 (30–42, 53), recorrido en tablet (43–48) y videos de las animaciones (49–50).
