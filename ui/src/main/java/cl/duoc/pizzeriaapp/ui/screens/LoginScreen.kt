package cl.duoc.pizzeriaapp.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.duoc.pizzeriaapp.model.Sesion
import cl.duoc.pizzeriaapp.seguridad.SeguridadContrasena
import cl.duoc.pizzeriaapp.ui.R
import cl.duoc.pizzeriaapp.ui.components.animaciones.FadeVisible
import cl.duoc.pizzeriaapp.ui.viewmodel.AuthViewModel
import cl.duoc.pizzeriaapp.ui.viewmodel.EstadoAuth
import cl.duoc.pizzeriaapp.ui.viewmodel.PasoAuth

private val ANCHO_MAXIMO_FORMULARIO = 480.dp
private const val DURACION_PASO_IN = 400
private const val DURACION_PASO_OUT = 250

// Conecta AuthViewModel con la pantalla de acceso
// collectAsState: cada estado nuevo del StateFlow recompone la pantalla
@Composable
fun LoginRoute(
    viewModel: AuthViewModel,
    onSesionIniciada: (Sesion) -> Unit,
    modifier: Modifier = Modifier
) {
    val estado by viewModel.estado.collectAsState()

    // Login exitoso: la Activity abre la pantalla que corresponde al rol
    LaunchedEffect(estado.sesion) { estado.sesion?.let(onSesionIniciada) }

    LoginScreen(
        estado = estado,
        onIniciarSesion = viewModel::iniciarSesion,
        onIrARecuperar = viewModel::irARecuperar,
        onSolicitarCodigo = viewModel::solicitarCodigo,
        onRestablecer = viewModel::restablecer,
        onVolver = viewModel::volverALogin,
        modifier = modifier
    )
}

// Pantalla de acceso: logotipo, formulario del paso actual (fade entre pasos), mensajes y progreso
@Composable
fun LoginScreen(
    estado: EstadoAuth,
    onIniciarSesion: (correo: String, contrasena: String) -> Unit,
    onIrARecuperar: () -> Unit,
    onSolicitarCodigo: (correo: String) -> Unit,
    onRestablecer: (codigo: String, nueva: String, confirmacion: String) -> Unit,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Box + ancho máximo: en tablets el formulario queda centrado y no se estira
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = ANCHO_MAXIMO_FORMULARIO)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.logo_pizzeria),
                contentDescription = "Logotipo de la pizzería",
                modifier = Modifier.size(112.dp)
            )
            Text(text = "PizzeriaApp", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                text = estado.paso.subtitulo,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            // Fade In / Fade Out entre los pasos del acceso
            AnimatedContent(
                targetState = estado.paso,
                transitionSpec = { fadeIn(tween(DURACION_PASO_IN)) togetherWith fadeOut(tween(DURACION_PASO_OUT)) },
                label = "pasoAcceso"
            ) { paso ->
                when (paso) {
                    PasoAuth.LOGIN -> FormularioLogin(estado.cargando, onIniciarSesion, onIrARecuperar)
                    PasoAuth.SOLICITAR_CODIGO -> FormularioSolicitarCodigo(estado.cargando, onSolicitarCodigo, onVolver)
                    PasoAuth.RESTABLECER ->
                        FormularioRestablecer(estado.correoRecuperacion, estado.cargando, onRestablecer, onVolver)
                }
            }

            MensajeAcceso(texto = estado.error, esError = true)
            MensajeAcceso(texto = estado.aviso, esError = false)
            FadeVisible(visible = estado.cargando) { CircularProgressIndicator() }
        }
    }
}

private val PasoAuth.subtitulo: String
    get() = when (this) {
        PasoAuth.LOGIN -> "Acceso para el personal y clientes registrados"
        PasoAuth.SOLICITAR_CODIGO -> "Ingresa tu correo y te enviaremos un código de verificación"
        PasoAuth.RESTABLECER -> "Ingresa el código y tu nueva contraseña"
    }

