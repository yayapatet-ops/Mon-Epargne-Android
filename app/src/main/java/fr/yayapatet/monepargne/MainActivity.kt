package fr.yayapatet.monepargne

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale

private val Night = Color(0xFF101016)
private val Panel = Color(0xFF1B1A24)
private val Panel2 = Color(0xFF242230)
private val Mauve = Color(0xFFB99AD8)
private val MauveLight = Color(0xFFD8C2EE)
private val Muted = Color(0xFFAAA5B5)
private val Green = Color(0xFF77C99A)
private val Red = Color(0xFFE78391)
private val months = listOf("Janvier", "Février", "Mars", "Avril", "Mai", "Juin", "Juillet", "Août", "Septembre", "Octobre", "Novembre", "Décembre")

data class MonthEntry(val income: Double = 0.0, val expenses: Double = 0.0) {
    val balance: Double get() = income - expenses
}

class SavingsStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("mon_epargne_data", Context.MODE_PRIVATE)
    private val entries = mutableStateMapOf<String, MonthEntry>()

    init {
        val raw = prefs.getString("entries", "{}") ?: "{}"
        runCatching {
            val json = JSONObject(raw)
            json.keys().forEach { key ->
                val item = json.getJSONObject(key)
                entries[key] = MonthEntry(item.optDouble("income"), item.optDouble("expenses"))
            }
        }
    }

    fun get(year: Int, month: Int) = entries["$year-${month.toString().padStart(2, '0')}"] ?: MonthEntry()

    fun add(year: Int, month: Int, income: Double, expenses: Double) {
        val key = "$year-${month.toString().padStart(2, '0')}"
        val current = get(year, month)
        entries[key] = MonthEntry(current.income + income, current.expenses + expenses)
        val json = JSONObject()
        entries.forEach { (k, v) ->
            json.put(k, JSONObject().put("income", v.income).put("expenses", v.expenses))
        }
        prefs.edit().putString("entries", json.toString()).apply()
        SavingsWidgetProvider.refresh(appContext)
    }

    fun totals(): MonthEntry = entries.values.fold(MonthEntry()) { acc, item ->
        MonthEntry(acc.income + item.income, acc.expenses + item.expenses)
    }

    fun yearTotals(year: Int): MonthEntry = (1..12).fold(MonthEntry()) { acc, month ->
        val item = get(year, month)
        MonthEntry(acc.income + item.income, acc.expenses + item.expenses)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = SavingsStore(applicationContext)
        window.statusBarColor = android.graphics.Color.rgb(16, 16, 22)
        window.navigationBarColor = android.graphics.Color.rgb(16, 16, 22)
        setContent { SavingsApp(store) }
    }
}

@Composable
fun SavingsApp(store: SavingsStore) {
    var showYears by remember { mutableStateOf(false) }
    var selectedMonth by remember { mutableIntStateOf(-1) }
    var selectedYear by remember { mutableIntStateOf(2027) }

    MaterialTheme(colorScheme = darkColorScheme(background = Night, surface = Panel, primary = Mauve, onBackground = Color.White, onSurface = Color.White)) {
        Surface(modifier = Modifier.fillMaxSize(), color = Night) {
            if (!showYears) HomeScreen(store) { showYears = true }
            else YearsScreen(store, onBack = { showYears = false }, onMonth = { year, month -> selectedYear = year; selectedMonth = month })
            if (selectedMonth >= 0) {
                val current = store.get(selectedYear, selectedMonth + 1)
                MonthDialog(selectedYear, selectedMonth, current, onDismiss = { selectedMonth = -1 }, onSave = { income, expenses ->
                    store.add(selectedYear, selectedMonth + 1, income, expenses)
                    selectedMonth = -1
                })
            }
        }
    }
}

