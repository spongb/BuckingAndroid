package com.example.wvbucking

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.wvbucking.ui.bucking.BuckingResultScreen
import com.example.wvbucking.ui.bucking.StemInputScreen
import com.example.wvbucking.ui.game.GameScreen
import com.example.wvbucking.ui.game.LogResultScreen
import com.example.wvbucking.ui.game.ScorecardScreen
import com.example.wvbucking.ui.home.HomeScreen
import com.example.wvbucking.ui.product.ProductDetailScreen
import com.example.wvbucking.ui.product.ProductListScreen
import com.example.wvbucking.ui.theme.WVBuckingTheme
import com.example.wvbucking.viewmodel.*

class MainActivity : ComponentActivity() {

    private val productViewModel: ProductViewModel by viewModels {
        ProductViewModelFactory((application as WVBuckingApp).repository)
    }
    private val buckingViewModel: BuckingViewModel by viewModels {
        BuckingViewModelFactory((application as WVBuckingApp).repository)
    }
    private val gameViewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WVBuckingTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    WVBuckingNavigation(productViewModel, buckingViewModel, gameViewModel)
                }
            }
        }
    }
}

@Composable
fun WVBuckingNavigation(
    productViewModel: ProductViewModel,
    buckingViewModel: BuckingViewModel,
    gameViewModel: GameViewModel
) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "home") {

        // ── Home ──────────────────────────────────────────────────────────
        composable("home") {
            HomeScreen(
                onPlayGame = {
                    gameViewModel.startNewGame()
                    navController.navigate("game")
                }
            )
        }

        // ── Game flow ─────────────────────────────────────────────────────
        composable("game") {
            val logIndex by gameViewModel.logIndex.collectAsState()
            GameScreen(
                viewModel = gameViewModel,
                onBack = { navController.popBackStack("home", inclusive = false) },
                onShowResult = { navController.navigate("log_result") }
            )
        }

        composable("log_result") {
            val logIndex by gameViewModel.logIndex.collectAsState()
            val isLast = logIndex == GameViewModel.TOTAL_LOGS - 1
            LogResultScreen(
                viewModel = gameViewModel,
                isLastLog = isLast,
                onNext = {
                    if (gameViewModel.isGameOver) {
                        navController.navigate("scorecard") {
                            popUpTo("game") { inclusive = true }
                        }
                    } else {
                        navController.popBackStack("game", inclusive = false)
                    }
                }
            )
        }

        composable("scorecard") {
            ScorecardScreen(
                viewModel = gameViewModel,
                onPlayAgain = {
                    navController.navigate("game") {
                        popUpTo("scorecard") { inclusive = true }
                    }
                }
            )
        }

        // ── Optimizer tool ────────────────────────────────────────────────
        composable("stem_input") {
            StemInputScreen(
                viewModel = buckingViewModel,
                onManageProducts = { navController.navigate("product_list") },
                onShowResults = { navController.navigate("bucking_result") }
            )
        }

        composable("bucking_result") {
            BuckingResultScreen(
                viewModel = buckingViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable("product_list") {
            ProductListScreen(
                viewModel = productViewModel,
                onAddProduct = { navController.navigate("product_detail/0") },
                onProductClick = { productId -> navController.navigate("product_detail/$productId") },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = "product_detail/{productId}",
            arguments = listOf(navArgument("productId") { type = NavType.LongType })
        ) { backStackEntry ->
            val productId = backStackEntry.arguments?.getLong("productId") ?: 0L
            ProductDetailScreen(
                productId = if (productId == 0L) null else productId,
                viewModel = productViewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
