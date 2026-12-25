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
import androidx.compose.ui.graphics.Brush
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
            val isDark = isSystemInDarkTheme()

            val backgroundBrush = if (isDark) {
                // Noční režim: radial-gradient(circle, #0F2E8A 0%, #0A0024 100%)
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0F2E8A),
                        Color(0xFF0A0024)
                    )
                )
            } else {
                // Denní režim: radial-gradient(circle, #00B2FF 0%, #7446FC 100%)
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF00B2FF),
                        Color(0xFF7446FC)
                    )
                )
            }

            // Vlastní barvy: bílý text na gradientu, kontrastní barvy uvnitř menu a dialogů
            val appColorScheme = if (isDark) {
                darkColorScheme(
                    onBackground = Color.White,
                    outline = Color.White.copy(alpha = 0.85f),
                    primary = Color(0xFF90CAF9),
                    onPrimary = Color(0xFF0A0024),
                    surface = Color(0xFF131A2E),
                    onSurface = Color.White
                )
            } else {
                lightColorScheme(
                    onBackground = Color.White,
                    outline = Color.White.copy(alpha = 0.85f),
                    primary = Color(0xFF512DA8),
                    onPrimary = Color.White,
                    surface = Color.White,
                    onSurface = Color(0xFF1C1B1F)
                )
            }

            MaterialTheme(colorScheme = appColorScheme) {
                CalorieApp(backgroundBrush = backgroundBrush)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalorieApp(
    backgroundBrush: Brush,
    vm: CalorieViewModel = viewModel()
) {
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundBrush)
        ) {
            Scaffold(
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground,
                topBar = {
                    Column {
                        CenterAlignedTopAppBar(
                            title = { Text("Kcalkulátor", fontWeight = FontWeight.Medium) },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = Color.Transparent,
                                titleContentColor = Color.White,
                                navigationIconContentColor = Color.White,
                                actionIconContentColor = Color.White
                            ),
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
                        HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.outline)
                    }
                }
            ) { padding ->
                Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                    when (currentScreen) {
                        Screen.HOME -> HomeScreen(vm)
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
                        Screen.FOODS -> CatalogListScreen(
                            title = "Potraviny",
                            items = vm.foodsList.collectAsState().value,
                            onAddClick = { currentScreen = Screen.ADD_FOOD },
                            onEditItem = { item, name, kcal, isPkg, pkgSize ->
                                vm.updateItemInCatalog(item.id, name, kcal, isPkg, pkgSize)
                            },
                            onDeleteItem = { item ->
                                vm.deleteItemFromCatalog(item)
                            }
                        )
                        Screen.DRINKS -> CatalogListScreen(
                            title = "Nápoje",
                            items = vm.drinksList.collectAsState().value,
                            onAddClick = { currentScreen = Screen.ADD_DRINK },
                            onEditItem = { item, name, kcal, isPkg, pkgSize ->
                                vm.updateItemInCatalog(item.id, name, kcal, isPkg, pkgSize)
                            },
                            onDeleteItem = { item ->
                                vm.deleteItemFromCatalog(item)
                            }
                        )
                    }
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
        Row(modifier = Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                SummaryCards(totalCalories, totalWater, onAddClick = { showLogDialog = true })
            }
            Box(modifier = Modifier.weight(1f)) {
                DailyTable(
                    entries = entries,
                    onDeleteEntry = { vm.deleteConsumedEntry(it) }
                )
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SummaryCards(totalCalories, totalWater, onAddClick = { showLogDialog = true })
            Spacer(modifier = Modifier.height(12.dp))
            DailyTable(
                entries = entries,
                onDeleteEntry = { vm.deleteConsumedEntry(it) },
                modifier = Modifier.weight(1f)
            )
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
    val borderColor = MaterialTheme.colorScheme.outline
    val textColor = MaterialTheme.colorScheme.onBackground

    Text("Dnešní příjem", fontSize = 16.sp, color = textColor)
    Spacer(modifier = Modifier.height(4.dp))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
            .border(2.dp, borderColor, RoundedCornerShape(24.dp))
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text("$totalCalories kCal", fontSize = 42.sp, fontWeight = FontWeight.Normal, color = textColor)
    }

    Spacer(modifier = Modifier.height(10.dp))

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(
            modifier = Modifier
                .weight(1f)
                .height(145.dp)
                .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
                .border(2.dp, borderColor, RoundedCornerShape(24.dp))
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Vypito", fontSize = 15.sp, color = textColor)
            Text("${totalWater}ml/2500ml", fontSize = 15.sp, color = textColor)
            WaterGlassIcon(progress = (totalWater / 2500f).coerceIn(0f, 1f), strokeColor = borderColor)
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(145.dp)
                .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
                .border(2.dp, borderColor, RoundedCornerShape(24.dp))
        )
    }

    Spacer(modifier = Modifier.height(12.dp))

    OutlinedButton(
        onClick = onAddClick,
        border = BorderStroke(2.dp, textColor),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.White.copy(alpha = 0.12f)
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        Text("Přidat", fontSize = 20.sp, color = textColor, modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DailyTable(
    entries: List<ConsumedEntry>,
    onDeleteEntry: (ConsumedEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = MaterialTheme.colorScheme.outline
    val textColor = MaterialTheme.colorScheme.onBackground
    val todayDate = remember { SimpleDateFormat("d. M. yyyy", Locale.getDefault()).format(Date()) }
    var entryToDelete by remember { mutableStateOf<ConsumedEntry?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.08f))
            .border(2.dp, borderColor)
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(modifier = Modifier.width(65.dp).fillMaxHeight().padding(4.dp), contentAlignment = Alignment.Center) {
                Text("Čas", fontSize = 18.sp, color = textColor)
            }
            VerticalDivider(thickness = 2.dp, color = borderColor)
            Box(modifier = Modifier.weight(1f).fillMaxHeight().padding(4.dp), contentAlignment = Alignment.BottomCenter) {
                Text(todayDate, fontSize = 14.sp, color = textColor)
            }
            VerticalDivider(thickness = 2.dp, color = borderColor)
            Box(modifier = Modifier.width(75.dp).fillMaxHeight().padding(4.dp), contentAlignment = Alignment.Center) {
                Text("Celkem\nkCal", fontSize = 13.sp, textAlign = TextAlign.Center, lineHeight = 15.sp, color = textColor)
            }
        }
        HorizontalDivider(thickness = 2.dp, color = borderColor)

        LazyColumn(modifier = Modifier.fillMaxSize().padding(vertical = 4.dp)) {
            items(entries, key = { it.id }) { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = {},
                            onLongClick = { entryToDelete = entry }
                        )
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(entry.time, modifier = Modifier.width(65.dp), textAlign = TextAlign.Center, fontSize = 14.sp, color = textColor)
                    Text(entry.title, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 14.sp, color = textColor)
                    Text("${entry.calories}", modifier = Modifier.width(75.dp), textAlign = TextAlign.Center, fontSize = 14.sp, color = textColor)
                }
            }
        }
    }

    entryToDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { entryToDelete = null },
            title = { Text("Odstranit záznam") },
            text = { Text("Chceš z dnešního příjmu odstranit „${entry.title}“ (${entry.calories} kCal)?") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteEntry(entry)
                    entryToDelete = null
                }) {
                    Text("Smazat", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { entryToDelete = null }) {
                    Text("Zrušit")
                }
            }
        )
    }
}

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
        clipPath(glassPath) {
            val waterTop = h * (0.92f - (0.75f * progress))
            drawRect(
                color = Color(0xFF0099EE),
                topLeft = Offset(0f, waterTop),
                size = androidx.compose.ui.geometry.Size(w, h)
            )
        }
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
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CatalogListScreen(
    title: String,
    items: List<FoodItem>,
    onAddClick: () -> Unit,
    onEditItem: (FoodItem, String, Int, Boolean, Int?) -> Unit,
    onDeleteItem: (FoodItem) -> Unit
) {
    val borderColor = MaterialTheme.colorScheme.outline
    val textColor = MaterialTheme.colorScheme.onBackground

    var itemToDelete by remember { mutableStateOf<FoodItem?>(null) }
    var itemToEdit by remember { mutableStateOf<FoodItem?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, fontSize = 32.sp, color = textColor)
        Text(
            text = "Klikni pro úpravu • Podrž pro smazání",
            fontSize = 12.sp,
            color = textColor.copy(alpha = 0.75f)
        )
        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { it.id }) { item ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                        .border(1.dp, borderColor.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .combinedClickable(
                            onClick = { itemToEdit = item },
                            onLongClick = { itemToDelete = item }
                        )
                        .padding(vertical = 12.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${item.name} ${item.displayAmount}${item.unit} ${item.displayCalories}kCal",
                        fontSize = 20.sp,
                        textAlign = TextAlign.Center,
                        color = textColor
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onAddClick,
            border = BorderStroke(2.dp, textColor),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color.White.copy(alpha = 0.12f)
            ),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            Text(
                "Přidat do\nseznamu",
                fontSize = 20.sp,
                textAlign = TextAlign.Center,
                color = textColor,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
    }

    itemToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text("Odstranit položku") },
            text = { Text("Opravdu chceš ze seznamu odstranit „${item.name}“?") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteItem(item)
                    itemToDelete = null
                }) {
                    Text("Smazat", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text("Zrušit")
                }
            }
        )
    }

    itemToEdit?.let { item ->
        EditCatalogItemDialog(
            item = item,
            onDismiss = { itemToEdit = null },
            onSave = { name, kcal, isPkg, pkgSize ->
                onEditItem(item, name, kcal, isPkg, pkgSize)
                itemToEdit = null
            }
        )
    }
}