private fun Modifier.starfieldBackground(): Modifier = drawBehind {
    val stars = listOf(
        .03f to .04f, .11f to .09f, .2f to .035f, .29f to .12f, .39f to .055f, .49f to .1f, .6f to .035f, .71f to .11f, .82f to .045f, .94f to .09f,
        .06f to .18f, .16f to .23f, .26f to .19f, .36f to .25f, .46f to .18f, .56f to .24f, .66f to .18f, .76f to .25f, .86f to .19f, .97f to .24f,
        .025f to .33f, .13f to .3f, .23f to .36f, .33f to .31f, .43f to .38f, .53f to .32f, .63f to .37f, .73f to .31f, .83f to .37f, .93f to .32f,
        .07f to .44f, .17f to .49f, .27f to .43f, .37f to .5f, .47f to .44f, .57f to .5f, .67f to .44f, .77f to .5f, .87f to .44f, .97f to .49f,
        .025f to .58f, .12f to .55f, .22f to .61f, .32f to .56f, .42f to .62f, .52f to .56f, .62f to .62f, .72f to .56f, .82f to .62f, .92f to .57f,
        .06f to .69f, .16f to .74f, .26f to .68f, .36f to .75f, .46f to .69f, .56f to .75f, .66f to .69f, .76f to .75f, .86f to .69f, .96f to .74f,
        .025f to .83f, .13f to .79f, .23f to .85f, .33f to .8f, .43f to .86f, .53f to .8f, .63f to .86f, .73f to .8f, .83f to .86f, .93f to .81f,
        .07f to .94f, .18f to .9f, .29f to .96f, .4f to .91f, .51f to .96f, .62f to .91f, .73f to .96f, .84f to .91f, .95f to .96f
    )
    stars.forEachIndexed { index, point ->
        val alpha = if (index % 7 == 0) .72f else if (index % 3 == 0) .42f else .28f
        val radius = if (index % 9 == 0) 2.2.dp.toPx() else if (index % 3 == 0) 1.55.dp.toPx() else 1.05.dp.toPx()
        drawCircle(Color.White.copy(alpha = alpha), radius, Offset(size.width * point.first, size.height * point.second))
    }
    // Une seconde couche de petites étoiles réparties sur tout le ciel.
    (0 until 150).forEach { index ->
        val x = ((index * 37) % 997) / 997f
        val y = ((index * 61) % 991) / 991f
        val alpha = if (index % 11 == 0) .58f else if (index % 4 == 0) .32f else .2f
        val radius = if (index % 11 == 0) 1.8.dp.toPx() else .85.dp.toPx()
        drawCircle(Color.White.copy(alpha = alpha), radius, Offset(size.width * x, size.height * y))
    }
}

