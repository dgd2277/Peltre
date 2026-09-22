package com.example.seguuuro

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.seguuuro.ui.theme.SeguuuroTheme
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

data class Registro(
    val id: String,
    val fecha: String,
    val monto: Double
)

data class ElementoControl(
    val id: String,
    val nombre: String,
    val tipo: String,
    val icono: String,
    val fechaCaducidad: String?,
    val registros: List<Registro>
)

private val formatoFecha = DateTimeFormatter
    .ofPattern("dd/MM/uuuu")
    .withResolverStyle(ResolverStyle.STRICT)

private fun convertirFecha(fecha: String): LocalDate? =
    runCatching { LocalDate.parse(fecha, formatoFecha) }.getOrNull()

private fun ordenarRegistros(registros: List<Registro>): List<Registro> =
    registros.sortedBy { convertirFecha(it.fecha) ?: LocalDate.MAX }

private object AlmacenamientoLocal {
    private const val PREFERENCIAS = "datos_mis_controles"
    private const val CLAVE_ELEMENTOS = "elementos"

    fun cargar(context: Context): List<ElementoControl> {
        val texto = context
            .getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE)
            .getString(CLAVE_ELEMENTOS, null)
            ?: return emptyList()

        return convertirDesdeJson(texto) ?: emptyList()
    }

    fun guardar(context: Context, elementos: List<ElementoControl>) {
        val texto = convertirAJson(elementos, formatoLegible = false)

        context
            .getSharedPreferences(PREFERENCIAS, Context.MODE_PRIVATE)
            .edit()
            .putString(CLAVE_ELEMENTOS, texto)
            .apply()
    }

    fun crearCopia(elementos: List<ElementoControl>): String =
        convertirAJson(elementos, formatoLegible = true)

    fun leerCopia(texto: String): List<ElementoControl>? =
        convertirDesdeJson(texto)

    private fun convertirAJson(
        elementos: List<ElementoControl>,
        formatoLegible: Boolean
    ): String {
        val arrayElementos = JSONArray()

        elementos.forEach { elemento ->
            val arrayRegistros = JSONArray()

            elemento.registros.forEach { registro ->
                arrayRegistros.put(
                    JSONObject()
                        .put("id", registro.id)
                        .put("fecha", registro.fecha)
                        .put("monto", registro.monto)
                )
            }

            arrayElementos.put(
                JSONObject()
                    .put("id", elemento.id)
                    .put("nombre", elemento.nombre)
                    .put("tipo", elemento.tipo)
                    .put("icono", elemento.icono)
                    .put(
                        "fechaCaducidad",
                        elemento.fechaCaducidad ?: JSONObject.NULL
                    )
                    .put("registros", arrayRegistros)
            )
        }

        val copia = JSONObject()
            .put("version", 2)
            .put("elementos", arrayElementos)

        return if (formatoLegible) copia.toString(2) else copia.toString()
    }

    private fun convertirDesdeJson(texto: String): List<ElementoControl>? =
        runCatching {
            val contenido = texto.trim()
            val arrayElementos = if (contenido.startsWith("[")) {
                // Compatibilidad con datos guardados por la versión anterior.
                JSONArray(contenido)
            } else {
                JSONObject(contenido).getJSONArray("elementos")
            }

            buildList {
                for (i in 0 until arrayElementos.length()) {
                    val objetoElemento = arrayElementos.getJSONObject(i)
                    val arrayRegistros = objetoElemento.getJSONArray("registros")

                    val registros = buildList {
                        for (j in 0 until arrayRegistros.length()) {
                            val objetoRegistro = arrayRegistros.getJSONObject(j)
                            add(
                                Registro(
                                    id = objetoRegistro.getString("id"),
                                    fecha = objetoRegistro.getString("fecha"),
                                    monto = objetoRegistro.getDouble("monto")
                                )
                            )
                        }
                    }

                    add(
                        ElementoControl(
                            id = objetoElemento.getString("id"),
                            nombre = objetoElemento.getString("nombre"),
                            tipo = objetoElemento.getString("tipo"),
                            icono = objetoElemento.getString("icono"),
                            fechaCaducidad = objetoElemento
                                .optString("fechaCaducidad")
                                .takeIf { it.isNotBlank() && it != "null" },
                            registros = ordenarRegistros(registros)
                        )
                    )
                }
            }
        }.getOrNull()
}