@Composable
fun EditCatalogItemDialog(
    item: FoodItem,
    onDismiss: () -> Unit,
    onSave: (String, Int, Boolean, Int?) -> Unit
) {
    var name by remember { mutableStateOf(item.name) }
    var kcalText by remember { mutableStateOf(item.caloriesPer100.toString()) }
    var isPackage by remember { mutableStateOf(item.isPackage) }
    var packageSizeText by remember { mutableStateOf(item.packageSize?.toString() ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Upravit položku") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Název") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = kcalText,
                    onValueChange = { kcalText = it.filter { c -> c.isDigit() } },
                    label = { Text("kCal na 100${item.unit}") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isPackage, onCheckedChange = { isPackage = it })
                    Text("Balení (kus)")
                }
                if (isPackage) {
                    OutlinedTextField(
                        value = packageSizeText,
                        onValueChange = { packageSizeText = it.filter { c -> c.isDigit() } },
                        label = { Text("Počet ${item.unit} za kus") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val kcal = kcalText.toIntOrNull()
                val pkgSize = packageSizeText.toIntOrNull()
                if (name.isNotBlank() && kcal != null) {
                    onSave(name.trim(), kcal, isPackage, pkgSize)
                }
            }) {
                Text("Uložit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Zrušit") }
        }
    )
}

