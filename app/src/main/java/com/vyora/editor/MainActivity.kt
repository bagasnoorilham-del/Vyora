package com.vyora.editor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.util.UnstableApi
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.vyora.editor.ui.editor.EditorWorkspaceScreen
import com.vyora.editor.ui.export.ExportScreen
import com.vyora.editor.ui.home.HomeScreen
import com.vyora.editor.ui.jjstudio.JJStudioScreen
import com.vyora.editor.ui.presets.PresetLabScreen
import com.vyora.editor.ui.pro.SettingsScreen
import com.vyora.editor.ui.pro.VyoraProScreen
import com.vyora.editor.ui.theme.VyoraColors
import com.vyora.editor.ui.theme.VyoraTheme
import com.vyora.editor.ui.viewmodel.VyoraViewModel

@UnstableApi
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#111111")),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#111111"))
        )

        setContent {
            VyoraTheme {
                Surface(modifier = Modifier.fillMaxSize().safeDrawingPadding(), color = VyoraColors.Background) {
                    val navController = rememberNavController()
                    val viewModel: VyoraViewModel = viewModel()

                    NavHost(navController = navController, startDestination = "home") {
                        composable("home") {
                            HomeScreen(
                                viewModel = viewModel,
                                onOpenEditor = { navController.navigate("editor") },
                                onOpenQuickEdit = { navController.navigate("editor") },
                                onOpenJJStudio = { navController.navigate("jj_studio") },
                                onOpenPresetLab = { navController.navigate("preset_lab") },
                                onOpenPro = { navController.navigate("pro") },
                                onOpenSettings = { navController.navigate("settings") }
                            )
                        }
                        composable("editor") {
                            EditorWorkspaceScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onOpenPresetLab = { navController.navigate("preset_lab") },
                                onOpenExport = { navController.navigate("export") }
                            )
                        }
                        composable("preset_lab") {
                            PresetLabScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                        }
                        composable("jj_studio") {
                            JJStudioScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onOpenEditor = { navController.navigate("editor") },
                                onOpenExport = { navController.navigate("export") }
                            )
                        }
                        composable("export") {
                            ExportScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                        }
                        composable("pro") {
                            VyoraProScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                        }
                        composable("settings") {
                            SettingsScreen(viewModel = viewModel, onBack = { navController.popBackStack() }, onOpenPro = { navController.navigate("pro") })
                        }
                    }
                }
            }
        }
    }
}
