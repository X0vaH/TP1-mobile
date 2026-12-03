package com.example.tp1.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import com.example.tp1.EntrainementApplication
import com.example.tp1.repository.IEntrainementRepository
import com.example.tp1.repository.SettingsRepository
import com.example.tp1.ui.screens.AccueilScreen
import com.example.tp1.ui.screens.CreateEntrainementScreen
import com.example.tp1.ui.screens.EntrainementDetailScreen
import com.example.tp1.ui.screens.EntrainementsScreen
import com.example.tp1.viewmodel.CreateEntrainementsViewModel
import com.example.tp1.viewmodel.AccueilViewModel
import com.example.tp1.viewmodel.EntrainementDetailViewModel
import com.example.tp1.viewmodel.EntrainementsViewModel

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController()
) {
    // Le repository est partagé ; chaque écran possède son propre ViewModel.
    val context = LocalContext.current
    val app = context.applicationContext as EntrainementApplication
    val repository = app.repository

    NavHost(navController = navController, startDestination = AccueilRoute) {
        composable<AccueilRoute> {
            val accueilViewModel: AccueilViewModel =
                viewModel { AccueilViewModel(repository, app.detecteurSecousse, SettingsRepository(context)) }
            AccueilScreen(
                viewModel = accueilViewModel,
                onSeanceClick = { id -> navController.navigate(DetailRoute(id)) },
                onListClick = { navController.navigate(ListeRoute) },
                onCreerClick = { navController.navigate(CreerRoute) }
            )
        }
        composable<ListeRoute> {
            val listeViewModel: EntrainementsViewModel =
                viewModel { EntrainementsViewModel(repository) }
            EntrainementsScreen(
                viewModel = listeViewModel,
                onDetailsClick = { id -> navController.navigate(DetailRoute(id)) },
                onCreateClick = { navController.navigate(CreerRoute) },
                onBack = { navController.popBackStack() }
            )
        }
        // Lien profond tp1://seance/{id} : ouvert par la notification de rappel
        composable<DetailRoute>(
            deepLinks = listOf(navDeepLink<DetailRoute>(basePath = LIEN_PROFOND_SEANCE_BASE))
        ) { backStackEntry ->
            val route: DetailRoute = backStackEntry.toRoute()
            val detailViewModel: EntrainementDetailViewModel =
                viewModel {
                    EntrainementDetailViewModel(repository, app.suiviRepository, app.controleurSuivi, route.id)
                }
            EntrainementDetailScreen(
                onModifierClick = { navController.navigate(ModifierRoute(route.id)) },
                viewModel = detailViewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable<ModifierRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<ModifierRoute>()
            val editViewModel: CreateEntrainementsViewModel = viewModel {
                CreateEntrainementsViewModel(repository, entrainementId = route.id)
            }
            CreateEntrainementScreen(
                onBackClick = { navController.popBackStack() },
                onEntrainementCreated = { navController.popBackStack() },
                viewModel = editViewModel
            )
        }
        composable<CreerRoute> {
            val createViewModel: CreateEntrainementsViewModel =
                viewModel { CreateEntrainementsViewModel(repository) }
            CreateEntrainementScreen(
                onBackClick = { navController.popBackStack() },
                onEntrainementCreated = { navController.popBackStack() },
                viewModel = createViewModel
            )
        }
    }
}