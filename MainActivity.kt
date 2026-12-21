package com.example.wapianifica

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.*

private val Teal = Color(0xFF075E54)
private val Green = Color(0xFF25D366)
private val Bg = Color(0xFFF0F2F5)
private val fmt = SimpleDateFormat("EEE d MMM yyyy, HH:mm", Locale.ITALY)

class MainActivity : ComponentActivity() {
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Teal, secondary = Green, background = Bg)) {
                App()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App() {
    val ctx = LocalContext.current
    var list by remember { mutableStateOf(Store.all(ctx)) }
    var editing by remember { mutableStateOf<Msg?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    fun refresh() { list = Store.all(ctx) }

    val accOn = remember(list, showDialog) {
        (Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: "")
            .contains(ctx.packageName)
    }

    Scaffold(
        containerColor = Bg,
        topBar = {
            Column(Modifier.background(Teal).statusBarsPadding().padding(20.dp)) {
                Text("WA Pianifica", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("${list.count { it.enabled }} messaggi in programma", color = Color(0xFFB2DFDB), fontSize = 14.sp)
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = null; showDialog = true },
                containerColor = Green, contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, null) }, text = { Text("Nuovo messaggio") })
        }
    ) { pad ->
        LazyColumn(Modifier.padding(pad).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Spacer(Modifier.height(6.dp))
                if (!accOn) SetupCard(
                    "Attiva l'invio automatico",
                    "Vai in Accessibilità e attiva \"WA Pianifica\", altrimenti WhatsApp si apre ma il messaggio non parte.",
                    "Apri Accessibilità"
                ) { ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                SetupCard(
                    "Batteria",
                    "Escludi l'app dal risparmio energetico, così gli orari vengono rispettati.",
                    "Escludi dal risparmio"
                ) {
                    try {
                        ctx.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:${ctx.packageName}")))
                    } catch (e: Exception) {
                        ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    }
                }
            }
            if (list.isEmpty()) item {
                Text("Nessun messaggio. Premi \"Nuovo messaggio\" per iniziare.",
                    Modifier.padding(32.dp), color = Color.Gray)
            }
            items(list, key = { it.id }) { m ->
                MsgCard(m,
                    onClick = { editing = m; showDialog = true },
                    onToggle = { on ->
                        val n = m.copy(enabled = on); Store.update(ctx, n); Scheduler.schedule(ctx, n); refresh()
                    },
                    onDelete = { Scheduler.cancel(ctx, m.id); Store.delete(ctx, m.id); refresh() })
            }
            item { Spacer(Modifier.height(90.dp)) }
        }
    }

    if (showDialog) EditDialog(editing, onDismiss = { showDialog = false }) { m ->
        Store.update(ctx, m); Scheduler.schedule(ctx, m); refresh(); showDialog = false
    }
}

@Composable
fun SetupCard(title: String, body: String, btn: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(bottom = 8.dp), shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF4D6))) {
        Column(Modifier.padding(16.dp)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(body, fontSize = 13.sp, modifier = Modifier.padding(vertical = 4.dp))
            TextButton(onClick = onClick) { Text(btn) }
        }
    }
}

@Composable
fun MsgCard(m: Msg, onClick: () -> Unit, onToggle: (Boolean) -> Unit, onDelete: () -> Unit) {
    val rep = listOf("Una volta", "Ogni giorno", "Ogni settimana")[m.repeat]
    Card(Modifier.fillMaxWidth().clickable0(onClick), shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).background(Green, RoundedCornerShape(21.dp)), contentAlignment = Alignment.Center) {
                    Text((m.nick.ifBlank { m.name }).take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(m.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Lo chiami: ${m.nick.ifBlank { m.name }}", fontSize = 12.sp, color = Color.Gray)
                }
                Switch(checked = m.enabled, onCheckedChange = onToggle)
            }
            Spacer(Modifier.height(10.dp))
            Text(m.finalText(), Modifier.fillMaxWidth().background(Color(0xFFDCF8C6), RoundedCornerShape(12.dp)).padding(12.dp), fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${fmt.format(Date(m.time))} · $rep", Modifier.weight(1f), fontSize = 12.sp, color = Teal)
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, "Elimina", tint = Color.Gray) }
            }
        }
    }
}

