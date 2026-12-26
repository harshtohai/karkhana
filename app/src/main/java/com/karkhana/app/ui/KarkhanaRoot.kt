package com.karkhana.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.karkhana.app.data.db.MachineEntity
import com.karkhana.app.ui.components.*
import com.karkhana.app.ui.screens.*
import com.karkhana.app.ui.state.KarkhanaUiState
import com.karkhana.app.ui.state.KarkhanaViewModel
import kotlinx.coroutines.launch

private object Routes {
    const val HOME = "home"
    const val WORKERS = "workers"
    const val MACHINES = "machines"
    const val SETTINGS = "settings"
    const val SITE = "site/{siteId}?tab={tab}"
    const val WORKER = "worker/{workerId}"
    const val MACHINE = "machine/{machineId}"

    fun site(id: Long, tab: Int = 0) = "site/$id?tab=$tab"
    fun worker(id: Long) = "worker/$id"
    fun machine(id: Long) = "machine/$id"
}

@Composable
fun KarkhanaRoot(
    vm: KarkhanaViewModel,
    state: KarkhanaUiState,
    isDark: Boolean = false,
    initialShortcut: String? = null,
    shortcutSeq: Int = 0
) {
    val navController = rememberNavController()

    fun navigateSingle(route: String) {
        if (route == Routes.WORKERS || route == Routes.MACHINES || route == Routes.SETTINGS) {
            navController.navigate(route) {
                popUpTo(Routes.HOME) { saveState = false }
                launchSingleTop = true
            }
        } else {
            val popped = runCatching { navController.popBackStack(route, inclusive = false) }.getOrDefault(false)
            if (!popped) {
                navController.navigate(route) { launchSingleTop = true }
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val s = com.karkhana.app.ui.strings.LocalStrings.current
    val isHi = state.lang == com.karkhana.app.ui.strings.AppLang.HI

    fun showErrorSnackbar(msg: String = s.actionFailed) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    var showQuickActions by rememberSaveable { mutableStateOf(false) }
    var showAddSite by rememberSaveable { mutableStateOf(false) }
    var showAddWorker by rememberSaveable { mutableStateOf(false) }
    var showAddMachine by rememberSaveable { mutableStateOf(false) }
    var showAddPayment by rememberSaveable { mutableStateOf(false) }
    var moveMachineId by rememberSaveable { mutableStateOf<Long?>(null) }
    var lastHandledShortcutKey by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(state.isLoaded, initialShortcut, shortcutSeq) {
        val action = initialShortcut?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        val key = "$action#$shortcutSeq"
        if (!state.isLoaded || lastHandledShortcutKey == key) return@LaunchedEffect
        lastHandledShortcutKey = key
        val firstVisibleSite = state.orderedVisibleRealSites.firstOrNull()
        val hasAnyRealSite = state.realSites.isNotEmpty()
        when (action) {
            "attendance" -> {
                if (firstVisibleSite != null) {
                    navigateSingle(Routes.site(firstVisibleSite.id, 0))
                } else {
                    showErrorSnackbar(
                        if (!hasAnyRealSite) {
                            if (isHi) "हाज़िरी लगाने के लिए पहले साइट जोड़ें।" else "Add a site first to mark attendance."
                        } else {
                            if (isHi) "कोई चालू साइट नहीं — पहले पुरानी साइट वापस लाएँ।" else "No active sites — restore an archived site first."
                        }
                    )
                }
            }
            "payment" -> {
                if (hasAnyRealSite) {
                    showAddPayment = true
                } else {
                    showErrorSnackbar(
                        if (isHi) "पेमेंट जोड़ने के लिए पहले साइट जोड़ें।" else "Add a site first to record a payment."
                    )
                }
            }
            "photo" -> {
                if (firstVisibleSite != null) {
                    navigateSingle(Routes.site(firstVisibleSite.id, 3))
                } else {
                    showErrorSnackbar(
                        if (!hasAnyRealSite) {
                            if (isHi) "काम की फ़ोटो जोड़ने के लिए पहले साइट जोड़ें।" else "Add a site first to add a work photo."
                        } else {
                            if (isHi) "कोई चालू साइट नहीं — पहले पुरानी साइट वापस लाएँ।" else "No active sites — restore an archived site first."
                        }
                    )
                }
            }
        }
    }

    androidx.compose.foundation.layout.Box(
        modifier = androidx.compose.ui.Modifier
            .fillMaxSize()
            .background(com.karkhana.app.ui.theme.KarkhanaColors.SurfaceBg)
    ) {
    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        enterTransition = {
            androidx.compose.animation.slideInHorizontally(com.karkhana.app.ui.theme.Motion.pageTween()) { it / 10 } +
                androidx.compose.animation.fadeIn(com.karkhana.app.ui.theme.Motion.quickTween())
        },
        exitTransition = {
            androidx.compose.animation.slideOutHorizontally(com.karkhana.app.ui.theme.Motion.pageTween()) { -it / 16 }
        },
        popEnterTransition = {
            androidx.compose.animation.slideInHorizontally(com.karkhana.app.ui.theme.Motion.pageTween()) { -it / 16 }
        },
        popExitTransition = {
            androidx.compose.animation.slideOutHorizontally(com.karkhana.app.ui.theme.Motion.pageTween()) { it / 10 } +
                androidx.compose.animation.fadeOut(com.karkhana.app.ui.theme.Motion.pageTween())
        }
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                state = state,
                vm = vm,
                isDark = isDark,
                onOpenSite = { navigateSingle(Routes.site(it, 0)) },
                onOpenSiteTab = { id, tab -> navigateSingle(Routes.site(id, tab)) },
                onOpenWorker = { navigateSingle(Routes.worker(it)) },
                onOpenMachine = { navigateSingle(Routes.machine(it)) },
                onOpenWorkers = { navigateSingle(Routes.WORKERS) },
                onOpenMachines = { navigateSingle(Routes.MACHINES) },
                onOpenSettings = { navigateSingle(Routes.SETTINGS) },
                onAddSite = { showAddSite = true },
                onQuickAction = { showQuickActions = true }
            )
        }

        composable(Routes.WORKERS) {
            WorkersDirectoryScreen(
                state = state,
                vm = vm,
                onBack = { navController.popBackStack() },
                onOpenWorker = { navigateSingle(Routes.worker(it)) },
                onOpenSite = { navigateSingle(Routes.site(it, 0)) },
                onAddWorker = { showAddWorker = true }
            )
        }

        composable(Routes.MACHINES) {
            MachinesDirectoryScreen(
                state = state,
                vm = vm,
                onBack = { navController.popBackStack() },
                onOpenMachine = { navigateSingle(Routes.machine(it)) },
                onOpenSite = { navigateSingle(Routes.site(it, 1)) },
                onAddMachine = { showAddMachine = true }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                state = state,
                vm = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.SITE,
            arguments = listOf(
                navArgument("siteId") { type = NavType.LongType },
                navArgument("tab") { type = NavType.IntType; defaultValue = 0 }
            )
        ) { entry ->
            val siteId = entry.arguments?.getLong("siteId") ?: return@composable
            val initialTab = entry.arguments?.getInt("tab") ?: 0
            SiteDetailScreen(
                siteId = siteId,
                initialTab = initialTab,
                state = state,
                vm = vm,
                onBack = { navController.popBackStack() },
                onOpenWorker = { navigateSingle(Routes.worker(it)) },
                onOpenMachine = { navigateSingle(Routes.machine(it)) }
            )
        }

        composable(
            route = Routes.WORKER,
            arguments = listOf(navArgument("workerId") { type = NavType.LongType })
        ) { entry ->
            val workerId = entry.arguments?.getLong("workerId") ?: return@composable
            WorkerProfileScreen(
                workerId = workerId,
                state = state,
                vm = vm,
                onBack = { navController.popBackStack() },
                onOpenSite = { navigateSingle(Routes.site(it)) }
            )
        }

        composable(
            route = Routes.MACHINE,
            arguments = listOf(navArgument("machineId") { type = NavType.LongType })
        ) { entry ->
            val machineId = entry.arguments?.getLong("machineId") ?: return@composable
            MachineProfileScreen(
                machineId = machineId,
                state = state,
                vm = vm,
                onBack = { navController.popBackStack() },
                onOpenSite = { navigateSingle(Routes.site(it)) }
            )
        }
    }

    androidx.compose.material3.SnackbarHost(
        hostState = snackbarHostState,
        modifier = androidx.compose.ui.Modifier
            .align(androidx.compose.ui.Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 16.dp)
    )
    }

    if (showQuickActions) {
        QuickActionSheet(
            onDismiss = { showQuickActions = false },
            onAddSite = { showAddSite = true },
            onAddWorker = { showAddWorker = true },
            onAddMachine = { showAddMachine = true },
            onRecordPayment = { showAddPayment = true },
            onMoveMachine = {
                if (state.machines.size == 1) moveMachineId = state.machines.first().id
                else navigateSingle(Routes.MACHINES)
            },
            hasSites = state.realSites.isNotEmpty(),
            hasMachines = state.machines.isNotEmpty()
        )
    }

    if (showAddSite) {
        SiteFormSheet(
            existing = null,
            onSave = { site ->
                vm.saveSite(
                    site = site,
                    onError = {
                        showAddSite = false
                        showErrorSnackbar()
                    },
                    onDone = { newId ->
                        showAddSite = false
                        navigateSingle(Routes.site(newId))
                    }
                )
            },
            onDismiss = { showAddSite = false }
        )
    }

    if (showAddWorker) {
        WorkerFormSheet(
            existing = null,
            state = state,
            defaultSiteId = state.activeRealSites.firstOrNull()?.id,
            onSave = { name, phone, role, photo, siteId, wage, eff ->
                vm.saveWorker(
                    null, name, phone, role, photo, siteId, wage, eff,
                    onError = {
                        showAddWorker = false
                        showErrorSnackbar()
                    },
                    onDone = {
                        showAddWorker = false
                        if (siteId != null) {
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                val res = snackbarHostState.showSnackbar(
                                    message = "$name ${s.addedToSite} ${state.siteName(siteId, s)}",
                                    actionLabel = s.viewSite,
                                    duration = androidx.compose.material3.SnackbarDuration.Short
                                )
                                if (res == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                                    navigateSingle(Routes.site(siteId))
                                }
                            }
                        }
                    }
                )
            },
            onDismiss = { showAddWorker = false },
            onUseExisting = { existing ->
                showAddWorker = false
                navigateSingle(Routes.worker(existing.id))
            }
        )
    }

    if (showAddMachine) {
        MachineFormSheet(
            existing = null,
            state = state,
            defaultSiteId = state.godownSite?.id,
            onSave = { name, type, serial, st, loc, photo, notes ->
                vm.saveMachine(
                    null, name, type, serial, st, loc, photo, notes,
                    onError = {
                        showAddMachine = false
                        showErrorSnackbar()
                    },
                    onDone = {
                        showAddMachine = false
                        if (loc > 0L) {
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                val res = snackbarHostState.showSnackbar(
                                    message = "$name ${s.addedToSite} ${state.siteName(loc, s)}",
                                    actionLabel = s.viewSite,
                                    duration = androidx.compose.material3.SnackbarDuration.Short
                                )
                                if (res == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                                    navigateSingle(Routes.site(loc))
                                }
                            }
                        }
                    }
                )
            },
            onDismiss = { showAddMachine = false }
        )
    }

    if (showAddPayment) {
        PaymentFormSheet(
            state = state,
            defaultSiteId = null,
            onSave = { p ->
                vm.savePayment(
                    payment = p,
                    onError = {
                        showAddPayment = false
                        showErrorSnackbar()
                    },
                    onDone = {
                        showAddPayment = false
                    }
                )
            },
            onDismiss = { showAddPayment = false }
        )
    }

    moveMachineId?.let { id ->
        val machine = state.machines.firstOrNull { it.id == id }
        if (machine == null) {
            LaunchedEffect(id) { moveMachineId = null }
        } else {
            MoveMachineSheet(
                machine = machine,
                state = state,
                onMove = { to, st, note, photo ->
                    vm.moveMachine(
                        machine = machine,
                        toSiteId = to,
                        newState = st,
                        note = note,
                        photoPath = photo,
                        onError = {
                            moveMachineId = null
                            showErrorSnackbar()
                        },
                        onDone = {
                            moveMachineId = null
                        }
                    )
                },
                onDismiss = { moveMachineId = null }
            )
        }
    }
}