@Composable
private fun FormularioLogin(
    cargando: Boolean,
    onIniciarSesion: (String, String) -> Unit,
    onIrARecuperar: () -> Unit
) {
    // rememberSaveable: lo escrito se conserva al rotar la pantalla
    var correo by rememberSaveable { mutableStateOf("") }
    var contrasena by rememberSaveable { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CampoCorreo(valor = correo, onCambio = { correo = it }, habilitado = !cargando)
        CampoContrasena(
            etiqueta = "Contraseña",
            valor = contrasena,
            onCambio = { contrasena = it },
            habilitado = !cargando,
            onListo = { onIniciarSesion(correo, contrasena) }
        )
        Button(
            onClick = { onIniciarSesion(correo, contrasena) },
            enabled = !cargando,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Iniciar sesión") }
        TextButton(onClick = onIrARecuperar, enabled = !cargando, modifier = Modifier.fillMaxWidth()) {
            Text("¿Olvidaste tu contraseña?")
        }
    }
}

@Composable
private fun FormularioSolicitarCodigo(
    cargando: Boolean,
    onSolicitarCodigo: (String) -> Unit,
    onVolver: () -> Unit
) {
    var correo by rememberSaveable { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CampoCorreo(valor = correo, onCambio = { correo = it }, habilitado = !cargando)
        Button(onClick = { onSolicitarCodigo(correo) }, enabled = !cargando, modifier = Modifier.fillMaxWidth()) {
            Text("Enviar código")
        }
        TextButton(onClick = onVolver, enabled = !cargando, modifier = Modifier.fillMaxWidth()) {
            Text("Volver al inicio de sesión")
        }
    }
}

@Composable
private fun FormularioRestablecer(
    correo: String,
    cargando: Boolean,
    onRestablecer: (String, String, String) -> Unit,
    onVolver: () -> Unit
) {
    var codigo by rememberSaveable { mutableStateOf("") }
    var nueva by rememberSaveable { mutableStateOf("") }
    var confirmacion by rememberSaveable { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text = "Cuenta: $correo", style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(
            value = codigo,
            // Solo dígitos y como máximo 6
            onValueChange = { texto -> codigo = texto.filter { it.isDigit() }.take(SeguridadContrasena.LARGO_CODIGO) },
            label = { Text("Código de 6 dígitos") },
            singleLine = true,
            enabled = !cargando,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )
        CampoContrasena(
            etiqueta = "Nueva contraseña",
            valor = nueva,
            onCambio = { nueva = it },
            habilitado = !cargando,
            ayuda = "Mínimo 8 caracteres, con letras y números"
        )
        CampoContrasena(
            etiqueta = "Confirmar contraseña",
            valor = confirmacion,
            onCambio = { confirmacion = it },
            habilitado = !cargando,
            onListo = { onRestablecer(codigo, nueva, confirmacion) }
        )
        Button(
            onClick = { onRestablecer(codigo, nueva, confirmacion) },
            enabled = !cargando,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Cambiar contraseña") }
        TextButton(onClick = onVolver, enabled = !cargando, modifier = Modifier.fillMaxWidth()) {
            Text("Volver al inicio de sesión")
        }
    }
}

@Composable
private fun CampoCorreo(valor: String, onCambio: (String) -> Unit, habilitado: Boolean) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text("Correo") },
        leadingIcon = { Icon(imageVector = Icons.Filled.Email, contentDescription = null) },
        singleLine = true,
        enabled = habilitado,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth()
    )
}

// Contraseña oculta por defecto, con botón para mostrarla
@Composable
private fun CampoContrasena(
    etiqueta: String,
    valor: String,
    onCambio: (String) -> Unit,
    habilitado: Boolean,
    ayuda: String? = null,
    onListo: (() -> Unit)? = null
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        leadingIcon = { Icon(imageVector = Icons.Filled.Lock, contentDescription = null) },
        trailingIcon = {
            TextButton(onClick = { visible = !visible }) { Text(if (visible) "Ocultar" else "Mostrar") }
        },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        supportingText = ayuda?.let { texto -> { Text(texto) } },
        singleLine = true,
        enabled = habilitado,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = if (onListo != null) ImeAction.Done else ImeAction.Next
        ),
        keyboardActions = KeyboardActions(onDone = { onListo?.invoke() }),
        modifier = Modifier.fillMaxWidth()
    )
}

// Error o aviso con Fade In / Fade Out; conserva el último texto durante la animación de salida
@Composable
private fun MensajeAcceso(texto: String?, esError: Boolean) {
    var ultimo by remember { mutableStateOf("") }
    LaunchedEffect(texto) { texto?.let { ultimo = it } }

    val fondo = if (esError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
    val contenido = if (esError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer

    FadeVisible(visible = texto != null, modifier = Modifier.fillMaxWidth()) {
        Surface(color = fondo, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (esError) Icons.Filled.Warning else Icons.Filled.Info,
                    contentDescription = null,
                    tint = contenido
                )
                Text(text = texto ?: ultimo, style = MaterialTheme.typography.bodyMedium, color = contenido)
            }
        }
    }
}
