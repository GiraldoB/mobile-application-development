package co.edu.unal.reto12

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

private val Claro = lightColorScheme(primary = Color(0xFF37474F), onPrimary = Color.White)
private val Oscuro = darkColorScheme(primary = Color(0xFFB0BEC5), onPrimary = Color(0xFF1B1B1B))

class MainActivity : ComponentActivity() {

    private var estado by mutableStateOf<Estado>(Estado.Inicial)

    // Solo se guarda el estado aleatorio de la solicitud en curso, nunca credenciales ni tokens.
    private val preferencias by lazy { getSharedPreferences("oauth", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Oscuro else Claro) {
                LoginScreen(
                    estado = estado,
                    alIniciarSesion = ::abrirGitHub,
                    alVolver = { estado = Estado.Inicial },
                )
            }
        }
        if (savedInstanceState == null) procesarRetorno(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        procesarRetorno(intent)
    }

    private fun abrirGitHub() {
        if (BuildConfig.GITHUB_CLIENT_ID.isBlank() || BuildConfig.GITHUB_CLIENT_SECRET.isBlank()) {
            estado = Estado.Fallo("Faltan GITHUB_CLIENT_ID y GITHUB_CLIENT_SECRET en local.properties.")
            return
        }
        val solicitud = nuevoEstado()
        preferencias.edit { putString("estado", solicitud) }
        try {
            startActivity(Intent(Intent.ACTION_VIEW, urlAutorizacion(BuildConfig.GITHUB_CLIENT_ID, solicitud).toUri()))
        } catch (e: ActivityNotFoundException) {
            estado = Estado.Fallo("No hay un navegador para abrir GitHub.")
        }
    }

    /** Recibe reto12://callback?code=...&state=... cuando GitHub devuelve el control. */
    private fun procesarRetorno(intent: Intent?) {
        val uri: Uri = intent?.data ?: return
        if (uri.scheme != "reto12") return
        val esperado = preferencias.getString("estado", null)
        // El estado es de un solo uso.
        preferencias.edit { remove("estado") }
        val parametros = uri.queryParameterNames.associateWith { uri.getQueryParameter(it) }
        val codigo = try {
            codigoDeRetorno(parametros, esperado)
        } catch (e: AutenticacionFallida) {
            estado = Estado.Fallo(e.message ?: "No fue posible autenticarte.")
            return
        }
        estado = Estado.Verificando
        lifecycleScope.launch {
            estado = try {
                Estado.Exito(completarInicioSesion(codigo))
            } catch (e: Exception) {
                Estado.Fallo(e.message ?: "No fue posible completar el inicio de sesión.")
            }
        }
    }
}
