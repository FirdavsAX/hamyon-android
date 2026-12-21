package uz.hamyon.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import uz.hamyon.app.R
import uz.hamyon.app.ui.budgets.BudgetsScreen
import uz.hamyon.app.ui.categories.CategoriesScreen
import uz.hamyon.app.ui.components.LocalSnackbar
import uz.hamyon.app.ui.debts.DebtEditScreen
import uz.hamyon.app.ui.debts.DebtsScreen
import uz.hamyon.app.ui.detail.DetailScreen
import uz.hamyon.app.ui.edit.EditScreen
import uz.hamyon.app.ui.history.HistoryScreen
import uz.hamyon.app.ui.home.HomeScreen
import uz.hamyon.app.ui.settings.SettingsScreen
import uz.hamyon.app.ui.stats.StatsScreen
import uz.hamyon.app.ui.theme.Hamyon
import uz.hamyon.app.update.UpdateViewModel

object Routes {
    const val HOME = "home"
    const val HISTORY = "history"
    const val STATS = "stats"
    const val BUDGETS = "budgets"
    const val SETTINGS = "settings"
    const val CATEGORIES = "categories"
    const val EDIT = "edit?id={id}&income={income}"
    const val DETAIL = "detail/{id}"
    const val DEBTS = "debts"
    const val DEBT_EDIT = "debt_edit?id={id}"

    fun edit(id: Long = 0, income: Boolean = false) = "edit?id=$id&income=$income"
    fun detail(id: Long) = "detail/$id"
    fun debtEdit(id: Long = 0) = "debt_edit?id=$id"
}

private data class Tab(val route: String, val label: Int, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, R.string.nav_home, Icons.Rounded.Home),
    Tab(Routes.HISTORY, R.string.nav_history, Icons.AutoMirrored.Rounded.List),
    Tab(Routes.STATS, R.string.nav_stats, Icons.Rounded.BarChart),
    Tab(Routes.BUDGETS, R.string.nav_budgets, Icons.Rounded.AccountBalanceWallet),
)

@Composable
fun HamyonApp(updates: UpdateViewModel, startAdd: Boolean, onStartAddConsumed: () -> Unit) {
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val showBar = tabs.any { it.route == route }
    val c = Hamyon.colors

    LaunchedEffect(startAdd) {
        if (startAdd) {
            nav.navigate(Routes.edit())
            onStartAddConsumed()
        }
    }

    CompositionLocalProvider(LocalSnackbar provides snackbar) {
        Scaffold(
            containerColor = c.bg,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                if (showBar) {
                    NavigationBar(containerColor = c.card, tonalElevation = 0.dp) {
                        tabs.forEachIndexed { i, tab ->
                            if (i == 2) {
                                // Centered add button between the tabs, like the mockup.
                                Box(Modifier.weight(1f).padding(top = 6.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                                    FloatingActionButton(
                                        onClick = { nav.navigate(Routes.edit()) },
                                        containerColor = c.accent,
                                        contentColor = c.onAccent,
                                        shape = RoundedCornerShape(20.dp),
                                        elevation = FloatingActionButtonDefaults.elevation(4.dp),
                                        modifier = Modifier.size(56.dp),
                                    ) { Icon(Icons.Rounded.Add, stringResource(R.string.add_transaction), Modifier.size(28.dp)) }
                                }
                            }
                            NavigationBarItem(
                                selected = route == tab.route,
                                onClick = { nav.switchTab(tab.route) },
                                icon = { Icon(tab.icon, null) },
                                label = { Text(stringResource(tab.label), maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = c.accent,
                                    selectedTextColor = c.accent,
                                    indicatorColor = c.accentBg,
                                    unselectedIconColor = c.muted,
                                    unselectedTextColor = c.muted,
                                ),
                            )
                        }
                    }
                }
            },
        ) { padding ->
            val dir = LocalLayoutDirection.current
            // Tab screens get the system-bar insets as content padding; other screens use their own top app bar.
            val tabPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 16.dp)
            NavHost(
                nav,
                startDestination = Routes.HOME,
                modifier = Modifier
                    .fillMaxSize()
                    .background(c.bg)
                    .padding(
                        start = padding.calculateStartPadding(dir),
                        end = padding.calculateEndPadding(dir),
                    ),
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        contentPadding = tabPadding,
                        onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                        onOpenBudgets = { nav.switchTab(Routes.BUDGETS) },
                        onOpenHistory = { nav.switchTab(Routes.HISTORY) },
                        onOpenTransaction = { nav.navigate(Routes.detail(it)) },
                        onOpenDebts = { nav.navigate(Routes.DEBTS) },
                    )
                }
                composable(Routes.DEBTS) {
                    DebtsScreen(
                        onBack = { nav.popBackStack() },
                        onAdd = { nav.navigate(Routes.debtEdit()) },
                        onEdit = { nav.navigate(Routes.debtEdit(it)) },
                    )
                }
                composable(
                    Routes.DEBT_EDIT,
                    arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = 0L }),
                ) { DebtEditScreen(onBack = { nav.popBackStack() }) }
                composable(Routes.HISTORY) {
                    HistoryScreen(tabPadding, onOpenTransaction = { nav.navigate(Routes.detail(it)) })
                }
                composable(Routes.STATS) { StatsScreen(tabPadding) }
                composable(Routes.BUDGETS) { BudgetsScreen(tabPadding) }
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        onBack = { nav.popBackStack() },
                        onOpenCategories = { nav.navigate(Routes.CATEGORIES) },
                        updates = updates,
                    )
                }
                composable(Routes.CATEGORIES) { CategoriesScreen(onBack = { nav.popBackStack() }) }
                composable(
                    Routes.EDIT,
                    arguments = listOf(
                        navArgument("id") { type = NavType.LongType; defaultValue = 0L },
                        navArgument("income") { type = NavType.BoolType; defaultValue = false },
                    ),
                ) { EditScreen(onBack = { nav.popBackStack() }) }
                composable(
                    Routes.DETAIL,
                    arguments = listOf(navArgument("id") { type = NavType.LongType }),
                ) {
                    DetailScreen(
                        onBack = { nav.popBackStack() },
                        onEdit = { nav.navigate(Routes.edit(it)) },
                    )
                }
            }
        }
    }
}

private fun NavHostController.switchTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
