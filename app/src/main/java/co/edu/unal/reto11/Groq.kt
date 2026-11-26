package co.edu.unal.reto11

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Un mensaje del chat: del usuario o del asistente. */
data class Mensaje(val deUsuario: Boolean, val texto: String)

private const val SERVICIO = "https://api.groq.com/openai/v1/chat/completions"
const val MODELO = "openai/gpt-oss-120b"

// La app muestra texto plano, así que se pide que no use Markdown.
private const val INSTRUCCIONES =
    "Eres un asistente útil. Responde en español, de forma clara y breve, en texto plano sin formato Markdown."

/** Cuerpo de la petición: toda la conversación, para que el modelo tenga contexto. */
fun cuerpoPeticion(conversacion: List<Mensaje>): String {
    val mensajes = JSONArray().put(JSONObject().put("role", "system").put("content", INSTRUCCIONES))
    conversacion.forEach { mensaje ->
        mensajes.put(
            JSONObject()
                .put("role", if (mensaje.deUsuario) "user" else "assistant")
                .put("content", mensaje.texto)
        )
    }
    return JSONObject().put("model", MODELO).put("messages", mensajes).toString()
}

/** Extrae el texto de la primera opción de respuesta. */
fun parseRespuesta(json: String): String {
    val texto = JSONObject(json)
        .optJSONArray("choices")?.optJSONObject(0)
        ?.optJSONObject("message")?.optString("content")
    if (texto.isNullOrBlank()) throw IOException("El modelo no devolvió una respuesta.")
    return texto.trim()
}

/** Envía la conversación a Groq y devuelve la respuesta del modelo. */
suspend fun preguntar(conversacion: List<Mensaje>): String = withContext(Dispatchers.IO) {
    if (BuildConfig.GROQ_API_KEY.isBlank()) {
        throw IOException("Falta GROQ_API_KEY en local.properties.")
    }
    val conexion = URL(SERVICIO).openConnection() as HttpURLConnection
    try {
        conexion.requestMethod = "POST"
        conexion.connectTimeout = 10_000
        conexion.readTimeout = 60_000
        conexion.doOutput = true
        conexion.setRequestProperty("Content-Type", "application/json")
        conexion.setRequestProperty("Authorization", "Bearer ${BuildConfig.GROQ_API_KEY}")
        conexion.outputStream.use { it.write(cuerpoPeticion(conversacion).toByteArray()) }
        val codigo = conexion.responseCode
        if (codigo != HttpURLConnection.HTTP_OK) {
            val detalle = conexion.errorStream?.bufferedReader()?.use { it.readText() }
                ?.let { runCatching { JSONObject(it).getJSONObject("error").getString("message") }.getOrNull() }
            throw IOException("El servicio respondió $codigo" + (detalle?.let { ": $it" } ?: ""))
        }
        parseRespuesta(conexion.inputStream.bufferedReader().use { it.readText() })
    } finally {
        conexion.disconnect()
    }
}
