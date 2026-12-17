package aPpp.kcalkulator

import aPpp.kcalkulator.model.ConsumedEntry
import aPpp.kcalkulator.model.FoodItem
import aPpp.kcalkulator.viewmodel.CalorieViewModel
import aPpp.kcalkulator.viewmodel.Screen
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // Automatická podpora denního i nočního režimu systému
            val isDark = isSystemInDarkTheme()
            val colorScheme = if (isDark) {
                darkColorScheme(
                    background = Color(0xFF05061f), // Tmavě modrošedé pozadí v noci
                    surface = Color(0xFF1A222D)     // Barva horní lišty a menu v noci
                )
            } else {
                lightColorScheme(
                    background = Color(0xFFF2F6FA), // Světle modrošedé pozadí ve dne
                    surface = Color(0xFFE3ECF5)     // Barva horní lišty a menu ve dne
                )
            }

            MaterialTheme(colorScheme = colorScheme) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    CalorieApp()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalorieApp(vm: CalorieViewModel = viewModel()) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var currentScreen by remember { mutableStateOf(Screen.HOME) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(260.dp)) {
                Text("Menu", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))
                HorizontalDivider()
                NavigationDrawerItem(
                    label = { Text("Domů", fontSize = 20.sp) },
                    selected = currentScreen == Screen.HOME,
                    onClick = { currentScreen = Screen.HOME; scope.launch { drawerState.close() } }
                )
                NavigationDrawerItem(
                    label = { Text("Seznam potravin", fontSize = 18.sp) },
                    selected = currentScreen == Screen.FOODS,
                    onClick = { currentScreen = Screen.FOODS; scope.launch { drawerState.close() } }
                )
                NavigationDrawerItem(
                    label = { Text("Seznam nápojů", fontSize = 18.sp) },
                    selected = currentScreen == Screen.DRINKS,
                    onClick = { currentScreen = Screen.DRINKS; scope.launch { drawerState.close() } }
                )
            }
        }
    ) {
        Scaffold(
            topBar = {
                Column {
                    CenterAlignedTopAppBar(
                        title = { Text("Kalkulátor", fontWeight = FontWeight.Medium) },
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Text(
                                    text = "☰",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        },
                        actions = {
                            IconButton(onClick = { /* volitelné nastavení */ }) {
                                Text(
                                    text = "⋮",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    )
                    HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.onBackground)
                }
            }
        ) { padding ->
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                when (currentScreen) {
                    Screen.HOME -> HomeScreen(vm)
                    Screen.FOODS -> CatalogListScreen(
                        title = "Potraviny",
                        items = vm.foodsList.collectAsState().value,
                        onAddClick = { currentScreen = Screen.ADD_FOOD }
                    )
                    Screen.DRINKS -> CatalogListScreen(
                        title = "Nápoje",
                        items = vm.drinksList.collectAsState().value,
                        onAddClick = { currentScreen = Screen.ADD_DRINK }
                    )
                    Screen.ADD_FOOD -> AddCatalogItemScreen(
                        isDrink = false,
                        onSave = { name, kcal, isPkg, pkgSize ->
                            vm.addItemToCatalog(name, kcal, false, isPkg, pkgSize)
                            currentScreen = Screen.FOODS
                        }
                    )
                    Screen.ADD_DRINK -> AddCatalogItemScreen(
                        isDrink = true,
                        onSave = { name, kcal, isPkg, pkgSize ->
                            vm.addItemToCatalog(name, kcal, true, isPkg, pkgSize)
                            currentScreen = Screen.DRINKS
                        }
                    )
                }
            }
        }
    }
}

// --- 1. OBRAZOVKA DOMŮ (S PODPOROU OTOČENÍ DISPLEJE) ---
@Composable
fun HomeScreen(vm: CalorieViewModel) {
    val totalCalories by vm.totalCalories.collectAsState()
    val totalWater by vm.totalWaterMl.collectAsState()
    val entries by vm.todayEntries.collectAsState()
    val catalog by vm.allCatalog.collectAsState()
    var showLogDialog by remember { mutableStateOf(false) }

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    if (isLandscape) {
        // Rozložení na šířku: vlevo přehledy, vpravo tabulka
        Row(modifier = Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                SummaryCards(totalCalories, totalWater, onAddClick = { showLogDialog = true })
            }
            Box(modifier = Modifier.weight(1f)) {
                DailyTable(entries)
            }
        }
    } else {
        // Rozložení na výšku podle tvého nákresu
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SummaryCards(totalCalories, totalWater, onAddClick = { showLogDialog = true })
            Spacer(modifier = Modifier.height(12.dp))
            DailyTable(entries, modifier = Modifier.weight(1f))
        }
    }

    if (showLogDialog) {
        LogConsumptionDialog(
            catalog = catalog,
            onDismiss = { showLogDialog = false },
            onConfirm = { food, amount ->
                vm.logConsumption(food, amount)
                showLogDialog = false
            }
        )
    }
}