private fun Modifier.clickable0(onClick: () -> Unit) =
    this.then(Modifier.clickable(onClick = onClick))

@Composable
fun EditDialog(init: Msg?, onDismiss: () -> Unit, onSave: (Msg) -> Unit) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf(init?.name ?: "") }
    var nick by remember { mutableStateOf(init?.nick ?: "") }
    var phone by remember { mutableStateOf(init?.phone ?: "") }
    var text by remember { mutableStateOf(init?.text ?: "Ciao {nome}, ") }
    var time by remember { mutableStateOf(init?.time ?: (System.currentTimeMillis() + 3_600_000)) }
    var repeat by remember { mutableStateOf(init?.repeat ?: 0) }

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.data?.let { u ->
            ctx.contentResolver.query(u, arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    name = c.getString(0) ?: ""; phone = c.getString(1) ?: ""
                    if (nick.isBlank()) nick = name.trim().split(" ").first()
                }
            }
        }
    }
    val preview = Msg(0, name, nick, phone, text, time, repeat).finalText()
    val cal = Calendar.getInstance().apply { timeInMillis = time }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (init == null) "Nuovo messaggio" else "Modifica messaggio") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    pick.launch(Intent(Intent.ACTION_PICK, Phone.CONTENT_URI))
                }, Modifier.fillMaxWidth()) { Text("Scegli dalla rubrica") }
                OutlinedTextField(name, { name = it }, label = { Text("Nome (es. Sig. Lello Rossi)") }, singleLine = true)
                OutlinedTextField(nick, { nick = it }, label = { Text("Come lo chiami (es. Lello)") }, singleLine = true)
                OutlinedTextField(phone, { phone = it }, label = { Text("Numero (es. 333 1234567)") }, singleLine = true)
                OutlinedTextField(text, { text = it }, label = { Text("Messaggio") }, minLines = 3)
                AssistChip(onClick = { text += "{nome}" }, label = { Text("Inserisci {nome}") })

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        DatePickerDialog(ctx, { _, y, mo, d ->
                            val c = Calendar.getInstance().apply { timeInMillis = time; set(y, mo, d) }
                            time = c.timeInMillis
                        }, cal[Calendar.YEAR], cal[Calendar.MONTH], cal[Calendar.DAY_OF_MONTH]).show()
                    }) { Text(SimpleDateFormat("d MMM yyyy", Locale.ITALY).format(Date(time))) }
                    OutlinedButton(onClick = {
                        TimePickerDialog(ctx, { _, h, mi ->
                            val c = Calendar.getInstance().apply { timeInMillis = time; set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, mi); set(Calendar.SECOND, 0) }
                            time = c.timeInMillis
                        }, cal[Calendar.HOUR_OF_DAY], cal[Calendar.MINUTE], true).show()
                    }) { Text(SimpleDateFormat("HH:mm", Locale.ITALY).format(Date(time))) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Una volta", "Ogni giorno", "Ogni sett.").forEachIndexed { i, l ->
                        FilterChip(selected = repeat == i, onClick = { repeat = i }, label = { Text(l, fontSize = 12.sp) })
                    }
                }
                Text("Anteprima:", fontSize = 12.sp, color = Color.Gray)
                Text(preview, Modifier.fillMaxWidth().background(Color(0xFFDCF8C6), RoundedCornerShape(12.dp)).padding(12.dp))
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank() && phone.isNotBlank() && text.isNotBlank(), onClick = {
                val id = init?.id ?: Store.newId(ctx)
                onSave(Msg(id, name.trim(), nick.trim(), phone.trim(), text, time, repeat, true))
            }) { Text("Salva") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annulla") } }
    )
}
