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
package com.eblan.launcher.feature.home.screen.pager

import android.content.ContextWrapper
import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.eblan.launcher.domain.model.application.EblanApplicationInfo
import com.eblan.launcher.domain.model.application.EblanApplicationInfoGroup
import com.eblan.launcher.domain.model.getEblanAction
import com.eblan.launcher.domain.model.userdata.GestureSettings
import com.eblan.launcher.feature.home.model.SharedElementKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.lang.reflect.Proxy

class PagerScreenStateTest {
    private val pagerScreenState = getPagerScreenState()

    private var isVisibleOverlay = true

    private var hasOpenFolders = true

    @Test
    fun `returns to the home screen after leaving the search`() {
        pagerScreenState.openApplicationScreen()
        pagerScreenState.openSearchScreen()

        leaveSearchScreen()

        assertFalse(pagerScreenState.showSearchScreen)
        assertFalse(pagerScreenState.showApplicationScreen)
        assertTrue(pagerScreenState.isAvailableSystemNavigation)
    }

    @Test
    fun `closes the menu of a search result after leaving the search`() {
        pagerScreenState.openApplicationScreen()
        pagerScreenState.openSearchScreen()
        pagerScreenState.longPressEblanApplicationInfo(
            eblanApplicationInfo = getEblanApplicationInfo(),
            imageBitmap = null,
            intOffset = IntOffset.Zero,
            intSize = IntSize.Zero,
            newSharedElementKey = SharedElementKey(
                id = "app",
                parent = SharedElementKey.Parent.Search,
            ),
            onUpdateIsVisibleOverlay = {},
        )

        leaveSearchScreen()

        assertFalse(pagerScreenState.showEblanApplicationInfoMenu)
        assertNull(pagerScreenState.selectedEblanApplicationInfo)
        assertFalse(isVisibleOverlay)
    }

    @Test
    fun `closes the folders and widgets of a search result after leaving the search`() {
        pagerScreenState.openApplicationScreen()
        pagerScreenState.openSearchScreen()
        pagerScreenState.openAppWidgetScreen(
            EblanApplicationInfoGroup(
                serialNumber = 0L,
                packageName = "com.example",
                icon = null,
                label = null,
            ),
        )

        leaveSearchScreen()

        assertNull(pagerScreenState.eblanApplicationInfoGroup)
        assertFalse(hasOpenFolders)
    }

    @Test
    fun `keeps the app drawer open when there was no search`() {
        pagerScreenState.openApplicationScreen()

        leaveSearchScreen()

        assertTrue(pagerScreenState.showApplicationScreen)
        assertTrue(isVisibleOverlay)
        assertTrue(hasOpenFolders)
    }

    private fun leaveSearchScreen() {
        pagerScreenState.leaveSearchScreen(
            onUpdateIsVisibleOverlay = { isVisibleOverlay = it },
            onResetFolderEblanApplicationInfoEntries = { hasOpenFolders = false },
        )
    }

    private fun getPagerScreenState() = PagerScreenState(
        density = Density(3f),
        screenHeight = 2400,
        androidAppWidgetManagerWrapper = unused(),
        androidLauncherAppsWrapper = unused(),
        androidStatusBarManagerWrapper = unused(),
        scope = CoroutineScope(Dispatchers.Unconfined + ImmediateFrameClock()),
        context = ContextWrapper(null),
        androidUserManagerWrapper = unused(),
        pinItemRequestWrapper = unused(),
        gestureSettings = GestureSettings(
            doubleTap = getEblanAction(),
            swipeUp = getEblanAction(),
            swipeDown = getEblanAction(),
        ),
        wallpaperScroll = false,
        lockMovement = false,
        pageCount = 1,
        infiniteScroll = false,
        initialPage = 0,
        dockInfiniteScroll = false,
        dockInitialPage = 0,
        dockPageCount = 1,
        androidWallpaperManagerWrapper = unused(),
        onGetPinGridItem = {},
        onResetPinGridItem = {},
        onRecordAppLaunch = { _, _ -> },
    )

    private fun getEblanApplicationInfo() = EblanApplicationInfo(
        componentName = "com.example/.Main",
        serialNumber = 0L,
        packageName = "com.example",
        icon = null,
        label = "Example",
        customIcon = null,
        customLabel = null,
        isHidden = false,
        firstInstallTime = 0L,
        lastUpdateTime = 0L,
        flags = 0,
        folderIndex = 0,
        folderId = null,
    )

    /** Creates a [T] that fails when it is used. */
    private inline fun <reified T> unused(): T = Proxy.newProxyInstance(
        T::class.java.classLoader,
        arrayOf(T::class.java),
    ) { _, method, _ -> error("${method.name} is not needed to open or close screens") } as T

    /** Finishes animations at once, with a frame every 16 milliseconds. */
    private class ImmediateFrameClock : MonotonicFrameClock {
        private var frameTimeNanos = 0L

        override suspend fun <R> withFrameNanos(onFrame: (frameTimeNanos: Long) -> R): R {
            frameTimeNanos += 16_000_000L

            return onFrame(frameTimeNanos)
        }
    }
}