@Composable
fun SummaryCards(totalCalories: Int, totalWater: Int, onAddClick: () -> Unit) {
    val borderColor = MaterialTheme.colorScheme.onBackground

    Text("Dnešní příjem", fontSize = 16.sp)
    Spacer(modifier = Modifier.height(4.dp))

    // Velký rámeček s kaloriemi
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, borderColor, RoundedCornerShape(24.dp))
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text("$totalCalories kCal", fontSize = 42.sp, fontWeight = FontWeight.Normal)
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Dva vedlejší rámečky (Vypito + prázdný box)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(
            modifier = Modifier
                .weight(1f)
                .height(145.dp)
                .border(2.dp, borderColor, RoundedCornerShape(24.dp))
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Vypito", fontSize = 15.sp)
            Text("${totalWater}ml/2500ml", fontSize = 15.sp)
            WaterGlassIcon(progress = (totalWater / 2500f).coerceIn(0f, 1f), strokeColor = borderColor)
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(145.dp)
                .border(2.dp, borderColor, RoundedCornerShape(24.dp))
        )
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Tlačítko Přidat
    OutlinedButton(
        onClick = onAddClick,
        border = BorderStroke(2.dp, borderColor),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        Text("Přidat", fontSize = 20.sp, color = borderColor, modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp))
    }
}

@Composable
fun DailyTable(entries: List<ConsumedEntry>, modifier: Modifier = Modifier) {
    val borderColor = MaterialTheme.colorScheme.onBackground
    val todayDate = remember { SimpleDateFormat("d. M. yyyy", Locale.getDefault()).format(Date()) }

    Column(modifier = modifier.fillMaxWidth().border(2.dp, borderColor)) {
        // Hlavička tabulky (Čas | Datum | Celkem kCal)
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(modifier = Modifier.width(65.dp).fillMaxHeight().padding(4.dp), contentAlignment = Alignment.Center) {
                Text("Čas", fontSize = 18.sp)
            }
            VerticalDivider(thickness = 2.dp, color = borderColor)
            Box(modifier = Modifier.weight(1f).fillMaxHeight().padding(4.dp), contentAlignment = Alignment.BottomCenter) {
                Text(todayDate, fontSize = 14.sp)
            }
            VerticalDivider(thickness = 2.dp, color = borderColor)
            Box(modifier = Modifier.width(75.dp).fillMaxHeight().padding(4.dp), contentAlignment = Alignment.Center) {
                Text("Celkem\nkCal", fontSize = 13.sp, textAlign = TextAlign.Center, lineHeight = 15.sp)
            }
        }
        HorizontalDivider(thickness = 2.dp, color = borderColor)

        // LazyColumn (ekvivalent RecyclerView v Compose)
        LazyColumn(modifier = Modifier.fillMaxSize().padding(vertical = 4.dp)) {
            items(entries) { entry ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(entry.time, modifier = Modifier.width(65.dp), textAlign = TextAlign.Center, fontSize = 14.sp)
                    Text(entry.title, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 14.sp)
                    Text("${entry.calories}", modifier = Modifier.width(75.dp), textAlign = TextAlign.Center, fontSize = 14.sp)
                }
            }
        }
    }
}

// Vykreslení sklenice s vodou podle návrhu
@Composable
fun WaterGlassIcon(progress: Float, strokeColor: Color) {
    Canvas(modifier = Modifier.size(55.dp, 65.dp)) {
        val w = size.width
        val h = size.height
        val glassPath = Path().apply {
            moveTo(w * 0.15f, h * 0.15f)
            lineTo(w * 0.85f, h * 0.15f)
            lineTo(w * 0.72f, h * 0.92f)
            lineTo(w * 0.28f, h * 0.92f)
            close()
        }
        // Modrá hladina vody uvnitř sklenice
        clipPath(glassPath) {
            val waterTop = h * (0.92f - (0.75f * progress))
            drawRect(
                color = Color(0xFF0099EE),
                topLeft = Offset(0f, waterTop),
                size = androidx.compose.ui.geometry.Size(w, h)
            )
        }
        // Obrys sklenice
        drawPath(glassPath, color = strokeColor, style = Stroke(width = 5f))
    }
}

