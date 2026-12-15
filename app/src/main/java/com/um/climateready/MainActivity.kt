package com.um.climateready

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.um.climateready.core.notification.WeatherAlertScheduler
import com.um.climateready.core.util.DeviceLocationProvider
import com.um.climateready.core.util.DisplayRefreshHelper
import com.um.climateready.core.util.FontScalePreferences
import com.um.climateready.core.util.ThemePreferences
import com.um.climateready.data.repository.AiQuizCacheRepository
import com.um.climateready.data.repository.AssessmentRepository
import com.um.climateready.data.repository.EnvironmentRepository
import com.um.climateready.databinding.ActivityMainBinding
import com.um.climateready.feature.assessment.AssessmentActivity
import com.um.climateready.feature.explorer.ExplorerFragment
import com.um.climateready.feature.learning.LearningFragment
import com.um.climateready.feature.quiz.QuizFragment
import com.um.climateready.feature.resources.ResourcesFragment
import com.um.climateready.feature.shell.HomeFragment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var pendingRecommendedUnitId: String? = null
    private var hasRequestedStartupPermissions: Boolean = false

    private val locationAndNotificationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        lifecycleScope.launch(Dispatchers.IO) {
            EnvironmentRepository(applicationContext).fetchLiveFromNetwork()
            WeatherAlertScheduler.runImmediateCheck(applicationContext)
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(FontScalePreferences.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemePreferences.applySavedTheme(this)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        window.setBackgroundDrawableResource(R.color.bg_light)
        DisplayRefreshHelper.enableHighRefreshRate(this)
        WeatherAlertScheduler.scheduleAll(applicationContext)

        val isNightMode = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isNightMode
            isAppearanceLightNavigationBars = !isNightMode
        }

        // Handle System Bar Insets (Status Bar at top, Gesture/Nav Bar at bottom)
        ViewCompat.setOnApplyWindowInsetsListener(binding.mainRoot) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val displayCutout = insets.getInsets(WindowInsetsCompat.Type.displayCutout())
            val topPadding = maxOf(systemBars.top, displayCutout.top)

            // Top padding for content so status bar & camera notch never overlap
            binding.navHostFragment.setPadding(systemBars.left, topPadding, systemBars.right, 0)

            // Bottom padding for navigation bar so gesture bar doesn't overlap tabs
            binding.bottomNavigation.setPadding(0, 0, 0, systemBars.bottom)
            insets
        }

        // Setup BottomNavigationView (5 Tabs: Home, Learn, AI Quiz, Explorer, Directory)
        binding.bottomNavigation.setOnItemSelectedListener { menuItem ->
            loadFragmentForTab(menuItem.itemId)
        }

        // Avoid recreating the active tab on re-tap; forward deep-link if Learning is already active
        binding.bottomNavigation.setOnItemReselectedListener { menuItem ->
            if (supportFragmentManager.findFragmentById(R.id.nav_host_fragment) == null) {
                loadFragmentForTab(menuItem.itemId)
                return@setOnItemReselectedListener
            }
            if (menuItem.itemId == R.id.navigation_learning) {
                val unitId = pendingRecommendedUnitId
                if (!unitId.isNullOrBlank()) {
                    pendingRecommendedUnitId = null
                    val current = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as? LearningFragment
                    current?.openRecommendedUnit(unitId, forceResetHistory = true)
                }
            }
        }

        // Handle system Back button: return to Home tab from other tabs before exiting
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.bottomNavigation.selectedItemId != R.id.navigation_home) {
                    switchTab(R.id.navigation_home)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        // Explicitly load the initial fragment so default selection on Home isn't swallowed as a reselection
        if (savedInstanceState == null) {
            pendingRecommendedUnitId = consumeRecommendedUnitExtra(intent)
            val requestedTab = intent.getIntExtra(EXTRA_TARGET_TAB, R.id.navigation_home)
            val targetTab = if (loadFragmentForTab(requestedTab)) {
                requestedTab
            } else {
                loadFragmentForTab(R.id.navigation_home)
                R.id.navigation_home
            }
            binding.bottomNavigation.menu.findItem(targetTab)?.isChecked = true

            // Auto-generate this hour's 3 live AI quiz questions on app launch (enforces 1-hour cooldown)
            lifecycleScope.launch(Dispatchers.IO) {
                AiQuizCacheRepository.preloadCache(applicationContext)
                AiQuizCacheRepository.prefetchOnAppOpen(applicationContext)
                WeatherAlertScheduler.runImmediateCheck(applicationContext)
            }

            // First-time launch gate: require completing the Pre-Assessment before using the app
            if (AssessmentRepository(this).getLatestPreAttempt() == null) {
                startActivity(
                    Intent(this, AssessmentActivity::class.java).apply {
                        putExtra(AssessmentActivity.EXTRA_INITIAL_MODE, AssessmentActivity.MODE_START_PRE)
                        putExtra(AssessmentActivity.EXTRA_MANDATORY_PRE, true)
                    }
                )
            }
        } else {
            pendingRecommendedUnitId = savedInstanceState.getString(STATE_PENDING_UNIT_ID)
            hasRequestedStartupPermissions = savedInstanceState.getBoolean(STATE_REQUESTED_PERMS, false)
        }
    }

    override fun onResume() {
        super.onResume()
        // Only prompt for location/notification permissions once the user is past the mandatory Pre-Assessment
        if (!hasRequestedStartupPermissions && AssessmentRepository(this).getLatestPreAttempt() != null) {
            hasRequestedStartupPermissions = true
            requestLocationAndNotificationPermissionsIfNeeded()
        }
        // Keep persisted location fresh whenever the user opens/resumes the app so background alerts stay accurate
        lifecycleScope.launch(Dispatchers.IO) {
            AiQuizCacheRepository.preloadCache(applicationContext)
            DeviceLocationProvider.resolveCurrentOrSavedLocation(applicationContext)
        }
    }

    private fun requestLocationAndNotificationPermissionsIfNeeded() {
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            needed.add(Manifest.permission.ACCESS_COARSE_LOCATION)
            needed.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (needed.isNotEmpty()) {
            locationAndNotificationLauncher.launch(needed.toTypedArray())
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_PENDING_UNIT_ID, pendingRecommendedUnitId)
        outState.putBoolean(STATE_REQUESTED_PERMS, hasRequestedStartupPermissions)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingRecommendedUnitId = consumeRecommendedUnitExtra(intent)
        val targetTab = intent.getIntExtra(EXTRA_TARGET_TAB, -1)
        if (targetTab != -1) {
            if (binding.bottomNavigation.selectedItemId == targetTab) {
                if (supportFragmentManager.findFragmentById(R.id.nav_host_fragment) == null) {
                    loadFragmentForTab(targetTab)
                } else if (targetTab == R.id.navigation_learning) {
                    val unitId = pendingRecommendedUnitId
                    pendingRecommendedUnitId = null
                    val current = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as? LearningFragment
                    current?.openRecommendedUnit(unitId, forceResetHistory = true)
                }
            } else {
                switchTab(targetTab)
            }
        }
    }

    fun switchTab(menuItemId: Int) {
        binding.bottomNavigation.selectedItemId = menuItemId
    }

    private fun loadFragmentForTab(menuItemId: Int): Boolean {
        val fragment = when (menuItemId) {
            R.id.navigation_home -> HomeFragment()
            R.id.navigation_learning -> {
                val unitId = pendingRecommendedUnitId
                pendingRecommendedUnitId = null
                LearningFragment.newInstance(unitId)
            }
            R.id.navigation_quiz -> QuizFragment()
            R.id.navigation_explorer -> ExplorerFragment()
            R.id.navigation_resources -> ResourcesFragment()
            else -> return false
        }
        replaceFragment(fragment)
        return true
    }

    private fun consumeRecommendedUnitExtra(intent: Intent?): String? {
        val unitId = intent?.getStringExtra(EXTRA_RECOMMENDED_UNIT_ID)
        intent?.removeExtra(EXTRA_RECOMMENDED_UNIT_ID)
        return unitId
    }

    private fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.nav_host_fragment, fragment)
            .commit()
    }

    companion object {
        const val EXTRA_TARGET_TAB = "extra_target_tab"
        const val EXTRA_RECOMMENDED_UNIT_ID = "extra_recommended_unit_id"
        private const val STATE_PENDING_UNIT_ID = "state_pending_unit_id"
        private const val STATE_REQUESTED_PERMS = "state_requested_perms"
    }
}
