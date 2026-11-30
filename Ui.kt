package com.khazina.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

val CATS = listOf("الكل", "بريد", "اجتماعي", "مصرفي", "عمل", "أخرى")

@Composable
fun KhazinaTheme(content: @Composable () -> Unit) {
    val cs = if (isSystemInDarkTheme()) darkColorScheme(
        primary = Color(0xFF2DD4A7), onPrimary = Color(0xFF06231A),
        background = Color(0xFF14161B), surface = Color(0xFF1E2128),
        onBackground = Color(0xFFECEEF2), onSurface = Color(0xFFECEEF2),
        surfaceVariant = Color(0xFF2C303A), onSurfaceVariant = Color(0xFF9AA1AE),
        error = Color(0xFFFF7B7B)
    ) else lightColorScheme(
        primary = Color(0xFF0F9D78), onPrimary = Color.White,
        background = Color(0xFFF4F5F8), surface = Color.White,
        onBackground = Color(0xFF17191F), onSurface = Color(0xFF17191F),
        surfaceVariant = Color(0xFFE1E4EA), onSurfaceVariant = Color(0xFF667085),
        error = Color(0xFFD64545)
    )
    MaterialTheme(colorScheme = cs) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(Modifier.fillMaxSize(), color = cs.background) {
                Box(Modifier.fillMaxSize().systemBarsPadding()) { content() }
            }
        }
    }
}

@Composable
fun Logo(size: Dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.width / 512f
        drawRoundRect(
            Brush.linearGradient(listOf(Color(0xFF2DD4A7), Color(0xFF0A6B54))),
            cornerRadius = CornerRadius(116f * s, 116f * s)
        )
        drawCircle(Color.White, 118f * s, Offset(256f * s, 256f * s))
        val k = Color(0xFF0B7C60)
        drawCircle(k, 30f * s, Offset(256f * s, 232f * s))
        val p = Path()
        p.moveTo(240f * s, 250f * s); p.lineTo(272f * s, 250f * s)
        p.lineTo(284f * s, 320f * s); p.lineTo(228f * s, 320f * s); p.close()
        drawPath(p, k)
    }
}

@Composable
fun Gate(first: Boolean, bioReady: Boolean, busy: Boolean, error: String, onSubmit: (String, String) -> Unit, onBio: () -> Unit) {
    var p1 by remember { mutableStateOf("") }
    var p2 by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().padding(28.dp).imePadding().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Logo(84.dp)
        Spacer(Modifier.height(16.dp))
        Text(if (first) "مرحبًا بك" else "أهلًا بعودتك", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            if (first) "اختر كلمة كبرى تحمي كل حساباتك" else "أدخل الكلمة الكبرى لفتح الخزانة",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = p1, onValueChange = { p1 = it }, label = { Text("الكلمة الكبرى") },
            singleLine = true, visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()
        )
        if (first) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = p2, onValueChange = { p2 = it }, label = { Text("أعد كتابتها") },
                singleLine = true, visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()
            )
        }
        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 10.dp))
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { onSubmit(p1, p2) }, enabled = !busy,
            shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text(if (busy) "جارٍ الفتح…" else if (first) "إنشاء الخزانة" else "فتح") }
        if (bioReady && !first) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onBio, shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("الدخول ببصمة الإصبع") }
        }
    }
}

private fun hue(s: String): Float = s.fold(0) { a, c -> (a * 31 + c.code) % 360 }.toFloat()

