package com.seveneightsix.glassos

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.graphics.Bitmap
import android.graphics.Canvas

private val Ink = Color(0xFF080A0D)
private val Glass = Color(0xFF171B21)
private val Silver = Color(0xFFE7EBF0)
private val Muted = Color(0xFF929BA7)
private val Edge = Color(0x44FFFFFF)
private val Accent = Color(0xFFB8C5D5)

private data class AppEntry(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: Bitmap
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.setBackgroundDrawableResource(android.R.color.transparent)
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        setContent { GlassLauncher() }
    }
}

@Composable
private fun GlassLauncher() {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { loadApps(context) }
        loading = false
    }

    val shown = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter { it.label.contains(query.trim(), ignoreCase = true) }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Accent, background = Ink)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF202832), Color(0xFF0D1117), Ink, Color(0xFF050607))
                    )
                )
        ) {
            // Soft ambient highlights create depth without expensive blur layers.
            Box(
                Modifier
                    .size(270.dp)
                    .offset(x = 180.dp, y = (-100).dp)
                    .background(
                        Brush.radialGradient(listOf(Color(0x263F536B), Color.Transparent)),
                        CircleShape
                    )
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            "768",
                            color = Silver,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 4.sp
                        )
                        Text(
                            "GLASS OS",
                            color = Muted,
                            fontSize = 9.sp,
                            letterSpacing = 2.8.sp
                        )
                    }
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.07f))
                            .border(1.dp, Edge, CircleShape)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            if (loading) "LOADING" else "${apps.size} APPS",
                            color = Accent,
                            fontSize = 9.sp,
                            letterSpacing = 1.4.sp
                        )
                    }
                }

                Spacer(Modifier.height(34.dp))
                Text(
                    "Your space.",
                    color = Silver,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-1).sp
                )
                Text(
                    "Everything, quietly connected.",
                    color = Muted,
                    fontSize = 12.sp,
                    letterSpacing = 0.25.sp
                )

                Spacer(Modifier.height(24.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xCC252C35), Color(0x88343D49), Color(0x66202730))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.17f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("⌕", color = Accent, fontSize = 24.sp)
                    Spacer(Modifier.width(11.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text("Search your apps", color = Muted, fontSize = 13.sp)
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(color = Silver, fontSize = 13.sp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (query.isNotEmpty()) {
                        Text(
                            "×",
                            color = Muted,
                            fontSize = 22.sp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { query = "" }
                                .padding(horizontal = 5.dp)
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("APPLICATIONS", color = Muted, fontSize = 9.sp, letterSpacing = 2.sp)
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (query.isBlank()) "ALL" else "${shown.size} FOUND",
                        color = Accent,
                        fontSize = 9.sp,
                        letterSpacing = 1.4.sp
                    )
                }
                Spacer(Modifier.height(13.dp))

                if (!loading && shown.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        Text("No apps found", color = Muted, fontSize = 13.sp)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 88.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 28.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(shown, key = { it.packageName }, contentType = { "app" }) { app ->
                            AppTile(app) { openApp(context, app) }
                        }
                    }
                }
            }
        }
    }
}

private fun loadApps(context: Context): List<AppEntry> {
    @Suppress("DEPRECATION")
    return context.packageManager
        .queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
            0
        )
        .asSequence()
        .filter { it.activityInfo.packageName != context.packageName }
        .distinctBy { it.activityInfo.packageName }
        .map { info ->
            val drawable: Drawable = info.loadIcon(context.packageManager)
            val bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, 96, 96)
            drawable.draw(canvas)
            AppEntry(
                info.activityInfo.packageName,
                info.activityInfo.name,
                info.loadLabel(context.packageManager).toString(),
                bitmap
            )
        }
        .sortedBy { it.label.lowercase() }
        .toList()
}

private fun openApp(context: Context, app: AppEntry) {
    val intent = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_LAUNCHER)
        .setComponent(ComponentName(app.packageName, app.activityName))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val options = ActivityOptions.makeCustomAnimation(
        context,
        android.R.anim.fade_in,
        android.R.anim.fade_out
    ).toBundle()
    runCatching { context.startActivity(intent, options) }
}

@Composable
private fun AppTile(app: AppEntry, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xB82C3540), Color(0x77303945), Color(0x55202730))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = onClick
            )
            .padding(horizontal = 6.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(54.dp)
                .shadow(12.dp, CircleShape, ambientColor = Color.White.copy(alpha = 0.06f))
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF56616F), Color(0xFF252D37), Color(0xFF151A20))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = app.icon.asImageBitmap(),
                contentDescription = app.label,
                modifier = Modifier.size(34.dp),
                contentScale = ContentScale.Fit
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            app.label,
            color = Silver,
            fontSize = 10.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            minLines = 2
        )
    }
}
