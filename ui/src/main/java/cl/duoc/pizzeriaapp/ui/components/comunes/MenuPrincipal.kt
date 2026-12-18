package cl.duoc.pizzeriaapp.ui.components.comunes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.pizzeriaapp.ui.navigation.Pantalla

// Barra superior con el título de la pantalla actual y un botón (⋮) que abre el menú desplegable
// El menú lista las funcionalidades clave con su ícono representativo
// onVolver != null (Activities secundarias): el ícono de la izquierda es una flecha que cierra la Activity
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PizzeriaTopBar(
    pantallaActual: Pantalla,
    onNavegar: (Pantalla) -> Unit,
    onVolver: (() -> Unit)? = null,
    // null: sin opción de cerrar sesión (por ejemplo, en vistas previas)
    onCerrarSesion: (() -> Unit)? = null
) {
    // Estado del menú: abierto o cerrado
    var menuAbierto by remember { mutableStateOf(false) }

    TopAppBar(
        title = { Text(text = pantallaActual.titulo) },
        navigationIcon = {
            if (onVolver != null) {
                IconButton(onClick = onVolver) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                }
            } else {
                Icon(
                    imageVector = pantallaActual.icono,
                    contentDescription = null,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        },
        actions = {
            // Box: el DropdownMenu se ancla al botón que lo abre
            Box {
                IconButton(onClick = { menuAbierto = true }) {
                    Icon(imageVector = Icons.Filled.MoreVert, contentDescription = "Abrir menú")
                }
                DropdownMenu(
                    expanded = menuAbierto,
                    onDismissRequest = { menuAbierto = false }
                ) {
                    Pantalla.entries.filter { it.enMenu }.forEach { pantalla ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(text = pantalla.titulo)
                                    Text(
                                        text = pantalla.descripcion,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            leadingIcon = { Icon(imageVector = pantalla.icono, contentDescription = null) },
                            // Marca la pantalla en la que está el usuario
                            trailingIcon = if (pantalla == pantallaActual) {
                                { Icon(imageVector = Icons.Filled.Check, contentDescription = "Pantalla actual") }
                            } else null,
                            onClick = {
                                menuAbierto = false
                                if (pantalla != pantallaActual) onNavegar(pantalla)
                            }
                        )
                    }
                    if (onCerrarSesion != null) {
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(text = "Cerrar sesión") },
                            leadingIcon = {
                                Icon(imageVector = Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                            },
                            onClick = {
                                menuAbierto = false
                                onCerrarSesion()
                            }
                        )
                    }
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    )
}
