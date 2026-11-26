package co.edu.unal.reto11

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class GroqTest {

    @Test
    fun cuerpoPeticion_enviaLaConversacionConSusRoles() {
        val cuerpo = JSONObject(cuerpoPeticion(listOf(Mensaje(true, "Hola"), Mensaje(false, "¡Hola!"))))
        val mensajes = cuerpo.getJSONArray("messages")
        assertEquals(MODELO, cuerpo.getString("model"))
        assertEquals(3, mensajes.length())
        assertEquals("system", mensajes.getJSONObject(0).getString("role"))
        assertEquals("user", mensajes.getJSONObject(1).getString("role"))
        assertEquals("Hola", mensajes.getJSONObject(1).getString("content"))
        assertEquals("assistant", mensajes.getJSONObject(2).getString("role"))
        assertEquals("¡Hola!", mensajes.getJSONObject(2).getString("content"))
    }

    @Test
    fun parseRespuesta_tomaElContenidoDeLaPrimeraOpcion() {
        val json = """{"choices":[{"index":0,"message":{"role":"assistant","content":" Bogotá es la capital. "}}]}"""
        assertEquals("Bogotá es la capital.", parseRespuesta(json))
    }

    @Test(expected = IOException::class)
    fun parseRespuesta_sinOpcionesFalla() {
        parseRespuesta("""{"choices":[]}""")
    }
}
