package com.vknxworks.ridectrl.ui.nav

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavHostController

/** One place that knows where things open. */
class Navigator(val nav: NavHostController) {

    fun navigate(route: Any) = nav.navigate(route) { launchSingleTop = true }

    /**
     * Back from a pushed screen. Ignored while a navigation is still running (a second tap, or a quick double Back,
     * arrives while the previous screen animates out) and on the root screen: popping the root left an empty
     * NavHost (a blank screen).
     */
    fun back() {
        if (shouldPop(nav.previousBackStackEntry != null, nav.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED)) nav.popBackStack()
    }

    /** Opens [route] in place of the current screen (after saving a new vehicle, its dashboard replaces the editor). */
    fun replace(route: Any) {
        val current = nav.currentBackStackEntry?.destination?.id
        nav.navigate(route) {
            launchSingleTop = true
            if (current != null) popUpTo(current) { inclusive = true }
        }
    }

    /** Back to the Garage, closing everything above it (after deleting a vehicle). */
    fun toGarage() {
        nav.popBackStack(GarageRoute, inclusive = false)
    }

    companion object {
        /** Whether Back may pop: there is a screen under this one, and this one has finished arriving. */
        fun shouldPop(hasPrevious: Boolean, currentResumed: Boolean): Boolean = hasPrevious && currentResumed
    }
}

val LocalNavigator = staticCompositionLocalOf<Navigator> { error("No navigator") }
