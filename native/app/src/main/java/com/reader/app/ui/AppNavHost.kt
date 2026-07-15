package com.reader.app.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.reader.app.AppContainer
import com.reader.app.ui.library.LibraryScreen
import com.reader.app.ui.library.LibraryViewModel
import com.reader.app.ui.reader.ReaderScreen
import com.reader.app.ui.reader.ReaderViewModel

object Routes {
    const val LIBRARY = "library"
    const val READER = "reader/{bookId}"
    fun reader(bookId: String) = "reader/$bookId"
}

@Composable
fun AppNavHost(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.LIBRARY) {
        composable(Routes.LIBRARY) {
            val vm: LibraryViewModel = viewModel(
                factory = viewModelFactory {
                    initializer { LibraryViewModel(container.repository, container.seeder) }
                },
            )
            LibraryScreen(
                viewModel = vm,
                onOpenBook = { bookId -> navController.navigate(Routes.reader(bookId)) },
            )
        }

        composable(
            route = Routes.READER,
            arguments = listOf(navArgument("bookId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val bookId = backStackEntry.arguments?.getString("bookId").orEmpty()
            val vm: ReaderViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        ReaderViewModel(bookId, container.repository, container.settingsStore)
                    }
                },
            )
            ReaderScreen(viewModel = vm, onBack = { navController.popBackStack() })
        }
    }
}
