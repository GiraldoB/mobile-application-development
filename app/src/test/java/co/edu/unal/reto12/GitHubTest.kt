package co.edu.unal.reto12

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubTest {

    @Test
    fun urlAutorizacion_incluyeClienteRedireccionYEstado() {
        val url = urlAutorizacion("abc123", "xyz")
        assertTrue(url.startsWith("https://github.com/login/oauth/authorize?client_id=abc123"))
        assertTrue(url.contains("&redirect_uri=reto12%3A%2F%2Fcallback"))
        assertTrue(url.contains("&state=xyz"))
    }

    @Test
    fun nuevoEstado_esAleatorio() {
        assertEquals(32, nuevoEstado().length)
        assertNotEquals(nuevoEstado(), nuevoEstado())
    }

    @Test
    fun codigoDeRetorno_conEstadoCorrectoDevuelveElCodigo() {
        assertEquals("c0d1g0", codigoDeRetorno(mapOf("code" to "c0d1g0", "state" to "s1"), "s1"))
    }

    @Test
    fun codigoDeRetorno_conEstadoDistintoFalla() {
        assertThrows(AutenticacionFallida::class.java) {
            codigoDeRetorno(mapOf("code" to "c0d1g0", "state" to "otro"), "s1")
        }
    }

    @Test
    fun codigoDeRetorno_sinSolicitudPreviaFalla() {
        assertThrows(AutenticacionFallida::class.java) {
            codigoDeRetorno(mapOf("code" to "c0d1g0", "state" to "s1"), null)
        }
    }

    @Test
    fun codigoDeRetorno_siElUsuarioCancelaFallaConMensaje() {
        val error = assertThrows(AutenticacionFallida::class.java) {
            codigoDeRetorno(mapOf("error" to "access_denied", "state" to "s1"), "s1")
        }
        assertEquals("Cancelaste el acceso en GitHub.", error.message)
    }

    @Test
    fun parseToken_devuelveElToken() {
        assertEquals("gho_123", parseToken("""{"access_token":"gho_123","token_type":"bearer","scope":"read:user"}"""))
    }

    @Test
    fun parseToken_conCodigoVencidoFalla() {
        val error = assertThrows(AutenticacionFallida::class.java) {
            parseToken("""{"error":"bad_verification_code","error_description":"The code passed is incorrect or expired."}""")
        }
        assertEquals("The code passed is incorrect or expired.", error.message)
    }

    @Test
    fun parseUsuario_usaElLoginSiNoHayNombre() {
        assertEquals(Usuario("octocat", "The Octocat"), parseUsuario("""{"login":"octocat","name":"The Octocat"}"""))
        assertEquals(Usuario("octocat", "octocat"), parseUsuario("""{"login":"octocat","name":null}"""))
    }
}
