package com.karkhana.app.ui

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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

private object Routes {
    const val HOME = "home"
    const val WORKERS = "workers"
    const val MACHINES = "machines"
    const val SETTINGS = "settings"
    const val SITE = "site/{siteId}"
    const val WORKER = "worker/{workerId}"
    const val MACHINE = "machine/{machineId}"

    fun site(id: Long) = "site/$id"
    fun worker(id: Long) = "worker/$id"
    fun machine(id: Long) = "machine/$id"
}

@Composable
fun KarkhanaRoot(vm: KarkhanaViewModel, state: KarkhanaUiState) {
    val navController = rememberNavController()

    fun navigateSingle(route: String) {
        navController.navigate(route) { launchSingleTop = true }
    }

    var showQuickActions by rememberSaveable { mutableStateOf(false) }
    var showAddSite by rememberSaveable { mutableStateOf(false) }
    var showAddWorker by rememberSaveable { mutableStateOf(false) }
    var showAddMachine by rememberSaveable { mutableStateOf(false) }
    var showAddPayment by rememberSaveable { mutableStateOf(false) }
    var moveMachineId by rememberSaveable { mutableStateOf<Long?>(null) }

    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                state = state,
                vm = vm,
                onOpenSite = { navigateSingle(Routes.site(it)) },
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
                onAddWorker = { showAddWorker = true }
            )
        }

        composable(Routes.MACHINES) {
            MachinesDirectoryScreen(
                state = state,
                vm = vm,
                onBack = { navController.popBackStack() },
                onOpenMachine = { navigateSingle(Routes.machine(it)) },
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
            arguments = listOf(navArgument("siteId") { type = NavType.LongType })
        ) { entry ->
            val siteId = entry.arguments?.getLong("siteId") ?: return@composable
            SiteDetailScreen(
                siteId = siteId,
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
                onBack = { navController.popBackStack() }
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
                onBack = { navController.popBackStack() }
            )
        }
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
                vm.saveSite(site) { newId ->
                    showAddSite = false
                    navigateSingle(Routes.site(newId))
                }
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
                vm.saveWorker(null, name, phone, role, photo, siteId, wage, eff)
                showAddWorker = false
            },
            onDismiss = { showAddWorker = false }
        )
    }

    if (showAddMachine) {
        MachineFormSheet(
            existing = null,
            state = state,
            defaultSiteId = state.godownSite?.id,
            onSave = { name, type, serial, st, loc, photo, notes ->
                vm.saveMachine(null, name, type, serial, st, loc, photo, notes)
                showAddMachine = false
            },
            onDismiss = { showAddMachine = false }
        )
    }

    if (showAddPayment) {
        PaymentFormSheet(
            state = state,
            defaultSiteId = null,
            onSave = { p ->
                vm.savePayment(p)
                showAddPayment = false
            },
            onDismiss = { showAddPayment = false }
        )
    }

    moveMachineId?.let { id ->
        val machine = state.machines.firstOrNull { it.id == id }
        if (machine == null) {
            moveMachineId = null
        } else {
            MoveMachineSheet(
                machine = machine,
                state = state,
                onMove = { to, st, note, photo ->
                    vm.moveMachine(machine, to, st, note, photo)
                    moveMachineId = null
                },
                onDismiss = { moveMachineId = null }
            )
        }
    }
}
