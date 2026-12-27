package io.cosson.bonsdachat

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable

@Serializable
private object HomeRoute

@Serializable
private data class VoucherRoute(val id: Long? = null)

@Composable
fun BonsNavigation(viewModel: VouchersViewModel = viewModel()) {
    val navController = rememberNavController()
    // Unlike a plain popBackStack(), a double tap cannot close the home screen too.
    val backToHome: () -> Unit = { navController.popBackStack(HomeRoute, inclusive = false) }

    NavHost(navController, startDestination = HomeRoute) {
        composable<HomeRoute> {
            val state by viewModel.home.collectAsStateWithLifecycle()
            state?.let { home ->
                HomeScreen(
                    state = home,
                    onAdd = { navController.navigate(VoucherRoute()) { launchSingleTop = true } },
                    onOpen = { navController.navigate(VoucherRoute(it)) { launchSingleTop = true } },
                )
            }
        }
        composable<VoucherRoute> { entry ->
            val id = entry.toRoute<VoucherRoute>().id
            val vouchers by viewModel.vouchers.collectAsStateWithLifecycle()
            vouchers?.let { all ->
                val original = all.find { it.voucher.id == id }
                if (id == null || original != null) {
                    VoucherScreen(
                        original = original,
                        others = all - setOfNotNull(original),
                        onAdd = { voucher, spentCents ->
                            viewModel.add(voucher, spentCents)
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
}
