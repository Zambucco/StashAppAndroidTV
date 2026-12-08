package com.github.damontecres.stashapp.navigation

import android.util.Log
import androidx.activity.OnBackPressedCallback
import androidx.activity.addCallback
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.github.damontecres.stashapp.PinFragment
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.RootActivity
import com.github.damontecres.stashapp.util.maybeGetDestination

/**
 * Manages navigating to pages in the app
 */
interface NavigationManager {
    var previousDestination: Destination?

    fun navigate(destination: Destination)

    /**
     * End the current fragment and go to the previous one
     */
    fun goBack()

    /**
     * Drop all of the back stack and go back to the main page
     */
    fun goToMain()

    /**
     * Remove the [PinFragment]
     */
    fun clearPinFragment()

    fun addListener(listener: NavigationListener)

    companion object {
        const val DESTINATION_ARG = "destination"
    }
}

abstract class NavigationManagerParent(
    protected val activity: RootActivity,
    protected val fragmentManager: FragmentManager = activity.supportFragmentManager,
) : NavigationManager {
    private val listeners = mutableListOf<NavigationListener>()

    override var previousDestination: Destination? = null

    /**
     * A [OnBackPressedCallback] that always finishes the [RootActivity]
     */
    protected val onBackPressedCallback: OnBackPressedCallback =
        activity.onBackPressedDispatcher.addCallback(activity, false) {
            activity.finish()
        }

    init {
        fragmentManager.addOnBackStackChangedListener {
            val current = fragmentManager.findFragmentById(R.id.root_fragment)
            val dest = current?.arguments?.maybeGetDestination<Destination>()
            if (DEBUG) Log.v(TAG, "backStackChanged: current=$current, dest=${dest?.fragmentTag}")
            if (dest != null) {
                notifyListeners(previousDestination, dest, current)
                previousDestination = dest
            }
        }
    }

    protected val slideAnimDestinations =
        setOf(
            Destination.Settings,
            Destination.SettingsPin,
            Destination.ManageServers,
        )

    override fun addListener(listener: NavigationListener) {
        listeners.add(listener)
    }

    protected fun notifyListeners(
        previousDestination: Destination?,
        nextDestination: Destination,
        fragment: Fragment?,
    ) {
        if (previousDestination != nextDestination) {
            listeners.forEach { it.onNavigate(previousDestination, nextDestination, fragment) }
        }
    }

    companion object {
        private const val TAG = "NavigationManagerParent"
        private const val DEBUG = false
    }
}

interface NavigationListener {
    fun onNavigate(
        previousDestination: Destination?,
        nextDestination: Destination,
        fragment: Fragment?,
    )
}