@Composable
fun HomeScreen(store: SavingsStore, onYears: () -> Unit) {
    val totals = store.totals()
    Column(Modifier.fillMaxSize().starfieldBackground().padding(horizontal = 24.dp, vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(24.dp))
        EclipseMark()
        Spacer(Modifier.height(20.dp))
        Text("Mon Epargne", fontSize = 31.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        Spacer(Modifier.height(7.dp))
        Text("Depuis la création · Janvier 2027", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(42.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            TotalCard("Revenus cumulés", totals.income, Modifier.weight(1f))
            TotalCard("Dépenses cumulées", totals.expenses, Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Panel)
            .border(1.dp, Mauve.copy(alpha = .35f), RoundedCornerShape(22.dp)).padding(vertical = 25.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text("ÉPARGNE CUMULÉE", color = Muted, fontSize = 11.sp, letterSpacing = 1.8.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(10.dp))
            Text(money(totals.balance), color = if (totals.balance >= 0) Green else Red, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(30.dp))
        Button(onClick = onYears, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Mauve, contentColor = Night)) {
            Text("Accéder à mes années", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.weight(1f))
        Text("Tes chiffres restent enregistrés sur ce téléphone.", color = Muted.copy(alpha = .75f), fontSize = 11.sp, textAlign = TextAlign.Center)
    }
}

@Composable
fun EclipseMark() {
    Box(Modifier.size(94.dp).clip(CircleShape).background(Night).border(2.dp, Mauve.copy(alpha = .65f), CircleShape), contentAlignment = Alignment.Center) {
        Box(Modifier.size(62.dp).clip(CircleShape).background(Mauve.copy(alpha = .22f)))
        Box(Modifier.offset(x = 10.dp, y = (-5).dp).size(58.dp).clip(CircleShape).background(Night))
        Text("€", color = MauveLight, fontSize = 34.sp, fontWeight = FontWeight.Light)
    }
}

@Composable
fun TotalCard(label: String, amount: Double, modifier: Modifier = Modifier) {
    Column(modifier.height(112.dp).clip(RoundedCornerShape(18.dp)).background(Panel).padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Muted, fontSize = 12.sp)
        Text(money(amount), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun YearsScreen(store: SavingsStore, onBack: () -> Unit, onMonth: (Int, Int) -> Unit) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 100 })
    Column(Modifier.fillMaxSize().starfieldBackground().padding(horizontal = 18.dp, vertical = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("MON ÉPARGNE", color = Muted, fontSize = 11.sp, letterSpacing = 1.5.sp)
            Spacer(Modifier.weight(1f))
            Text("Glisse pour changer d’année", color = Muted.copy(alpha = .7f), fontSize = 10.sp)
        }
        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
            val year = 2027 + page
            val totals = store.yearTotals(year)
            Column(Modifier.fillMaxSize().padding(top = 12.dp)) {
                Text(year.toString(), color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.SemiBold)
                Text("Touchez un mois pour renseigner tes chiffres", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(22.dp))
                LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(months) { index, month ->
                        MonthTile(month, store.get(year, index + 1)) { onMonth(year, index) }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth().height(88.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(2f).fillMaxHeight().clip(RoundedCornerShape(15.dp)).background(Panel)
                        .border(1.dp, Mauve.copy(alpha = .35f), RoundedCornerShape(15.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.Center) {
                        Text("BILAN $year", color = Muted, fontSize = 10.sp, letterSpacing = 1.2.sp)
                        Spacer(Modifier.height(5.dp))
                        Text(money(totals.balance), color = if (totals.balance >= 0) Green else Red,
                            fontSize = 23.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Button(onClick = onBack, modifier = Modifier.weight(1f).fillMaxHeight(),
                        shape = RoundedCornerShape(15.dp), contentPadding = PaddingValues(horizontal = 6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Mauve, contentColor = Night)) {
                        Text("Accueil", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(176.dp))
            }
        }
    }
}
@Composable
fun MonthTile(month: String, entry: MonthEntry, onClick: () -> Unit) {
    val filled = entry.income != 0.0 || entry.expenses != 0.0
    val positive = filled && entry.balance > 0.0
    val negative = filled && entry.balance < 0.0
    val accent = when {
        positive -> Green
        negative -> Red
        filled -> MauveLight
        else -> Color.White
    }
    val tileBackground = when {
        positive -> Green.copy(alpha = .13f)
        negative -> Red.copy(alpha = .13f)
        filled -> Panel2
        else -> Panel
    }
    val savingsLabel = if (filled) money(entry.balance) else "—"
    val savingsColor = when {
        positive -> Green
        negative -> Red
        else -> Muted
    }
    Column(Modifier.fillMaxWidth().height(88.dp).clip(RoundedCornerShape(15.dp)).background(tileBackground)
        .border(1.dp, when {
            positive -> Green.copy(alpha = .75f)
            negative -> Red.copy(alpha = .75f)
            filled -> Mauve.copy(alpha = .65f)
            else -> Color.White.copy(alpha = .05f)
        }, RoundedCornerShape(15.dp))
        .clickable(onClick = onClick).padding(horizontal = 5.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(month, color = accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
        Spacer(Modifier.height(8.dp))
        Text(savingsLabel, color = savingsColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, softWrap = false)
    }
}
@Composable
fun MonthDialog(year: Int, monthIndex: Int, initial: MonthEntry, onDismiss: () -> Unit, onSave: (Double, Double) -> Unit) {
    var income by remember(year, monthIndex) { mutableStateOf("") }
    var expenses by remember(year, monthIndex) { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, containerColor = Panel,
        title = { Text("${months[monthIndex]} $year", color = Color.White, fontWeight = FontWeight.SemiBold) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Déjà enregistré", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Revenus : ${money(initial.income)}", color = Green, fontSize = 13.sp)
                Text("Dépenses : ${money(initial.expenses)}", color = Red, fontSize = 13.sp)
            }
            Divider(color = Muted.copy(alpha = .2f))
            Text("Saisis uniquement les nouveaux montants à ajouter.", color = Muted, fontSize = 12.sp)
            MoneyField("Ajouter des revenus (€)", income, { income = it })
            MoneyField("Ajouter des dépenses (€)", expenses, { expenses = it })
        } },
        confirmButton = { Button(onClick = { onSave(parseMoney(income), parseMoney(expenses)) },
            colors = ButtonDefaults.buttonColors(containerColor = Mauve, contentColor = Night), shape = RoundedCornerShape(12.dp)) {
            Text("Ajouter", fontWeight = FontWeight.SemiBold)
        } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler", color = Muted) } }
    )
}

@Composable
fun MoneyField(label: String, value: String, onValue: (String) -> Unit) {
    OutlinedTextField(value = value, onValueChange = { input -> onValue(input.filter { it.isDigit() || it == ',' || it == '.' }) },
        label = { Text(label, color = Muted, fontSize = 12.sp) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Mauve, unfocusedBorderColor = Muted.copy(alpha = .35f),
            focusedLabelColor = MauveLight, cursorColor = MauveLight, focusedTextColor = Color.White, unfocusedTextColor = Color.White),
        modifier = Modifier.fillMaxWidth())
}

fun parseMoney(value: String): Double = value.trim().replace(",", ".").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
fun decimal(value: Double): String = if (value % 1.0 == 0.0) value.toLong().toString() else value.toString().replace(".", ",")
fun money(value: Double): String = NumberFormat.getCurrencyInstance(Locale.FRANCE).format(value)