private const val CANAL_CADUCIDADES = "caducidad_seguros"
private const val ETIQUETA_CADUCIDADES = "recordatorios_caducidad"

private object ProgramadorNotificaciones {
    fun sincronizar(context: Context, elementos: List<ElementoControl>) {
        val gestor = WorkManager.getInstance(context)
        gestor.cancelAllWorkByTag(ETIQUETA_CADUCIDADES)

        elementos.forEach { elemento ->
            programarElemento(context, elemento)
        }
    }

    private fun programarElemento(
        context: Context,
        elemento: ElementoControl
    ) {
        val caducidad = elemento.fechaCaducidad
            ?.let(::convertirFecha)
            ?: return

        if (!caducidad.isAfter(LocalDate.now())) return

        val avisos = listOf(
            Triple("dos_meses", caducidad.minusMonths(2), "2 meses"),
            Triple("un_mes", caducidad.minusMonths(1), "1 mes"),
            Triple("una_semana", caducidad.minusWeeks(1), "1 semana")
        )

        avisos.forEach { (clave, fechaAviso, plazo) ->
            val momentoAviso = fechaAviso
                .atTime(9, 0)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()

            val retraso = momentoAviso - System.currentTimeMillis()
            if (retraso <= 0) return@forEach

            val datos = workDataOf(
                "elementoId" to elemento.id,
                "nombre" to elemento.nombre,
                "fechaCaducidad" to caducidad.format(formatoFecha),
                "plazo" to plazo,
                "clave" to clave
            )

            val solicitud = OneTimeWorkRequestBuilder<RecordatorioCaducidadWorker>()
                .setInitialDelay(retraso, TimeUnit.MILLISECONDS)
                .setInputData(datos)
                .addTag(ETIQUETA_CADUCIDADES)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "caducidad_${elemento.id}_$clave",
                ExistingWorkPolicy.REPLACE,
                solicitud
            )
        }
    }
}

class RecordatorioCaducidadWorker(
    context: Context,
    parametros: WorkerParameters
) : Worker(context, parametros) {

    override fun doWork(): Result {
        crearCanalNotificaciones()

        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.success()
        }

        val elementoId = inputData.getString("elementoId") ?: return Result.success()
        val nombre = inputData.getString("nombre") ?: "Seguro"
        val fechaCaducidad = inputData.getString("fechaCaducidad") ?: ""
        val plazo = inputData.getString("plazo") ?: "poco tiempo"
        val clave = inputData.getString("clave") ?: "aviso"

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("elementoId", elementoId)
        }

        val intentPendiente = PendingIntent.getActivity(
            applicationContext,
            "$elementoId-$clave".hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val mensaje = "$nombre caduca el $fechaCaducidad. Quedan $plazo."
        val notificacion = NotificationCompat.Builder(
            applicationContext,
            CANAL_CADUCIDADES
        )
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Seguro próximo a caducar")
            .setContentText(mensaje)
            .setStyle(NotificationCompat.BigTextStyle().bigText(mensaje))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(intentPendiente)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat
            .from(applicationContext)
            .notify("$elementoId-$clave".hashCode(), notificacion)

        return Result.success()
    }

    private fun crearCanalNotificaciones() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CANAL_CADUCIDADES,
                "Caducidad de seguros",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avisos antes de que caduquen los seguros"
            }

            val gestor = applicationContext.getSystemService(NotificationManager::class.java)
            gestor.createNotificationChannel(canal)
        }
    }
}

