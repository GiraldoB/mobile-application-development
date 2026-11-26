package co.edu.unal.reto11

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun ChatScreen(modifier: Modifier = Modifier) {
    val mensajes = remember { mutableStateListOf<Mensaje>() }
    var texto by rememberSaveable { mutableStateOf("") }
    var cargando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var peticion by remember { mutableStateOf<Job?>(null) }
    val alcance = rememberCoroutineScope()
    val lista = rememberLazyListState()
    val foco = remember { FocusRequester() }

    // Abre el teclado al iniciar para poder escribir de una vez.
    LaunchedEffect(Unit) { foco.requestFocus() }

    LaunchedEffect(mensajes.size, cargando) {
        val total = mensajes.size + if (cargando) 1 else 0
        if (total > 0) lista.animateScrollToItem(total - 1)
    }

    fun enviar() {
        val pregunta = texto.trim()
        if (pregunta.isEmpty() || cargando) return
        mensajes += Mensaje(deUsuario = true, texto = pregunta)
        texto = ""
        error = null
        cargando = true
        peticion = alcance.launch {
            try {
                mensajes += Mensaje(deUsuario = false, texto = preguntar(mensajes.toList()))
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                // Se quita la pregunta fallida y se devuelve al campo para reintentar.
                mensajes.removeAt(mensajes.lastIndex)
                texto = pregunta
                error = e.message ?: "No fue posible contactar al modelo."
            } finally {
                cargando = false
            }
        }
    }

    fun nuevaConversacion() {
        peticion?.cancel()
        mensajes.clear()
        error = null
        texto = ""
        foco.requestFocus()
    }

    Scaffold(modifier = modifier) { relleno ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(relleno)
                .consumeWindowInsets(relleno)
                .imePadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Chat IA", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Groq · $MODELO",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (mensajes.isNotEmpty()) {
                    TextButton(onClick = { nuevaConversacion() }) { Text("Nueva conversación") }
                }
            }
            HorizontalDivider()

            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (mensajes.isEmpty() && !cargando) {
                    Text(
                        "Escribe una pregunta para empezar.",
                        modifier = Modifier.align(Alignment.Center).padding(32.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                LazyColumn(
                    state = lista,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(mensajes) { Burbuja(it) }
                    if (cargando) {
                        item {
                            Text(
                                "Escribiendo…",
                                modifier = Modifier.padding(start = 4.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            HorizontalDivider()
            error?.let {
                Text(
                    it,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = texto,
                    onValueChange = { texto = it },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(foco),
                    placeholder = { Text("Escribe un mensaje") },
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 4,
                )
                Spacer(Modifier.width(8.dp))
                Button(onClick = { enviar() }, enabled = !cargando && texto.isNotBlank()) {
                    Text("Enviar")
                }
            }
        }
    }
}

@Composable
private fun Burbuja(mensaje: Mensaje) {
    val usuario = mensaje.deUsuario
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (usuario) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Surface(
            // La esquina cercana al borde queda recta para indicar quién habla.
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (usuario) 16.dp else 4.dp,
                bottomEnd = if (usuario) 4.dp else 16.dp,
            ),
            color = if (usuario) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.widthIn(max = 300.dp),
        ) {
            SelectionContainer {
                Text(
                    mensaje.texto,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (usuario) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