// --- 4. FORMULÁŘ PŘIDAT DO SEZNAMU (ULOŽENÍ DO JSONU) ---
@Composable
fun AddCatalogItemScreen(
    isDrink: Boolean,
    onSave: (String, Int, Boolean, Int?) -> Unit
) {
    val textColor = MaterialTheme.colorScheme.onBackground
    var name by remember { mutableStateOf("") }
    var kcalText by remember { mutableStateOf("") }
    var isPackage by remember { mutableStateOf(false) }
    var packageSizeText by remember { mutableStateOf("") }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = textColor,
        unfocusedTextColor = textColor,
        focusedBorderColor = Color.White,
        unfocusedBorderColor = Color.White.copy(alpha = 0.7f),
        disabledBorderColor = Color.White.copy(alpha = 0.3f),
        disabledTextColor = Color.White.copy(alpha = 0.4f),
        cursorColor = Color.White
    )

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (isDrink) "Přidat do seznamu\nnápojů" else "Přidat do seznamu\npotravin",
            fontSize = 28.sp,
            textAlign = TextAlign.Center,
            color = textColor
        )

        Spacer(modifier = Modifier.height(28.dp))

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Název:", fontSize = 18.sp, modifier = Modifier.width(140.dp), textAlign = TextAlign.End, color = textColor)
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                colors = textFieldColors
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("kCal na 100g/ml:", fontSize = 18.sp, modifier = Modifier.width(140.dp), textAlign = TextAlign.End, color = textColor)
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedTextField(
                value = kcalText,
                onValueChange = { kcalText = it.filter { c -> c.isDigit() } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
                singleLine = true,
                colors = textFieldColors
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Checkbox(
                checked = isPackage,
                onCheckedChange = { isPackage = it },
                colors = CheckboxDefaults.colors(
                    checkedColor = Color.White,
                    uncheckedColor = Color.White.copy(alpha = 0.8f),
                    checkmarkColor = Color(0xFF512DA8)
                )
            )
            Text("balení", fontSize = 16.sp, color = textColor)
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Počet g/ml za kus:", fontSize = 18.sp, color = textColor)
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedTextField(
                value = packageSizeText,
                onValueChange = { packageSizeText = it.filter { c -> c.isDigit() } },
                enabled = isPackage,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(100.dp),
                singleLine = true,
                colors = textFieldColors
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
            border = BorderStroke(2.dp, textColor),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color.White.copy(alpha = 0.12f)
            ),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            Text(
                "Přidat do\nseznamu",
                fontSize = 20.sp,
                textAlign = TextAlign.Center,
                color = textColor,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
    }
}