// --- 2. DIALOG PRO VÝBĚR ZE SEZNAMU A ZADÁNÍ G / ML ---
@Composable
fun LogConsumptionDialog(
    catalog: List<FoodItem>,
    onDismiss: () -> Unit,
    onConfirm: (FoodItem, Int) -> Unit
) {
    var selectedFood by remember { mutableStateOf(catalog.firstOrNull()) }
    var expanded by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf(selectedFood?.displayAmount?.toString() ?: "100") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Zapsat příjem") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedFood?.name ?: "Vyber položku",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Potravina / Nápoj") },
                        trailingIcon = { Text("▼", modifier = Modifier.padding(end = 12.dp)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { expanded = true }
                    )
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        catalog.forEach { item ->
                            DropdownMenuItem(
                                text = { Text("${item.name} (${item.caloriesPer100} kCal/100${item.unit})") },
                                onClick = {
                                    selectedFood = item
                                    amountText = item.displayAmount.toString()
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Množství (${selectedFood?.unit ?: "g"})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val food = selectedFood
                val amount = amountText.toIntOrNull() ?: 0
                if (food != null && amount > 0) onConfirm(food, amount)
            }) { Text("Přidat") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Zrušit") }
        }
    )
}
// --- 3. OBRAZOVKY SEZNAM POTRAVIN / SEZNAM NÁPOJŮ ---
@Composable
fun CatalogListScreen(title: String, items: List<FoodItem>, onAddClick: () -> Unit) {
    val borderColor = MaterialTheme.colorScheme.onBackground

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, fontSize = 32.sp)
        Spacer(modifier = Modifier.height(20.dp))

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(items) { item ->
                Text(
                    text = "${item.name} ${item.displayAmount}${item.unit} ${item.displayCalories}kCal",
                    fontSize = 20.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        OutlinedButton(
            onClick = onAddClick,
            border = BorderStroke(2.dp, borderColor),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            Text(
                "Přidat do\nseznamu",
                fontSize = 20.sp,
                textAlign = TextAlign.Center,
                color = borderColor,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
    }
}

// --- 4. FORMULÁŘ PŘIDAT DO SEZNAMU (ULOŽENÍ DO JSONU) ---
@Composable
fun AddCatalogItemScreen(
    isDrink: Boolean,
    onSave: (String, Int, Boolean, Int?) -> Unit
) {
    val borderColor = MaterialTheme.colorScheme.onBackground
    var name by remember { mutableStateOf("") }
    var kcalText by remember { mutableStateOf("") }
    var isPackage by remember { mutableStateOf(false) }
    var packageSizeText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (isDrink) "Přidat do seznamu\nnápojů" else "Přidat do seznamu\npotravin",
            fontSize = 28.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Název:", fontSize = 18.sp, modifier = Modifier.width(140.dp), textAlign = TextAlign.End)
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedTextField(value = name, onValueChange = { name = it }, modifier = Modifier.weight(1f), singleLine = true)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("kCal na 100g/ml:", fontSize = 18.sp, modifier = Modifier.width(140.dp), textAlign = TextAlign.End)
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedTextField(
                value = kcalText,
                onValueChange = { kcalText = it.filter { c -> c.isDigit() } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Checkbox(checked = isPackage, onCheckedChange = { isPackage = it })
            Text("balení", fontSize = 16.sp)
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Počet g/ml za kus:", fontSize = 18.sp)
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedTextField(
                value = packageSizeText,
                onValueChange = { packageSizeText = it.filter { c -> c.isDigit() } },
                enabled = isPackage,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(100.dp),
                singleLine = true
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        OutlinedButton(
            onClick = {
                val kcal = kcalText.toIntOrNull()
                val pkgSize = packageSizeText.toIntOrNull()
                if (name.isNotBlank() && kcal != null) {
                    onSave(name.trim(), kcal, isPackage, pkgSize)
                }
            },
            border = BorderStroke(2.dp, borderColor),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            Text(
                "Přidat do\nseznamu",
                fontSize = 20.sp,
                textAlign = TextAlign.Center,
                color = borderColor,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
    }
}