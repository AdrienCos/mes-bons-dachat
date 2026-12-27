package io.cosson.bonsdachat

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import java.time.LocalDate
import kotlinx.serialization.Serializable

@Serializable
private object HomeRoute

@Serializable
private data class ImportRoute(val uri: String)

/** The fields after [id] hold what was read in a PDF, so that they survive the end of the process. */
@Serializable
private data class VoucherRoute(
    val id: Long? = null,
    val fromPdf: Boolean = false,
    val number: String? = null,
    val initialCents: Long? = null,
    val expiry: String? = null,
    val problem: ReadingProblem? = null,
) {
    constructor(reading: VoucherReading) : this(
        fromPdf = true,
        number = reading.number,
        initialCents = reading.initialCents,
        expiry = reading.expiry?.toString(),
        problem = reading.problem,
    )

    val reading
        get() = if (fromPdf) {
            VoucherReading(number, initialCents, expiry?.let(LocalDate::parse), problem)
        } else {
            null
        }
}

@Composable
fun BonsNavigation(viewModel: VouchersViewModel = viewModel()) {
    val navController = rememberNavController()
    // Unlike a plain popBackStack(), a double tap cannot close the home screen too.
    val backToHome: () -> Unit = { navController.popBackStack(HomeRoute, inclusive = false) }
    val import: (Uri) -> Unit = { uri ->
        navController.navigate(ImportRoute(uri.toString())) { popUpTo(HomeRoute) }
    }
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(import)
    }

    NavHost(navController, startDestination = HomeRoute) {
        composable<HomeRoute> {
            val state by viewModel.home.collectAsStateWithLifecycle()
            state?.let { home ->
                HomeScreen(
                    state = home,
                    onImport = { pdfPicker.launch(arrayOf("application/pdf")) },
                    onAdd = { navController.navigate(VoucherRoute()) { launchSingleTop = true } },
                    onOpen = { navController.navigate(VoucherRoute(it)) { launchSingleTop = true } },
                )
            }
        }
        composable<ImportRoute> { entry ->
            LaunchedEffect(Unit) {
                val reading = viewModel.importPdf(entry.toRoute<ImportRoute>().uri.toUri())
                // This screen stays composed for a moment after the user leaves it.
                if (navController.currentBackStackEntry == entry) {
                    navController.navigate(VoucherRoute(reading)) { popUpTo(HomeRoute) }
                }
            }
            ImportScreen()
        }
        composable<VoucherRoute> { entry ->
            val route = entry.toRoute<VoucherRoute>()
            val vouchers by viewModel.vouchers.collectAsStateWithLifecycle()
            vouchers?.let { all ->
                val original = all.find { it.voucher.id == route.id }
                if (route.id == null || original != null) {
                    VoucherScreen(
                        original = original,
                        reading = route.reading,
                        others = all - setOfNotNull(original),
                        onAdd = { voucher, spentCents ->
                            viewModel.add(voucher, spentCents, withPdf = route.fromPdf)
                            backToHome()
                        },
                        onUpdate = {
                            viewModel.update(it)
                            backToHome()
                        },
                        onDelete = {
                            viewModel.delete(it)
                            backToHome()
                        },
                        onBack = backToHome,
                    )
                }
            }
        }
    }

    // On the home screen no form is open, so a PDF still waiting to be saved is not needed any more.
    DisposableEffect(navController) {
        val listener = NavController.OnDestinationChangedListener { _, destination, _ ->
            if (destination.hasRoute<HomeRoute>()) viewModel.discardPdf()
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose { navController.removeOnDestinationChangedListener(listener) }
    }

    val sharedPdf by viewModel.sharedPdf.collectAsStateWithLifecycle()
    val current by navController.currentBackStackEntryAsState()
    val uri = sharedPdf
    val destination = current?.destination
    // The destination is unknown at first: importing then could replace a form being restored.
    if (uri != null && destination != null) {
        val importShared = {
            viewModel.sharedPdf.value = null
            import(uri)
        }
        if (destination.hasRoute<VoucherRoute>()) {
            ReplaceFormDialog(onConfirm = importShared, onDismiss = { viewModel.sharedPdf.value = null })
        } else {
            LaunchedEffect(uri) { importShared() }
        }
    }
}

@Composable
private fun ReplaceFormDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.replace_form_title)) },
        text = { Text(stringResource(R.string.replace_form_text)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.import_pdf)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.keep_form)) } },
    )
}
