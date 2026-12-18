package com.weclean.wechatcleaner

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.weclean.wechatcleaner.model.AppScreen
import com.weclean.wechatcleaner.ui.CleanupConfirmDialog
import com.weclean.wechatcleaner.ui.CleanupPreviewSheet
import com.weclean.wechatcleaner.ui.CleanupProgressOverlay
import com.weclean.wechatcleaner.ui.CleanupResultDialog
import com.weclean.wechatcleaner.ui.HomeScreen
import com.weclean.wechatcleaner.ui.RulesScreen

@Composable
fun WeCleanApp(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.onHostResume()
    }

    val onRequestPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val packageUri = Uri.parse("package:${context.packageName}")
            try {
                context.startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, packageUri))
            } catch (e: Exception) {
                try {
                    context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                } catch (e2: Exception) {
                    Toast.makeText(
                        context,
                        "无法打开权限设置页，请手动在系统设置中为本应用开启“所有文件访问权限”",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                )
            )
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    BackHandler(enabled = state.screen == AppScreen.RULES) {
        viewModel.closeRules()
    }

    when (state.screen) {
        AppScreen.HOME -> HomeScreen(
            state = state,
            viewModel = viewModel,
            snackbarHostState = snackbarHostState,
            onRequestPermission = onRequestPermission
        )

        AppScreen.RULES -> RulesScreen(
            state = state,
            viewModel = viewModel,
            snackbarHostState = snackbarHostState
        )
    }

    val preview = state.cleanupPreview
    val progress = state.cleanupProgress

    if (progress != null) {
        CleanupProgressOverlay(progress = progress)
    } else if (preview != null) {
        if (state.confirmVisible) {
            CleanupConfirmDialog(
                preview = preview,
                onCancel = viewModel::cancelCleanupConfirmation,
                onConfirm = viewModel::confirmCleanup
            )
        } else {
            CleanupPreviewSheet(
                preview = preview,
                onDismiss = viewModel::dismissCleanupPreview,
                onContinue = viewModel::requestCleanupConfirmation
            )
        }
    }

    val result = state.cleanupResult
    if (result != null) {
        CleanupResultDialog(
            result = result,
            onDismiss = viewModel::dismissCleanupResult
        )
    }
}
