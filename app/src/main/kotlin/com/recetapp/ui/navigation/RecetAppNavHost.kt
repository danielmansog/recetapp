package com.recetapp.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.ImportExport
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.recetapp.AppContainer
import com.recetapp.ui.backup.BackupScreen
import com.recetapp.ui.backup.BackupViewModel
import com.recetapp.ui.detail.RecipeDetailScreen
import com.recetapp.ui.detail.RecipeDetailViewModel
import com.recetapp.ui.editor.RecipeEditorScreen
import com.recetapp.ui.editor.RecipeEditorViewModel
import com.recetapp.ui.pantry.PantryScreen
import com.recetapp.ui.pantry.PantryViewModel
import com.recetapp.ui.recipes.RecipesScreen
import com.recetapp.ui.recipes.RecipesViewModel
import com.recetapp.ui.search.IngredientSearchScreen
import com.recetapp.ui.search.IngredientSearchViewModel
import com.recetapp.ui.theme.RecetAppThemeTokens

private sealed class TopLevelTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    data object Recipes : TopLevelTab(
        route = "recipes",
        label = "Recetas",
        selectedIcon = Icons.AutoMirrored.Filled.MenuBook,
        unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook,
    )

    data object Search : TopLevelTab(
        route = "search",
        label = "Buscar",
        selectedIcon = Icons.Filled.Search,
        unselectedIcon = Icons.Outlined.Search,
    )

    data object Pantry : TopLevelTab(
        route = "pantry",
        label = "Despensa",
        selectedIcon = Icons.Filled.Kitchen,
        unselectedIcon = Icons.Outlined.Kitchen,
    )

    data object Backup : TopLevelTab(
        route = "backup",
        label = "Backup",
        selectedIcon = Icons.Filled.ImportExport,
        unselectedIcon = Icons.Outlined.ImportExport,
    )
}

private object Routes {
    const val RECIPE_DETAIL = "recipe_detail/{recipeId}"
    const val RECIPE_EDITOR = "recipe_editor?recipeId={recipeId}"

    fun detail(recipeId: Long) = "recipe_detail/$recipeId"
    fun editor(recipeId: Long? = null) = if (recipeId != null) {
        "recipe_editor?recipeId=$recipeId"
    } else {
        "recipe_editor"
    }
}

@Composable
fun RecetAppNavHost(
    container: AppContainer,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val tabs = listOf(TopLevelTab.Recipes, TopLevelTab.Search, TopLevelTab.Pantry, TopLevelTab.Backup)
    val showBottomBar = tabs.any { tab ->
        currentDestination?.hierarchy?.any { it.route == tab.route } == true
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = if (RecetAppThemeTokens.extraColors.isDark) 0.dp else 8.dp,
                ) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelTab.Recipes.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(TopLevelTab.Recipes.route) {
                val vm: RecipesViewModel = viewModel(
                    factory = RecipesViewModel.Factory(container.repository),
                )
                RecipesScreen(
                    viewModel = vm,
                    imageLoader = container.imageLoader,
                    onRecipeClick = { id -> navController.navigate(Routes.detail(id)) },
                    onCreateRecipeClick = { navController.navigate(Routes.editor()) },
                    onGoToImportClick = {
                        navController.navigate(TopLevelTab.Backup.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }

            composable(TopLevelTab.Search.route) {
                val vm: IngredientSearchViewModel = viewModel(
                    factory = IngredientSearchViewModel.Factory(container.repository),
                )
                IngredientSearchScreen(
                    viewModel = vm,
                    imageLoader = container.imageLoader,
                    onRecipeClick = { id -> navController.navigate(Routes.detail(id)) },
                )
            }

            composable(TopLevelTab.Pantry.route) {
                val vm: PantryViewModel = viewModel(
                    factory = PantryViewModel.Factory(container.repository),
                )
                PantryScreen(
                    viewModel = vm,
                    imageLoader = container.imageLoader,
                )
            }

            composable(TopLevelTab.Backup.route) {
                val vm: BackupViewModel = viewModel(
                    factory = BackupViewModel.Factory(container.repository),
                )
                BackupScreen(
                    viewModel = vm,
                    onOpenRecipe = { id -> navController.navigate(Routes.detail(id)) },
                )
            }

            composable(
                route = Routes.RECIPE_DETAIL,
                arguments = listOf(navArgument("recipeId") { type = NavType.LongType }),
            ) { entry ->
                val recipeId = entry.arguments?.getLong("recipeId") ?: 0L
                val vm: RecipeDetailViewModel = viewModel(
                    key = "detail_$recipeId",
                    factory = RecipeDetailViewModel.Factory(recipeId, container.repository),
                )
                RecipeDetailScreen(
                    viewModel = vm,
                    imageLoader = container.imageLoader,
                    onBack = { navController.popBackStack() },
                    onEditClick = { id -> navController.navigate(Routes.editor(id)) },
                )
            }

            composable(
                route = Routes.RECIPE_EDITOR,
                arguments = listOf(
                    navArgument("recipeId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                ),
            ) { entry ->
                val rawId = entry.arguments?.getLong("recipeId") ?: -1L
                val recipeId = rawId.takeIf { it > 0L }
                val vm: RecipeEditorViewModel = viewModel(
                    key = "editor_${recipeId ?: "new"}",
                    factory = RecipeEditorViewModel.Factory(recipeId, container.repository),
                )
                RecipeEditorScreen(
                    viewModel = vm,
                    imageLoader = container.imageLoader,
                    onBack = { navController.popBackStack() },
                    onSaved = { savedId ->
                        if (recipeId == null) {
                            navController.popBackStack()
                            navController.navigate(Routes.detail(savedId))
                        } else {
                            navController.popBackStack()
                        }
                    },
                )
            }
        }
    }
}