@Composable
private fun SolicitarPermisoNotificaciones(necesario: Boolean) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

    val context = LocalContext.current
    val solicitarPermiso = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (!concedido) {
            Toast.makeText(
                context,
                "Sin permiso no se podrán mostrar los avisos",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    LaunchedEffect(necesario) {
        if (
            necesario &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            solicitarPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val elementoInicialId = intent.getStringExtra("elementoId")

        setContent {
            SeguuuroTheme {
                AplicacionEditable(elementoInicialId)
            }
        }
    }
}

@Composable
fun AplicacionEditable(elementoInicialId: String? = null) {
    val context = LocalContext.current
    var elementos by remember {
        mutableStateOf(AlmacenamientoLocal.cargar(context))
    }
    var elementoSeleccionadoId by rememberSaveable {
        mutableStateOf(elementoInicialId)
    }

    fun guardarElementos(nuevosElementos: List<ElementoControl>) {
        elementos = nuevosElementos
        AlmacenamientoLocal.guardar(context, nuevosElementos)
        ProgramadorNotificaciones.sincronizar(context, nuevosElementos)
    }

    LaunchedEffect(Unit) {
        ProgramadorNotificaciones.sincronizar(context, elementos)
    }

    SolicitarPermisoNotificaciones(
        necesario = elementos.any { it.fechaCaducidad != null }
    )

    val elementoSeleccionado = elementos.find {
        it.id == elementoSeleccionadoId
    }

    if (elementoSeleccionado == null) {
        PantallaPrincipal(
            elementos = elementos,
            onAbrir = { elementoSeleccionadoId = it.id },
            onGuardarElemento = { elementoGuardado ->
                val yaExiste = elementos.any { it.id == elementoGuardado.id }
                val nuevosElementos = if (yaExiste) {
                    elementos.map {
                        if (it.id == elementoGuardado.id) elementoGuardado else it
                    }
                } else {
                    elementos + elementoGuardado
                }
                guardarElementos(nuevosElementos)
            },
            onEliminarElemento = { elemento ->
                guardarElementos(elementos.filterNot { it.id == elemento.id })
            },
            onImportarElementos = { elementosImportados ->
                elementoSeleccionadoId = null
                guardarElementos(elementosImportados)
            }
        )
    } else {
        BackHandler {
            elementoSeleccionadoId = null
        }

        PantallaDetalle(
            elemento = elementoSeleccionado,
            onVolver = { elementoSeleccionadoId = null },
            onGuardarElemento = { elementoEditado ->
                guardarElementos(
                    elementos.map {
                        if (it.id == elementoEditado.id) elementoEditado else it
                    }
                )
            },
            onGuardarRegistro = { registroGuardado ->
                val registroYaExiste = elementoSeleccionado.registros.any {
                    it.id == registroGuardado.id
                }

                val nuevosRegistros = if (registroYaExiste) {
                    elementoSeleccionado.registros.map {
                        if (it.id == registroGuardado.id) registroGuardado else it
                    }
                } else {
                    elementoSeleccionado.registros + registroGuardado
                }

                val elementoActualizado = elementoSeleccionado.copy(
                    registros = ordenarRegistros(nuevosRegistros)
                )

                guardarElementos(
                    elementos.map {
                        if (it.id == elementoActualizado.id) elementoActualizado else it
                    }
                )
            },
            onEliminarRegistro = { registro ->
                val elementoActualizado = elementoSeleccionado.copy(
                    registros = elementoSeleccionado.registros.filterNot {
                        it.id == registro.id
                    }
                )

                guardarElementos(
                    elementos.map {
                        if (it.id == elementoActualizado.id) elementoActualizado else it
                    }
                )
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaPrincipal(
    elementos: List<ElementoControl>,
    onAbrir: (ElementoControl) -> Unit,
    onGuardarElemento: (ElementoControl) -> Unit,
    onEliminarElemento: (ElementoControl) -> Unit,
    onImportarElementos: (List<ElementoControl>) -> Unit
) {
    val context = LocalContext.current
    var mostrarEditor by remember { mutableStateOf(false) }
    var elementoEditando by remember { mutableStateOf<ElementoControl?>(null) }
    var elementoEliminando by remember { mutableStateOf<ElementoControl?>(null) }
    var mostrarMenuDatos by remember { mutableStateOf(false) }
    var importacionPendiente by remember {
        mutableStateOf<List<ElementoControl>?>(null)
    }

    val exportarCopia = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val guardadoCorrecto = runCatching {
                val salida = context.contentResolver.openOutputStream(uri)
                    ?: error("No se pudo abrir el archivo")
                salida.bufferedWriter(Charsets.UTF_8).use { escritor ->
                    escritor.write(AlmacenamientoLocal.crearCopia(elementos))
                }
            }.isSuccess

            Toast.makeText(
                context,
                if (guardadoCorrecto) "Copia guardada" else "No se pudo guardar la copia",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val importarCopia = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val elementosLeidos = runCatching {
                val entrada = context.contentResolver.openInputStream(uri)
                    ?: error("No se pudo abrir el archivo")
                val texto = entrada.bufferedReader(Charsets.UTF_8).use {
                    it.readText()
                }
                AlmacenamientoLocal.leerCopia(texto)
                    ?: error("Copia no válida")
            }.getOrNull()

            if (elementosLeidos == null) {
                Toast.makeText(
                    context,
                    "El archivo no es una copia válida",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                importacionPendiente = elementosLeidos
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mis controles") },
                actions = {
                    TextButton(
                        onClick = {
                            elementoEditando = null
                            mostrarEditor = true
                        }
                    ) {
                        Text("+ Añadir")
                    }

                    Box {
                        TextButton(
                            onClick = { mostrarMenuDatos = true }
                        ) {
                            Text("Datos")
                        }

                        DropdownMenu(
                            expanded = mostrarMenuDatos,
                            onDismissRequest = { mostrarMenuDatos = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Guardar copia") },
                                onClick = {
                                    mostrarMenuDatos = false
                                    exportarCopia.launch(
                                        "mis_controles_${LocalDate.now()}.json"
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Importar copia") },
                                onClick = {
                                    mostrarMenuDatos = false
                                    importarCopia.launch(
                                        arrayOf("application/json", "text/plain")
                                    )
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { espacioInterior ->
        if (elementos.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(espacioInterior)
                    .padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Aún no has añadido ninguna casa, coche o categoría.",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                TextButton(
                    onClick = {
                        elementoEditando = null
                        mostrarEditor = true
                    }
                ) {
                    Text("Añadir el primero")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(espacioInterior),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(elementos, key = { it.id }) { elemento ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onAbrir(elemento) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(elemento.icono, fontSize = 30.sp)
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(
                                        elemento.nombre,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        elemento.tipo,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        "${elemento.registros.size} registros",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    elemento.fechaCaducidad?.let { caducidad ->
                                        Text(
                                            "Caduca: $caducidad · " +
                                                    textoTiempoRestante(caducidad),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colorEstadoCaducidad(caducidad)
                                        )
                                    }
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                TextButton(
                                    onClick = {
                                        elementoEditando = elemento
                                        mostrarEditor = true
                                    }
                                ) {
                                    Text("Editar")
                                }
                                TextButton(
                                    onClick = { elementoEliminando = elemento }
                                ) {
                                    Text("Borrar")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (mostrarEditor) {
        DialogoElemento(
            elemento = elementoEditando,
            onCerrar = { mostrarEditor = false },
            onGuardar = {
                onGuardarElemento(it)
                mostrarEditor = false
            }
        )
    }

    elementoEliminando?.let { elemento ->
        AlertDialog(
            onDismissRequest = { elementoEliminando = null },
            title = { Text("¿Borrar ${elemento.nombre}?") },
            text = {
                Text("También se borrarán todas sus fechas e importes.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEliminarElemento(elemento)
                        elementoEliminando = null
                    }
                ) {
                    Text("Borrar")
                }
            },
            dismissButton = {
                TextButton(onClick = { elementoEliminando = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    importacionPendiente?.let { elementosImportados ->
        AlertDialog(
            onDismissRequest = { importacionPendiente = null },
            title = { Text("¿Importar esta copia?") },
            text = {
                Text(
                    "Se sustituirán los datos actuales por " +
                            "${elementosImportados.size} elementos de la copia."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onImportarElementos(elementosImportados)
                        importacionPendiente = null
                        Toast.makeText(
                            context,
                            "Copia importada",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                ) {
                    Text("Importar")
                }
            },
            dismissButton = {
                TextButton(onClick = { importacionPendiente = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaDetalle(
    elemento: ElementoControl,
    onVolver: () -> Unit,
    onGuardarElemento: (ElementoControl) -> Unit,
    onGuardarRegistro: (Registro) -> Unit,
    onEliminarRegistro: (Registro) -> Unit
) {
    val context = LocalContext.current
    var mostrarEditorElemento by remember { mutableStateOf(false) }
    var mostrarEditorRegistro by remember { mutableStateOf(false) }
    var registroEditando by remember { mutableStateOf<Registro?>(null) }
    var registroEliminando by remember { mutableStateOf<Registro?>(null) }

    val exportarCsv = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val guardadoCorrecto = runCatching {
                val salida = context.contentResolver.openOutputStream(uri)
                    ?: error("No se pudo abrir el archivo")
                salida.bufferedWriter(Charsets.UTF_8).use { escritor ->
                    escritor.write(crearCsv(elemento))
                }
            }.isSuccess

            Toast.makeText(
                context,
                if (guardadoCorrecto) "CSV guardado" else "No se pudo guardar el CSV",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    TextButton(onClick = onVolver) {
                        Text("‹ Volver")
                    }
                },
                title = { Text(elemento.nombre) },
                actions = {
                    TextButton(onClick = { mostrarEditorElemento = true }) {
                        Text("Editar")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    registroEditando = null
                    mostrarEditorRegistro = true
                }
            ) {
                Text("+", fontSize = 24.sp)
            }
        }
    ) { espacioInterior ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(espacioInterior)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                elemento.tipo,
                style = MaterialTheme.typography.titleLarge
            )

            elemento.fechaCaducidad?.let { caducidad ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Fecha de caducidad",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            caducidad,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            textoTiempoRestante(caducidad),
                            color = colorEstadoCaducidad(caducidad)
                        )
                        Text(
                            "Avisos: 2 meses, 1 mes y 1 semana antes",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            TextButton(
                onClick = {
                    exportarCsv.launch(
                        "${nombreArchivoSeguro(elemento.nombre)}.csv"
                    )
                },
                enabled = elemento.registros.isNotEmpty()
            ) {
                Text("Exportar tabla CSV")
            }

            Text(
                "Evolución del importe",
                style = MaterialTheme.typography.titleMedium
            )

            Card(modifier = Modifier.fillMaxWidth()) {
                if (elemento.registros.isEmpty()) {
                    Text(
                        "Pulsa + para añadir la primera fecha y su importe.",
                        modifier = Modifier.padding(24.dp)
                    )
                } else {
                    GraficaImportes(
                        registros = elemento.registros,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .padding(16.dp)
                    )
                }
            }

            Text(
                "Historial",
                style = MaterialTheme.typography.titleMedium
            )

            if (elemento.registros.isNotEmpty()) {
                TablaRegistrosEditable(
                    registros = elemento.registros,
                    onEditar = {
                        registroEditando = it
                        mostrarEditorRegistro = true
                    },
                    onEliminar = { registroEliminando = it }
                )
            }

            Spacer(modifier = Modifier.height(72.dp))
        }
    }

    if (mostrarEditorElemento) {
        DialogoElemento(
            elemento = elemento,
            onCerrar = { mostrarEditorElemento = false },
            onGuardar = {
                onGuardarElemento(it)
                mostrarEditorElemento = false
            }
        )
    }

    if (mostrarEditorRegistro) {
        DialogoRegistro(
            registro = registroEditando,
            onCerrar = { mostrarEditorRegistro = false },
            onGuardar = {
                onGuardarRegistro(it)
                mostrarEditorRegistro = false
            }
        )
    }

    registroEliminando?.let { registro ->
        AlertDialog(
            onDismissRequest = { registroEliminando = null },
            title = { Text("¿Borrar este registro?") },
            text = {
                Text(
                    "${registro.fecha} · ${formatearImporte(registro.monto)}"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEliminarRegistro(registro)
                        registroEliminando = null
                    }
                ) {
                    Text("Borrar")
                }
            },
            dismissButton = {
                TextButton(onClick = { registroEliminando = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun DialogoElemento(
    elemento: ElementoControl?,
    onCerrar: () -> Unit,
    onGuardar: (ElementoControl) -> Unit
) {
    var nombre by remember { mutableStateOf(elemento?.nombre ?: "") }
    var tipo by remember { mutableStateOf(elemento?.tipo ?: "") }
    var icono by remember { mutableStateOf(elemento?.icono ?: "📌") }
    var fechaCaducidad by remember {
        mutableStateOf(elemento?.fechaCaducidad ?: "")
    }
    var mostrarError by remember { mutableStateOf(false) }
    val caducidadValida = fechaCaducidad.isBlank() ||
            convertirFecha(fechaCaducidad.trim()) != null

    AlertDialog(
        onDismissRequest = onCerrar,
        title = {
            Text(if (elemento == null) "Nuevo elemento" else "Editar elemento")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre") },
                    placeholder = { Text("Ej.: Casa de Madrid") },
                    isError = mostrarError && nombre.isBlank(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = tipo,
                    onValueChange = { tipo = it },
                    label = { Text("Tipo o categoría") },
                    placeholder = { Text("Ej.: Vivienda") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = icono,
                    onValueChange = { icono = it },
                    label = { Text("Icono") },
                    placeholder = { Text("🏠") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = fechaCaducidad,
                    onValueChange = { fechaCaducidad = it },
                    label = { Text("Caducidad del seguro (opcional)") },
                    placeholder = { Text("dd/mm/aaaa") },
                    isError = mostrarError && !caducidadValida,
                    singleLine = true
                )
                if (mostrarError && nombre.isBlank()) {
                    Text(
                        "Escribe un nombre.",
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (mostrarError && !caducidadValida) {
                    Text(
                        "Usa una fecha válida con formato dd/mm/aaaa.",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (nombre.isBlank() || !caducidadValida) {
                        mostrarError = true
                    } else {
                        onGuardar(
                            elemento?.copy(
                                nombre = nombre.trim(),
                                tipo = tipo.trim().ifBlank { "Sin categoría" },
                                icono = icono.trim().ifBlank { "📌" },
                                fechaCaducidad = fechaCaducidad
                                    .trim()
                                    .takeIf { it.isNotBlank() }
                            ) ?: ElementoControl(
                                id = UUID.randomUUID().toString(),
                                nombre = nombre.trim(),
                                tipo = tipo.trim().ifBlank { "Sin categoría" },
                                icono = icono.trim().ifBlank { "📌" },
                                fechaCaducidad = fechaCaducidad
                                    .trim()
                                    .takeIf { it.isNotBlank() },
                                registros = emptyList()
                            )
                        )
                    }
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun DialogoRegistro(
    registro: Registro?,
    onCerrar: () -> Unit,
    onGuardar: (Registro) -> Unit
) {
    var fecha by remember {
        mutableStateOf(
            registro?.fecha ?: LocalDate.now().format(formatoFecha)
        )
    }
    var montoTexto by remember {
        mutableStateOf(registro?.monto?.toString()?.replace('.', ',') ?: "")
    }
    var mostrarErrores by remember { mutableStateOf(false) }

    val fechaValida = convertirFecha(fecha.trim()) != null
    val monto = montoTexto.trim().replace(',', '.').toDoubleOrNull()
    val montoValido = monto != null && monto > 0

    AlertDialog(
        onDismissRequest = onCerrar,
        title = {
            Text(if (registro == null) "Nuevo importe" else "Editar importe")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = fecha,
                    onValueChange = { fecha = it },
                    label = { Text("Fecha") },
                    placeholder = { Text("dd/mm/aaaa") },
                    isError = mostrarErrores && !fechaValida,
                    singleLine = true
                )
                OutlinedTextField(
                    value = montoTexto,
                    onValueChange = { montoTexto = it },
                    label = { Text("Importe en euros") },
                    placeholder = { Text("Ej.: 75,40") },
                    isError = mostrarErrores && !montoValido,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal
                    ),
                    singleLine = true
                )
                if (mostrarErrores && !fechaValida) {
                    Text(
                        "Usa una fecha válida con formato dd/mm/aaaa.",
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (mostrarErrores && !montoValido) {
                    Text(
                        "Introduce un importe superior a cero.",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (fechaValida && montoValido) {
                        onGuardar(
                            registro?.copy(
                                fecha = fecha.trim(),
                                monto = monto!!
                            ) ?: Registro(
                                id = UUID.randomUUID().toString(),
                                fecha = fecha.trim(),
                                monto = monto!!
                            )
                        )
                    } else {
                        mostrarErrores = true
                    }
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun TablaRegistrosEditable(
    registros: List<Registro>,
    onEditar: (Registro) -> Unit,
    onEliminar: (Registro) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .padding(14.dp)
            ) {
                Text(
                    "Fecha",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    "Importe",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.width(72.dp))
            }

            registros.forEachIndexed { indice, registro ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(registro.fecha, modifier = Modifier.weight(1f))
                    Text(
                        formatearImporte(registro.monto),
                        modifier = Modifier.weight(1f)
                    )
                    Column(
                        modifier = Modifier.width(72.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        TextButton(
                            onClick = { onEditar(registro) },
                            contentPadding = PaddingValues(horizontal = 2.dp)
                        ) {
                            Text("Editar", fontSize = 11.sp)
                        }
                        TextButton(
                            onClick = { onEliminar(registro) },
                            contentPadding = PaddingValues(horizontal = 2.dp)
                        ) {
                            Text("Borrar", fontSize = 11.sp)
                        }
                    }
                }

                if (indice < registros.lastIndex) {
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
fun GraficaImportes(
    registros: List<Registro>,
    modifier: Modifier = Modifier
) {
    val registrosOrdenados = ordenarRegistros(registros)
    val colorLinea = MaterialTheme.colorScheme.primary
    val colorRejilla = MaterialTheme.colorScheme.outlineVariant
    val importeMayor = registrosOrdenados.maxOfOrNull { it.monto } ?: 1.0
    val maximoEje = calcularMaximoEje(importeMayor)
    val valoresEje = (0..4).map { posicion ->
        maximoEje - maximoEje * posicion / 4
    }
    val indicesFechas = indicesParaEjeHorizontal(registrosOrdenados.size)

    Column(modifier = modifier) {
        Text(
            "Importe (€)",
            style = MaterialTheme.typography.labelMedium
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(
                modifier = Modifier
                    .width(58.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                valoresEje.forEach { valor ->
                    Text(
                        formatearValorEje(valor),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val margenHorizontal = 8.dp.toPx()
                val anchoGrafica = size.width - margenHorizontal * 2
                val altoGrafica = size.height

                for (i in 0..4) {
                    val y = altoGrafica * i / 4
                    drawLine(
                        color = colorRejilla,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 2f
                    )
                }

                drawLine(
                    color = colorRejilla,
                    start = Offset(0f, 0f),
                    end = Offset(0f, size.height),
                    strokeWidth = 3f
                )

                val puntos = registrosOrdenados.mapIndexed { indice, registro ->
                    val x = if (registrosOrdenados.size > 1) {
                        margenHorizontal +
                                anchoGrafica * indice / (registrosOrdenados.size - 1)
                    } else {
                        size.width / 2
                    }

                    val y = size.height -
                            (registro.monto / maximoEje * altoGrafica).toFloat()

                    Offset(x, y)
                }

                for (i in 0 until puntos.lastIndex) {
                    drawLine(
                        color = colorLinea,
                        start = puntos[i],
                        end = puntos[i + 1],
                        strokeWidth = 6f
                    )
                }

                puntos.forEach { punto ->
                    drawCircle(
                        color = colorLinea,
                        radius = 9f,
                        center = punto
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Spacer(modifier = Modifier.width(66.dp))
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                indicesFechas.forEach { indice ->
                    Text(
                        fechaCorta(registrosOrdenados[indice].fecha),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp
                    )
                }
            }
        }

        Text(
            "Fecha",
            modifier = Modifier.align(Alignment.CenterHorizontally),
            style = MaterialTheme.typography.labelMedium
        )
    }
}

private fun calcularMaximoEje(importeMayor: Double): Double {
    if (importeMayor <= 0) return 1.0

    val pasoSinRedondear = importeMayor / 4
    val potencia = 10.0.pow(floor(log10(pasoSinRedondear)))
    val pasoRedondeado = ceil(pasoSinRedondear / potencia) * potencia
    return pasoRedondeado * 4
}

private fun indicesParaEjeHorizontal(cantidad: Int): List<Int> = when {
    cantidad <= 0 -> emptyList()
    cantidad <= 4 -> (0 until cantidad).toList()
    else -> listOf(
        0,
        (cantidad - 1) / 3,
        2 * (cantidad - 1) / 3,
        cantidad - 1
    ).distinct()
}

private fun fechaCorta(fecha: String): String {
    val fechaConvertida = convertirFecha(fecha) ?: return fecha
    return fechaConvertida.format(DateTimeFormatter.ofPattern("dd/MM/yy"))
}

private fun diasHasta(fecha: String): Long? {
    val caducidad = convertirFecha(fecha) ?: return null
    return ChronoUnit.DAYS.between(LocalDate.now(), caducidad)
}

private fun textoTiempoRestante(fecha: String): String {
    val dias = diasHasta(fecha) ?: return "Fecha no válida"
    return when {
        dias < -1 -> "Caducó hace ${-dias} días"
        dias == -1L -> "Caducó ayer"
        dias == 0L -> "Caduca hoy"
        dias == 1L -> "Caduca mañana"
        else -> "Quedan $dias días"
    }
}

@Composable
private fun colorEstadoCaducidad(fecha: String): Color {
    val dias = diasHasta(fecha)
        ?: return MaterialTheme.colorScheme.onSurfaceVariant

    return when {
        dias <= 7 -> MaterialTheme.colorScheme.error
        dias <= 60 -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

private fun formatearValorEje(valor: Double): String = when {
    valor >= 100 -> String.format(Locale("es", "ES"), "%.0f €", valor)
    valor >= 10 -> String.format(Locale("es", "ES"), "%.1f €", valor)
    else -> String.format(Locale("es", "ES"), "%.2f €", valor)
}

private fun formatearImporte(monto: Double): String =
    String.format(Locale("es", "ES"), "%.2f €", monto)

private fun crearCsv(elemento: ElementoControl): String = buildString {
    // La marca UTF-8 y sep=; facilitan la apertura correcta en Excel en español.
    append('\uFEFF')
    appendLine("sep=;")
    appendLine("Elemento;${escaparCsv(elemento.nombre)}")
    appendLine("Categoría;${escaparCsv(elemento.tipo)}")
    appendLine(
        "Caducidad;${escaparCsv(elemento.fechaCaducidad ?: "Sin fecha")}"
    )
    appendLine()
    appendLine("Fecha;Importe (€)")

    ordenarRegistros(elemento.registros).forEach { registro ->
        val importe = String.format(Locale("es", "ES"), "%.2f", registro.monto)
        appendLine("${escaparCsv(registro.fecha)};$importe")
    }
}

private fun escaparCsv(texto: String): String =
    "\"${texto.replace("\"", "\"\"")}\""

private fun nombreArchivoSeguro(texto: String): String =
    texto
        .replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
        .trim('_')
        .ifBlank { "datos" }

@Preview(showBackground = true)
@Composable
fun AplicacionEditablePreview() {
    SeguuuroTheme {
        AplicacionEditable()
    }
}
