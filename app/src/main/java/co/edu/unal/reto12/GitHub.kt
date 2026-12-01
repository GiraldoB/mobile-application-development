package co.edu.unal.reto12

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.SecureRandom

/** Datos públicos del usuario que GitHub devuelve tras autenticarlo. */
data class Usuario(val login: String, val nombre: String)

/** Error con un mensaje para mostrar como "autenticación fallida". */
class AutenticacionFallida(mensaje: String) : Exception(mensaje)

const val REDIRECCION = "reto12://callback"

private fun codificar(valor: String) = URLEncoder.encode(valor, "UTF-8")

/** Valor aleatorio que viaja a GitHub y debe volver igual, para descartar respuestas ajenas. */
fun nuevoEstado(): String {
    val bytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
    return bytes.joinToString("") { "%02x".format(it) }
}

/** Página de GitHub donde el usuario escribe sus credenciales (la app nunca las ve). */
fun urlAutorizacion(clientId: String, estado: String): String =
    "https://github.com/login/oauth/authorize" +
        "?client_id=${codificar(clientId)}" +
        "&redirect_uri=${codificar(REDIRECCION)}" +
        "&scope=read:user" +
        "&state=${codificar(estado)}" +
        "&allow_signup=false"

/**
 * Valida los parámetros con los que GitHub regresa a la app y devuelve el código de autorización.
 * Falla si el usuario canceló, si GitHub reportó un error o si el estado no coincide.
 */
fun codigoDeRetorno(parametros: Map<String, String?>, estadoEsperado: String?): String {
    parametros["error"]?.let { error ->
        throw AutenticacionFallida(
            if (error == "access_denied") "Cancelaste el acceso en GitHub."
            else parametros["error_description"] ?: error
        )
    }
    if (estadoEsperado == null || parametros["state"] != estadoEsperado) {
        throw AutenticacionFallida("La respuesta no corresponde a esta solicitud de inicio de sesión.")
    }
    return parametros["code"]?.takeIf { it.isNotBlank() }
        ?: throw AutenticacionFallida("GitHub no devolvió un código de autorización.")
}

fun parseToken(json: String): String {
    val respuesta = JSONObject(json)
    respuesta.optString("error").takeIf { it.isNotEmpty() }?.let { error ->
        throw AutenticacionFallida(respuesta.optString("error_description").ifEmpty { error })
    }
    return respuesta.optString("access_token").takeIf { it.isNotEmpty() }
        ?: throw AutenticacionFallida("GitHub no entregó un token de acceso.")
}

fun parseUsuario(json: String): Usuario {
    val respuesta = JSONObject(json)
    val login = respuesta.optString("login")
    // name es null cuando el usuario no lo configuró en su perfil.
    val nombre = if (respuesta.isNull("name")) login else respuesta.optString("name").ifBlank { login }
    return Usuario(login = login, nombre = nombre)
}

private fun leer(conexion: HttpURLConnection): String {
    val codigo = conexion.responseCode
    if (codigo != HttpURLConnection.HTTP_OK) throw IOException("GitHub respondió $codigo")
    return conexion.inputStream.bufferedReader().use { it.readText() }
}

/** Cambia el código de autorización por un token de acceso. */
private fun pedirToken(codigo: String): String {
    val conexion = URL("https://github.com/login/oauth/access_token").openConnection() as HttpURLConnection
    try {
        conexion.requestMethod = "POST"
        conexion.connectTimeout = 10_000
        conexion.readTimeout = 15_000
        conexion.doOutput = true
        conexion.setRequestProperty("Accept", "application/json")
        conexion.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        val cuerpo = "client_id=${codificar(BuildConfig.GITHUB_CLIENT_ID)}" +
            "&client_secret=${codificar(BuildConfig.GITHUB_CLIENT_SECRET)}" +
            "&code=${codificar(codigo)}" +
            "&redirect_uri=${codificar(REDIRECCION)}"
        conexion.outputStream.use { it.write(cuerpo.toByteArray()) }
        return parseToken(leer(conexion))
    } finally {
        conexion.disconnect()
    }
}

private fun pedirUsuario(token: String): Usuario {
    val conexion = URL("https://api.github.com/user").openConnection() as HttpURLConnection
    try {
        conexion.connectTimeout = 10_000
        conexion.readTimeout = 15_000
        conexion.setRequestProperty("Accept", "application/vnd.github+json")
        conexion.setRequestProperty("Authorization", "Bearer $token")
        return parseUsuario(leer(conexion))
    } finally {
        conexion.disconnect()
    }
}

/** Completa el inicio de sesión: código → token → datos del usuario. El token no se guarda. */
suspend fun completarInicioSesion(codigo: String): Usuario = withContext(Dispatchers.IO) {
    pedirUsuario(pedirToken(codigo))
}
