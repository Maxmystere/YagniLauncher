/*
 *
 *   Copyright 2023 Einstein Blanco
 *
 *   Licensed under the GNU General Public License v3.0 (the "License");
 *   you may not use this file except in compliance with the License.
 *   You may obtain a copy of the License at
 *
 *       https://www.gnu.org/licenses/gpl-3.0
 *
 *   Unless required by applicable law or agreed to in writing, software
 *   distributed under the License is distributed on an "AS IS" BASIS,
 *   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *   See the License for the specific language governing permissions and
 *   limitations under the License.
 *
 */
package com.eblan.launcher.domain.usecase.backup

import com.eblan.launcher.domain.model.launcherapps.EblanUser
import com.eblan.launcher.domain.model.launcherapps.EblanUserType
import com.eblan.launcher.domain.model.launcherapps.FastLauncherAppsActivityInfo
import com.eblan.launcher.domain.model.launcherapps.FastLauncherAppsShortcutInfo
import com.eblan.launcher.domain.model.launcherapps.LauncherAppsActivityInfo
import com.eblan.launcher.domain.model.launcherapps.LauncherAppsShortcutInfo
import com.eblan.launcher.domain.model.launcherapps.ShortcutConfigActivityInfo
import com.eblan.launcher.domain.model.launcherapps.ShortcutQuery
import com.eblan.launcher.domain.model.userdata.ColorSchemeSettings
import com.eblan.launcher.domain.model.userdata.ColorSource
import com.eblan.launcher.domain.model.userdata.IconShape
import com.eblan.launcher.domain.model.userdata.Theme
import com.eblan.launcher.domain.platform.LauncherAppsWrapper
import kotlinx.coroutines.flow.Flow

/** Only knows the type of each profile, which is personal unless [userTypes] has another one. */
internal class FakeLauncherAppsWrapper(private val userTypes: Map<Long, EblanUserType>) : LauncherAppsWrapper {
    override val hasShortcutHostPermission: Boolean get() = error("Not used")

    override val profileStateFlow: Flow<Int> get() = error("Not used")

    override suspend fun getActivityListWithCacheIcons(
        iconTint: Boolean,
        colorSource: ColorSource,
        customSeedColor: Int,
        iconShape: IconShape,
        theme: Theme,
        colorSchemeSettings: ColorSchemeSettings,
    ): List<LauncherAppsActivityInfo> = error("Not used")

    override suspend fun getFastActivityList(): List<FastLauncherAppsActivityInfo> = error("Not used")

    override suspend fun getActivityListWithCacheIcons(
        serialNumber: Long,
        packageName: String,
        iconTint: Boolean,
        colorSource: ColorSource,
        customSeedColor: Int,
        iconShape: IconShape,
        theme: Theme,
        colorSchemeSettings: ColorSchemeSettings,
    ): List<LauncherAppsActivityInfo> = error("Not used")

    override suspend fun getFastActivityList(
        serialNumber: Long,
        packageName: String,
    ): List<FastLauncherAppsActivityInfo> = error("Not used")

    override suspend fun getShortcutsWithCacheIcons(
        shortcutQuery: ShortcutQuery?,
    ): List<LauncherAppsShortcutInfo> = error("Not used")

    override suspend fun getFastShortcuts(
        shortcutQuery: ShortcutQuery?,
    ): List<FastLauncherAppsShortcutInfo> = error("Not used")

    override suspend fun getShortcutsByPackageNameWithCacheIcons(
        serialNumber: Long,
        packageName: String,
    ): List<LauncherAppsShortcutInfo> = error("Not used")

    override suspend fun getShortcutConfigActivityListWithCacheIcons(
        serialNumber: Long,
        packageName: String,
    ): List<ShortcutConfigActivityInfo> = error("Not used")

    override suspend fun getUser(serialNumber: Long): EblanUser = EblanUser(
        serialNumber = serialNumber,
        eblanUserType = userTypes[serialNumber] ?: EblanUserType.Personal,
        isPrivateSpaceEntryPointHidden = false,
        isPrivateSpaceLocked = false,
        isQuietModeEnabled = false,
    )

    override fun pinShortcuts(
        packageName: String,
        shortcutIds: List<String>,
        serialNumber: Long,
    ) = error("Not used")
}
