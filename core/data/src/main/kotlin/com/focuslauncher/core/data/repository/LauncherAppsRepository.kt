package com.focuslauncher.core.data.repository

import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.os.UserHandle
import android.os.UserManager
import com.focuslauncher.core.data.db.dao.AppTagMappingDao
import com.focuslauncher.core.data.db.entity.AppTagMappingEntity
import com.focuslauncher.core.domain.model.AppCategory
import com.focuslauncher.core.domain.model.AppIdentity
import com.focuslauncher.core.domain.model.AppVisibility
import com.focuslauncher.core.domain.model.LauncherAppItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * F16 — Real Android LauncherApps discovery + persistent user-controlled visibility.
 * Uses (packageName, userSerialNumber) so personal, Work Profile, and Dual Apps stay distinct.
 */
class LauncherAppsRepository(
    private val context: Context,
    private val appTagMappingDao: AppTagMappingDao
) {
    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager

    fun observeAllApps(): Flow<List<LauncherAppItem>> =
        appTagMappingDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    fun observeVisibleLauncherApps(): Flow<List<LauncherAppItem>> =
        appTagMappingDao.observeVisibleInLauncher().map { entities -> entities.map { it.toDomain() } }

    fun observePinnedHomeApps(): Flow<List<LauncherAppItem>> =
        appTagMappingDao.observePinnedHome().map { entities -> entities.map { it.toDomain() } }

    fun observeHiddenCount(): Flow<Int> = appTagMappingDao.observeHiddenCount()

    /**
     * Synchronizes currently installed launchable apps with Room without overwriting
     * any explicit visibility choices already saved by the user.
     */
    suspend fun syncInstalledApps(): List<LauncherAppItem> = withContext(Dispatchers.IO) {
        val ownPackage = context.packageName
        val existingByKey = appTagMappingDao.getAllOnce().associateBy { it.compositeKey }
        val now = System.currentTimeMillis()
        val discovered = mutableListOf<AppTagMappingEntity>()

        for (profile: UserHandle in userManager.userProfiles) {
            val serial = userManager.getSerialNumberForUser(profile)
            val activities: List<LauncherActivityInfo> = runCatching {
                launcherApps.getActivityList(null, profile)
            }.getOrDefault(emptyList())

            val seenPackages = HashSet<String>()
            for (activityInfo in activities) {
                val pkg = activityInfo.applicationInfo.packageName
                if (pkg == ownPackage || !seenPackages.add(pkg)) continue

                val key = AppIdentity(pkg, serial).compositeKey
                val label = activityInfo.label?.toString()?.trim().takeUnless { it.isNullOrEmpty() } ?: pkg
                val existing = existingByKey[key]
                if (existing != null) {
                    discovered += existing.copy(cachedLabel = label)
                } else {
                    val heuristic = classifyDefaultApp(pkg, label, activityInfo.applicationInfo)
                    discovered += AppTagMappingEntity(
                        compositeKey = key,
                        packageName = pkg,
                        userSerialNumber = serial,
                        cachedLabel = label,
                        category = heuristic.category.name,
                        visibility = heuristic.defaultVisibility.name,
                        isDistraction = heuristic.isDistraction,
                        isEssential = heuristic.isEssential,
                        pinnedOrder = if (heuristic.defaultVisibility == AppVisibility.PINNED_HOME) 10 else Int.MAX_VALUE,
                        updatedAtMs = now
                    )
                }
            }
        }

        if (discovered.isNotEmpty()) {
            appTagMappingDao.upsertAll(discovered)
        }
        discovered.map { it.toDomain() }
    }

    suspend fun updateAppVisibility(
        identity: AppIdentity,
        visibility: AppVisibility,
        isDistraction: Boolean? = null,
        pinnedOrder: Int = if (visibility == AppVisibility.PINNED_HOME) 50 else Int.MAX_VALUE
    ) = withContext(Dispatchers.IO) {
        val existing = appTagMappingDao.getAllOnce().firstOrNull { it.compositeKey == identity.compositeKey }
            ?: return@withContext
        appTagMappingDao.updateVisibility(
            compositeKey = identity.compositeKey,
            visibility = visibility.name,
            isDistraction = isDistraction ?: existing.isDistraction,
            pinnedOrder = pinnedOrder,
            updatedAtMs = System.currentTimeMillis()
        )
    }

    /**
     * Batch-applies the user's F16 onboarding selection:
     * selected apps stay visible (or pinned), unselected apps are hidden from the launcher.
     */
    suspend fun applyInitialSelection(
        pinnedKeys: Set<String>,
        visibleDrawerKeys: Set<String>,
        distractionKeys: Set<String>
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val all = appTagMappingDao.getAllOnce()
        var pinRank = 0
        val updated = all.map { entity ->
            val key = entity.compositeKey
            val visibility = when {
                key in pinnedKeys -> AppVisibility.PINNED_HOME
                key in visibleDrawerKeys -> AppVisibility.VISIBLE_DRAWER
                else -> AppVisibility.HIDDEN_FROM_LAUNCHER
            }
            val order = if (visibility == AppVisibility.PINNED_HOME) pinRank++ else Int.MAX_VALUE
            entity.copy(
                visibility = visibility.name,
                isDistraction = key in distractionKeys || (visibility == AppVisibility.HIDDEN_FROM_LAUNCHER && entity.isDistraction),
                pinnedOrder = order,
                updatedAtMs = now
            )
        }
        appTagMappingDao.upsertAll(updated)
    }

    /**
     * Launches an installed activity cleanly for the specified user profile.
     */
    fun launchApp(identity: AppIdentity): Boolean {
        val profile = userManager.getUserForSerialNumber(identity.userSerialNumber) ?: return false
        val activity = runCatching {
            launcherApps.getActivityList(identity.packageName, profile).firstOrNull()
        }.getOrNull() ?: return false
        return runCatching {
            val component: ComponentName = activity.componentName
            launcherApps.startMainActivity(component, profile, null, null)
            true
        }.getOrDefault(false)
    }

    private data class DefaultClassification(
        val category: AppCategory,
        val defaultVisibility: AppVisibility,
        val isDistraction: Boolean,
        val isEssential: Boolean
    )

    private fun classifyDefaultApp(
        packageName: String,
        label: String,
        appInfo: ApplicationInfo
    ): DefaultClassification {
        val lower = "$packageName ${label.lowercase()}"
        val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0

        val distractionKeywords = listOf(
            "instagram", "tiktok", "musically", "snapchat", "facebook", "twitter", "x.android",
            "reddit", "youtube", "netflix", "twitch", "threads", "pinterest", "9gag", "clash",
            "candycrush", "pubg", "roblox", "freefire", "brawlstars"
        )
        if (distractionKeywords.any { lower.contains(it) } || appInfo.category == ApplicationInfo.CATEGORY_GAME) {
            return DefaultClassification(
                category = if (appInfo.category == ApplicationInfo.CATEGORY_GAME) AppCategory.GAMES else AppCategory.SOCIAL_DISTRACTION,
                defaultVisibility = AppVisibility.HIDDEN_FROM_LAUNCHER,
                isDistraction = true,
                isEssential = false
            )
        }

        val essentialKeywords = listOf("dialer", "phone", "contacts", "messaging", "sms", "camera", "clock", "calendar", "settings")
        if (essentialKeywords.any { lower.contains(it) }) {
            return DefaultClassification(
                category = AppCategory.UTILITY,
                defaultVisibility = AppVisibility.PINNED_HOME,
                isDistraction = false,
                isEssential = true
            )
        }

        val workKeywords = listOf("docs", "sheets", "obsidian", "notion", "anki", "github", "termux", "slack", "teams", "mail", "gmail")
        if (workKeywords.any { lower.contains(it) } || appInfo.category == ApplicationInfo.CATEGORY_PRODUCTIVITY) {
            return DefaultClassification(
                category = AppCategory.WORK,
                defaultVisibility = AppVisibility.VISIBLE_DRAWER,
                isDistraction = false,
                isEssential = false
            )
        }

        return DefaultClassification(
            category = if (isSystem) AppCategory.UTILITY else AppCategory.OTHER,
            defaultVisibility = AppVisibility.VISIBLE_DRAWER,
            isDistraction = false,
            isEssential = false
        )
    }

    private fun AppTagMappingEntity.toDomain(): LauncherAppItem = LauncherAppItem(
        packageName = packageName,
        userSerialNumber = userSerialNumber,
        label = cachedLabel,
        category = runCatching { AppCategory.valueOf(category) }.getOrDefault(AppCategory.OTHER),
        visibility = runCatching { AppVisibility.valueOf(visibility) }.getOrDefault(AppVisibility.HIDDEN_FROM_LAUNCHER),
        isDistraction = isDistraction,
        isEssential = isEssential,
        pinnedOrder = pinnedOrder
    )
}
