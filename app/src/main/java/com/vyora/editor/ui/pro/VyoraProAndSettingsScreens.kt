package com.vyora.editor.ui.pro

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import com.vyora.editor.BuildConfig
import com.vyora.editor.ui.components.VyoraDivider
import com.vyora.editor.ui.theme.VyoraColors
import com.vyora.editor.ui.viewmodel.VyoraViewModel

@UnstableApi
@Composable
fun VyoraProScreen(viewModel: VyoraViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val entitlement by viewModel.entitlementState.collectAsState()
    val comparison = listOf(
        Triple("Basic Editing, Trim, Split & Multi-layer", "Free", "Pro"),
        Triple("Basic Filters, Transitions & Presets", "Free", "Pro"),
        Triple("Advanced Effects & Color Curves", "—", "Pro"),
        Triple("Premium JJ & Velocity Presets", "—", "Pro"),
        Triple("Advanced Transitions (Spin, Smooth Zoom)", "—", "Pro"),
        Triple("Higher Export Options & Custom Collections", "—", "Pro")
    )

    Surface(modifier = Modifier.fillMaxSize(), color = VyoraColors.Background) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Kembali", tint = VyoraColors.PrimaryText) }
                Text("VYORA Pro", style = MaterialTheme.typography.titleLarge)
            }
            VyoraDivider()

            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                item {
                    Surface(shape = RoundedCornerShape(12.dp), color = VyoraColors.Surface, border = BorderStroke(1.dp, if (entitlement.isPro) VyoraColors.Accent else VyoraColors.Divider)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(if (entitlement.isPro) "Status: VYORA Pro Aktif" else "Status: VYORA Free", style = MaterialTheme.typography.titleLarge, color = if (entitlement.isPro) VyoraColors.Accent else VyoraColors.PrimaryText)
                            Text(entitlement.statusMessage, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(4.dp))
                            OutlinedButton(onClick = { viewModel.refreshBilling() }) { Text("Periksa Status Google Play") }
                        }
                    }
                }
                item {
                    Surface(shape = RoundedCornerShape(12.dp), color = VyoraColors.Surface, border = BorderStroke(1.dp, VyoraColors.Divider)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Perbandingan Fitur", style = MaterialTheme.typography.titleMedium)
                            comparison.forEach { (feature, free, pro) ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(feature, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), color = VyoraColors.PrimaryText)
                                    Text("$free / $pro", style = MaterialTheme.typography.labelSmall, color = VyoraColors.Accent)
                                }
                            }
                        }
                    }
                }
                if (entitlement.availableProducts.isNotEmpty()) {
                    items(entitlement.availableProducts, key = { it.productId }) { product ->
                        val price = product.subscriptionOfferDetails?.firstOrNull()?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice ?: ""
                        Surface(shape = RoundedCornerShape(12.dp), color = VyoraColors.Surface, border = BorderStroke(1.dp, VyoraColors.Accent)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(product.name, style = MaterialTheme.typography.titleMedium)
                                    Text(price, style = MaterialTheme.typography.bodySmall, color = VyoraColors.Accent)
                                }
                                Button(onClick = {
                                    val act = context as? Activity
                                    if (act != null) viewModel.getEntitlementManager().launchSubscriptionFlow(act, product)
                                }, colors = ButtonDefaults.buttonColors(containerColor = VyoraColors.Accent)) { Text("Langganan", color = VyoraColors.Background) }
                            }
                        }
                    }
                } else {
                    item {
                        Text("Integrasi Google Play Billing v7 sudah aktif. Untuk mengaktifkan pembelian nyata, daftarkan product ID 'vyora_pro_monthly' dan 'vyora_pro_yearly' pada Google Play Console.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@UnstableApi
@Composable
fun SettingsScreen(viewModel: VyoraViewModel, onBack: () -> Unit, onOpenPro: () -> Unit) {
    val entitlement by viewModel.entitlementState.collectAsState()
    Surface(modifier = Modifier.fillMaxSize(), color = VyoraColors.Background) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Kembali", tint = VyoraColors.PrimaryText) }
                Text("Pengaturan", style = MaterialTheme.typography.titleLarge)
            }
            VyoraDivider()
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { SettingsInfoCard("Aplikasi", "VYORA v${BuildConfig.VERSION_NAME} (com.vyora.editor)") }
                item { SettingsInfoCard("Tagline", "Create Beyond Limits.") }
                item { SettingsInfoCard("Rendering Engine", "Android Media3 ExoPlayer & Media3 Transformer (H.264 / AAC)") }
                item { SettingsInfoCard("Hardware 60 FPS", if (viewModel.supports60Fps) "Didukung oleh encoder perangkat" else "Perangkat mendukung hingga 30 FPS") }
                item { SettingsInfoCard("Autosave & Recovery", "Aktif — project otomatis tersimpan ke database lokal Room") }
                item {
                    Surface(shape = RoundedCornerShape(12.dp), color = VyoraColors.Surface, border = BorderStroke(1.dp, VyoraColors.Divider)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Langganan VYORA Pro", style = MaterialTheme.typography.titleMedium)
                                Text(if (entitlement.isPro) "Aktif" else "Gratis", style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(onClick = onOpenPro) { Text("Kelola") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsInfoCard(title: String, value: String) {
    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = VyoraColors.Surface, border = BorderStroke(1.dp, VyoraColors.Divider)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = VyoraColors.Accent)
            Text(value, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