@Composable
fun Home(
    list: List<Item>, bioAvail: Boolean, bioOn: Boolean,
    onBio: () -> Unit, onLock: () -> Unit, onCopy: (String) -> Unit,
    onSave: (Item) -> Unit, onDelete: (Item) -> Unit
) {
    var q by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("الكل") }
    var editing by remember { mutableStateOf<Item?>(null) }
    var sheet by remember { mutableStateOf(false) }
    val shown = list.filter {
        (cat == "الكل" || it.cat == cat) && (q.isBlank() || (it.name + " " + it.user).contains(q.trim(), ignoreCase = true))
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Logo(34.dp)
                Spacer(Modifier.width(10.dp))
                Text("خزانة", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                if (bioAvail) TextButton(onClick = onBio) { Text(if (bioOn) "البصمة: مفعّلة" else "تفعيل البصمة") }
                TextButton(onClick = onLock) { Text("قفل") }
            }
            OutlinedTextField(
                value = q, onValueChange = { q = it }, placeholder = { Text("ابحث في حساباتك") },
                singleLine = true, shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CATS) { c ->
                    val n = if (c == "الكل") list.size else list.count { it.cat == c }
                    FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text("$c $n") })
                }
            }
            if (shown.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(30.dp), contentAlignment = Alignment.Center) {
                    Text(
                        if (list.isEmpty()) "لا توجد حسابات بعد. اضغط «حساب جديد» للبدء." else "لا نتائج مطابقة",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(shown, key = { x -> x.id }) { i ->
                        Card(
                            Modifier.fillMaxWidth().clickable { editing = i; sheet = true },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(46.dp).clip(CircleShape).background(Color.hsv(hue(i.name), 0.45f, 0.55f)),
                                    contentAlignment = Alignment.Center
                                ) { Text(i.name.take(1), color = Color.White, fontWeight = FontWeight.Bold) }
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(i.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        if (i.user.isBlank()) "بدون اسم مستخدم" else i.user,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(onClick = { onCopy(i.pass) }) { Text("نسخ") }
                            }
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { editing = null; sheet = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomStart).padding(20.dp)
        ) { Text("+  حساب جديد", fontWeight = FontWeight.Bold) }
    }
    if (sheet) {
        val cur = editing
        val del: (() -> Unit)? = if (cur == null) null else fun() { onDelete(cur); sheet = false }
        EditSheet(
            item = cur, defCat = if (cat == "الكل") "بريد" else cat,
            onDismiss = { sheet = false },
            onSave = { onSave(it); sheet = false },
            onDelete = del
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditSheet(item: Item?, defCat: String, onDismiss: () -> Unit, onSave: (Item) -> Unit, onDelete: (() -> Unit)?) {
    val st = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(item?.name ?: "") }
    var user by remember { mutableStateOf(item?.user ?: "") }
    var pass by remember { mutableStateOf(item?.pass ?: "") }
    var cat by remember { mutableStateOf(item?.cat ?: defCat) }
    var show by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = st) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding()
                .padding(horizontal = 20.dp).padding(bottom = 24.dp)
        ) {
            Text(if (item == null) "حساب جديد" else "تعديل الحساب", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = name, onValueChange = { name = it }, label = { Text("اسم الحساب" ) },
                singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = user, onValueChange = { user = it }, label = { Text("اسم المستخدم أو البريد") },
                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = pass, onValueChange = { pass = it }, label = { Text("كلمة المرور") },
                singleLine = true,
                visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()
            )
            Row {
                TextButton(onClick = { show = !show }) { Text(if (show) "إخفاء" else "إظهار") }
                TextButton(onClick = { pass = Crypto.generate(); show = true }) { Text("توليد كلمة قوية") }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CATS.drop(1).forEach { c -> FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c) }) }
            }
            if (err.isNotEmpty()) Text(err, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        if (name.isBlank() || pass.isEmpty()) err = "اسم الحساب وكلمة المرور مطلوبان"
                        else onSave(Item(item?.id ?: System.currentTimeMillis(), name.trim(), user.trim(), pass, cat))
                    },
                    shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(50.dp)
                ) { Text("حفظ") }
                if (onDelete != null) OutlinedButton(
                    onClick = { confirm = true }, shape = RoundedCornerShape(14.dp), modifier = Modifier.height(50.dp)
                ) { Text("حذف", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("حذف الحساب؟") },
        text = { Text("سيُحذف هذا الحساب نهائيًا.") },
        confirmButton = { TextButton(onClick = { confirm = false; onDelete?.invoke() }) { Text("حذف") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("إلغاء") } }
    )
}
