package co.edu.unal.reto12

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

sealed interface Estado {
    data object Inicial : Estado
    data object Verificando : Estado
    data class Exito(val usuario: Usuario) : Estado
    data class Fallo(val mensaje: String) : Estado
}

@Composable
fun LoginScreen(
    estado: Estado,
    alIniciarSesion: () -> Unit,
    alVolver: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier) { relleno ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(relleno)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Login GitHub", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "Autenticación delegada con OAuth",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(32.dp))

            when (estado) {
                Estado.Inicial -> {
                    Text(
                        "Serás dirigido a GitHub para ingresar tus credenciales. " +
                            "Esta aplicación no ve ni guarda tu contraseña.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(24.dp))
                    Button(onClick = alIniciarSesion, modifier = Modifier.fillMaxWidth()) {
                        Text("Iniciar sesión con GitHub")
                    }
                }

                Estado.Verificando -> {
                    CircularProgressIndicator(strokeWidth = 2.dp)
                    Spacer(Modifier.height(16.dp))
                    Text("Verificando con GitHub…", style = MaterialTheme.typography.bodyMedium)
                }

                is Estado.Exito -> {
                    Resultado(
                        titulo = "Autenticación exitosa",
                        detalle = "Hola, ${estado.usuario.nombre} (@${estado.usuario.login}).",
                        error = false,
                    )
                    Spacer(Modifier.height(24.dp))
                    OutlinedButton(onClick = alVolver, modifier = Modifier.fillMaxWidth()) {
                        Text("Cerrar sesión")
                    }
                }

                is Estado.Fallo -> {
                    Resultado(titulo = "Autenticación fallida", detalle = estado.mensaje, error = true)
                    Spacer(Modifier.height(24.dp))
                    Button(onClick = alIniciarSesion, modifier = Modifier.fillMaxWidth()) {
                        Text("Intentar de nuevo")
                    }
                }
            }
        }
    }
}

@Composable
private fun Resultado(titulo: String, detalle: String, error: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (error) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                titulo,
                style = MaterialTheme.typography.titleMedium,
                color = if (error) MaterialTheme.colorScheme.onErrorContainer
                else MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                detalle,
                style = MaterialTheme.typography.bodyMedium,
                color = if (error) MaterialTheme.colorScheme.onErrorContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
