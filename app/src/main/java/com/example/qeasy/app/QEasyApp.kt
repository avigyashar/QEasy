package com.example.qeasy.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.qeasy.auth.ui.RegisterScreen
import com.example.qeasy.queue.ui.ConfirmationScreen
import com.example.qeasy.queue.ui.JoinByCodeScreen
import com.example.qeasy.queue.ui.QrScanScreen
import com.example.qeasy.queue.ui.ServiceDetailsScreen
import com.example.qeasy.queue.ui.ServiceListScreen
import com.example.qeasy.queue.ui.WalkInScreen
import com.example.qeasy.session.SessionViewModel

/**
 * Navigation for the register + queue features. To merge with the team's app, call this from the
 * shared MainActivity (or move the composable() blocks into the team's NavHost).
 */
@Composable
fun QEasyApp(session: SessionViewModel, modifier: Modifier = Modifier) {
    val nav = rememberNavController()
    val sessionState by session.state.collectAsStateWithLifecycle()
    val pendingCode by session.pendingJoinCode.collectAsStateWithLifecycle()
    val start = remember { if (session.initialUid == null) Routes.REGISTER else Routes.SERVICES }

    fun goToRegister() {
        nav.navigate(Routes.REGISTER) { launchSingleTop = true }
    }

    fun openConfirmation(serviceId: String, date: String, already: Boolean, leaving: String) {
        nav.navigate(Routes.confirmation(serviceId, date, already)) {
            popUpTo(leaving) { inclusive = true }
        }
    }

    NavHost(navController = nav, startDestination = start, modifier = modifier) {
        composable(Routes.REGISTER) {
            RegisterScreen(
                notice = if (pendingCode != null) "Create an account or log in to join this queue." else null,
                onRegistered = {
                    // If a QR link is waiting, the effect below continues to it.
                    if (nav.currentDestination?.route == Routes.REGISTER && session.pendingJoinCode.value == null) {
                        nav.navigate(Routes.SERVICES) { popUpTo(Routes.REGISTER) { inclusive = true } }
                    }
                },
                onLogIn = { nav.navigate(Routes.LOGIN) },
                onContinueAsGuest = { nav.navigate(Routes.SERVICES) },
            )
        }
        composable(Routes.LOGIN) { LoginPlaceholderScreen(onBack = { nav.popBackStack() }) }
        composable(Routes.SERVICES) {
            ServiceListScreen(
                isSignedIn = sessionState.uid != null,
                canAddWalkIns = sessionState.role.canAddWalkIns,
                onOpenService = { nav.navigate(Routes.service(it)) },
                onScanQr = {
                    if (sessionState.uid == null) goToRegister() else nav.navigate(Routes.SCAN)
                },
                onWalkIn = { nav.navigate(Routes.WALKIN) },
                onSignOut = {
                    session.signOut()
                    nav.navigate(Routes.REGISTER) {
                        popUpTo(Routes.SERVICES) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onCreateAccount = { goToRegister() },
            )
        }
        composable(
            Routes.SERVICE,
            arguments = listOf(navArgument("serviceId") { type = NavType.StringType }),
        ) { entry ->
            val serviceId = entry.arguments?.getString("serviceId").orEmpty()
            ServiceDetailsScreen(
                onBack = { nav.popBackStack() },
                onJoined = { r -> openConfirmation(serviceId, r.date, r.alreadyJoined, Routes.SERVICE) },
                onNeedLogin = { goToRegister() },
            )
        }
        composable(Routes.SCAN) {
            QrScanScreen(
                onBack = { nav.popBackStack() },
                onCode = { code -> nav.navigate(Routes.joinCode(code)) },
            )
        }
        composable(
            Routes.JOIN_CODE,
            arguments = listOf(navArgument("code") { type = NavType.StringType }),
        ) { entry ->
            val code = entry.arguments?.getString("code").orEmpty()
            JoinByCodeScreen(
                onJoined = { r -> openConfirmation(code, r.date, r.alreadyJoined, Routes.JOIN_CODE) },
                onBack = { nav.popBackStack() },
                onNeedLogin = { goToRegister() },
            )
        }
        composable(
            Routes.CONFIRMATION,
            arguments = listOf(
                navArgument("serviceId") { type = NavType.StringType },
                navArgument("date") { type = NavType.StringType },
                navArgument("already") { type = NavType.BoolType; defaultValue = false },
            ),
        ) {
            ConfirmationScreen(
                onDone = {
                    if (!nav.popBackStack(Routes.SERVICES, inclusive = false)) {
                        nav.navigate(Routes.SERVICES) { popUpTo(0) }
                    }
                },
            )
        }
        composable(Routes.WALKIN) { WalkInScreen(onBack = { nav.popBackStack() }) }
    }

    // A qeasy://join?code=... link (phone camera or in-app) waiting for the user to be signed in.
    LaunchedEffect(pendingCode, sessionState.uid) {
        val code = pendingCode ?: return@LaunchedEffect
        if (sessionState.uid == null) {
            if (nav.currentDestination?.route != Routes.REGISTER) goToRegister()
        } else {
            session.consumePendingJoin()
            val route = nav.currentDestination?.route
            if (route == Routes.REGISTER || route == Routes.LOGIN) {
                nav.navigate(Routes.SERVICES) {
                    popUpTo(Routes.REGISTER) { inclusive = true }
                    launchSingleTop = true
                }
            }
            nav.navigate(Routes.joinCode(code))
        }
    }
}
