package bd.swapnotori.somiti

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val db = Db(this)
        setContent { App(db) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(db: Db) {
    var loggedIn by remember { mutableStateOf(false) }
    var setupDone by remember { mutableStateOf(db.adminExists()) }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var page by remember { mutableStateOf("home") }
    var refresh by remember { mutableIntStateOf(0) }

    MaterialTheme(colorScheme = lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF176B52))) {
        if (!loggedIn) {
            Scaffold(topBar = { CenterAlignedTopAppBar(title = { Text("স্বপ্নতরী উন্নয়ন সমিতি") }) }) { pad ->
                Column(Modifier.fillMaxSize().padding(pad).padding(24.dp), verticalArrangement = Arrangement.Center) {
                    Text(if (!setupDone) "প্রথমবার Admin সেটআপ" else "Admin Login", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(18.dp))
                    Text("User ID: swapnotori_admin", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(password, { password = it }, label = { Text("পাসওয়ার্ড") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    if (!setupDone) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(confirm, { confirm = it }, label = { Text("পাসওয়ার্ড নিশ্চিত করুন") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    }
                    if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = {
                        if (!setupDone) {
                            if (password.length < 8) error = "কমপক্ষে ৮ অক্ষরের পাসওয়ার্ড দিন"
                            else if (password != confirm) error = "দুটি পাসওয়ার্ড মিলছে না"
                            else { db.createAdmin(password); setupDone = true; loggedIn = true; error = "" }
                        } else {
                            if (db.login("swapnotori_admin", password)) { loggedIn = true; error = "" }
                            else error = "User ID অথবা Password সঠিক নয়"
                        }
                    }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text(if (!setupDone) "Admin তৈরি করুন" else "লগইন") }
                    Text("পাসওয়ার্ড কাউকে দেবেন না। এই প্রাথমিক সংস্করণে লগইন ও ডেটা এই ফোনেই সংরক্ষিত থাকে।", fontSize = 12.sp)
                }
            }
        } else {
            val members = remember(refresh) { db.members() }
            val entries = remember(refresh) { db.entries() }
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("স্বপ্নতরী সমিতি") },
                        actions = { IconButton(onClick = { loggedIn = false; password = "" }) { Icon(Icons.Default.Logout, "লগআউট") } }
                    )
                }
            ) { pad ->
                when (page) {
                    "members" -> MembersPage(db, members, { refresh++ }, { page = "home" }, Modifier.padding(pad))
                    "entry" -> EntryPage(db, { refresh++; page = "home" }, Modifier.padding(pad))
                    "ledger" -> LedgerPage(entries, Modifier.padding(pad))
                    else -> HomePage(
                        memberCount = db.memberCount(),
                        collection = db.total("চাঁদা"),
                        dps = db.total("DPS"),
                        income = db.total("আয়"),
                        expense = db.total("ব্যয়"),
                        onMembers = { page = "members" },
                        onEntry = { page = "entry" },
                        onLedger = { page = "ledger" },
                        modifier = Modifier.padding(pad)
                    )
                }
            }
        }
    }
}

@Composable
fun HomePage(memberCount: Int, collection: Long, dps: Long, income: Long, expense: Long,
             onMembers: () -> Unit, onEntry: () -> Unit, onLedger: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("হিসাবের সারসংক্ষেপ", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("সক্রিয় সদস্য", memberCount.toString(), Modifier.weight(1f))
            StatCard("মাসিক DPS লক্ষ্য", "৳২৫,০০০", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("চাঁদা জমা", "৳$collection", Modifier.weight(1f))
            StatCard("DPS জমা", "৳$dps", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("অন্যান্য আয়", "৳$income", Modifier.weight(1f))
            StatCard("ব্যয়", "৳$expense", Modifier.weight(1f))
        }
        Spacer(Modifier.height(4.dp))
        BigButton("সদস্য তালিকা", Icons.Default.Groups, onMembers)
        BigButton("নতুন টাকা জমা / আয় / ব্যয়", Icons.Default.AddCircle, onEntry)
        BigButton("লেনদেনের তালিকা", Icons.Default.ReceiptLong, onLedger)
        Text("প্রাথমিক অফলাইন সংস্করণ • তথ্য এই ফোনে সংরক্ষিত", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text(label, fontSize = 12.sp)
            Text(value, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
    }
}

@Composable
fun BigButton(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, action: () -> Unit) {
    ElevatedButton(onClick = action, modifier = Modifier.fillMaxWidth().height(58.dp), shape = RoundedCornerShape(14.dp)) {
        Icon(icon, null); Spacer(Modifier.width(10.dp)); Text(label, fontSize = 16.sp)
    }
}

@Composable
fun MembersPage(db: Db, members: List<Member>, refresh: () -> Unit, back: () -> Unit, modifier: Modifier = Modifier) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    Column(modifier.fillMaxSize().padding(16.dp)) {
        TextButton(onClick = back) { Text("← মূল মেনু") }
        Text("নতুন সদস্য যোগ করুন", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(name, { name = it }, label = { Text("সদস্যের নাম") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(phone, { phone = it }, label = { Text("মোবাইল নম্বর (ঐচ্ছিক)") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { if (name.isNotBlank()) { db.addMember(name.trim(), phone.trim()); name = ""; phone = ""; refresh() } }, modifier = Modifier.fillMaxWidth()) { Text("সদস্য সংরক্ষণ") }
        Spacer(Modifier.height(12.dp))
        Text("সদস্য তালিকা (${members.size})", fontWeight = FontWeight.Bold)
        LazyColumn { items(members) { m ->
            ListItem(headlineContent = { Text(m.name) }, supportingContent = { Text(m.phone) }, leadingContent = { Icon(Icons.Default.Person, null) })
            HorizontalDivider()
        } }
    }
}

@Composable
fun EntryPage(db: Db, done: () -> Unit, modifier: Modifier = Modifier) {
    var type by remember { mutableStateOf("চাঁদা") }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val types = listOf("চাঁদা", "DPS", "আয়", "ব্যয়", "DPS উত্তোলন")
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TextButton(onClick = done) { Text("← মূল মেনু") }
        Text("নতুন লেনদেন", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("লেনদেনের ধরন")
        types.forEach { t ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = type == t, onClick = { type = t })
                Text(t)
            }
        }
        OutlinedTextField(amount, { amount = it.filter(Char::isDigit) }, label = { Text("টাকার পরিমাণ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(note, { note = it }, label = { Text("বিবরণ / সদস্যের নাম") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            val a = amount.toLongOrNull()
            if (a != null && a > 0) {
                val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                db.addEntry(type, a, note, date); done()
            }
        }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("লেনদেন সংরক্ষণ") }
    }
}

@Composable
fun LedgerPage(entries: List<Entry>, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(16.dp)) {
        Text("সাম্প্রতিক লেনদেন", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        LazyColumn {
            items(entries) { e ->
                ListItem(
                    headlineContent = { Text("${e.type} — ৳${e.amount}", fontWeight = FontWeight.SemiBold) },
                    supportingContent = { Text("${e.date}  ${e.note}") }
                )
                HorizontalDivider()
            }
        }
    }
}
