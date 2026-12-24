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
package com.eblan.launcher.feature.home.util

import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.net.Uri
import android.os.Process.myUserHandle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.eblan.launcher.domain.model.grid.HorizontalAlignment
import com.eblan.launcher.domain.model.grid.HorizontalArrangement
import com.eblan.launcher.domain.model.grid.VerticalAlignment
import com.eblan.launcher.domain.model.grid.VerticalArrangement
import com.eblan.launcher.domain.model.userdata.EblanAction
import com.eblan.launcher.domain.model.userdata.EblanActionType
import com.eblan.launcher.platform.launcherapps.AndroidLauncherAppsWrapper
import com.eblan.launcher.platform.statusbarmanager.AndroidStatusBarManagerWrapper
import com.eblan.launcher.platform.usermanager.AndroidUserManagerWrapper

internal val DRAG_HANDLE_SIZE = 30.dp

internal val LocalRecordAppLaunch = staticCompositionLocalOf<(serialNumber: Long, componentName: String) -> Unit> {
    { _, _ -> }
}

internal fun handleEblanAction(
    // Action
    eblanAction: EblanAction,
    // System Wrappers
    launcherApps: AndroidLauncherAppsWrapper,
    statusBarManagerWrapper: AndroidStatusBarManagerWrapper,
    // Callbacks
    onOpenAppDrawer: () -> Unit,
    onRecordAppLaunch: (serialNumber: Long, componentName: String) -> Unit,
) {
    when (eblanAction.eblanActionType) {
        EblanActionType.OpenApp -> if (launcherApps.startMainActivity(
                serialNumber = eblanAction.serialNumber,
                componentName = eblanAction.componentName,
                sourceBounds = Rect(),
            )
        ) {
            onRecordAppLaunch(
                eblanAction.serialNumber,
                eblanAction.componentName,
            )
        }

        EblanActionType.OpenAppDrawer -> onOpenAppDrawer()

        EblanActionType.OpenNotificationPanelByReflection -> {
            statusBarManagerWrapper.expandNotificationsPanel()
        }

        EblanActionType.None -> Unit
    }
}

internal fun getHorizontalAlignment(horizontalAlignment: HorizontalAlignment): Alignment.Horizontal = when (horizontalAlignment) {
    HorizontalAlignment.Start -> Alignment.Start
    HorizontalAlignment.CenterHorizontally -> Alignment.CenterHorizontally
    HorizontalAlignment.End -> Alignment.End
}

internal fun getVerticalArrangement(verticalArrangement: VerticalArrangement): Arrangement.Vertical = when (verticalArrangement) {
    VerticalArrangement.Top -> Arrangement.Top
    VerticalArrangement.Center -> Arrangement.Center
    VerticalArrangement.Bottom -> Arrangement.Bottom
}

internal fun getHorizontalArrangement(horizontalArrangement: HorizontalArrangement): Arrangement.Horizontal = when (horizontalArrangement) {
    HorizontalArrangement.Start -> Arrangement.Start
    HorizontalArrangement.Center -> Arrangement.Center
    HorizontalArrangement.End -> Arrangement.End
}

internal fun getVerticalAlignment(verticalAlignment: VerticalAlignment): Alignment.Vertical = when (verticalAlignment) {
    VerticalAlignment.Top -> Alignment.Top
    VerticalAlignment.CenterVertically -> Alignment.CenterVertically
    VerticalAlignment.Bottom -> Alignment.Bottom
}

internal fun handleOnUninstall(
    // Android Context and Wrappers
    context: Context,
    launcherApps: AndroidLauncherAppsWrapper,
    userManager: AndroidUserManagerWrapper,
    // App Target Identification
    serialNumber: Long,
    componentName: String,
    packageName: String,
    // Popup Layout
    popupIntOffset: IntOffset,
    popupIntSize: IntSize,
) {
    val userHandle =
        userManager.getUserForSerialNumber(serialNumber) ?: return

    if (userHandle != myUserHandle()) {
        launcherApps.startAppDetailsActivity(
            serialNumber = serialNumber,
            componentName = componentName,
            sourceBounds = Rect(
                popupIntOffset.x,
                popupIntOffset.y,
                popupIntOffset.x + popupIntSize.width,
                popupIntOffset.y + popupIntSize.height,
            ),
        )
    } else {
        context.startActivity(
            Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts(
                    "package",
                    packageName,
                    null,
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                sourceBounds = Rect(
                    popupIntOffset.x,
                    popupIntOffset.y,
                    popupIntOffset.x + popupIntSize.width,
                    popupIntOffset.y + popupIntSize.height,
                )
            },
        )
    }
}
