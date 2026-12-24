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

import android.app.Activity
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.LauncherApps.PinItemRequest
import androidx.activity.result.ActivityResult
import androidx.compose.ui.unit.Density
import com.eblan.launcher.domain.model.getEblanAction
import com.eblan.launcher.domain.model.getGridItemSettings
import com.eblan.launcher.domain.model.grid.Associate
import com.eblan.launcher.domain.model.grid.GridItem
import com.eblan.launcher.domain.model.grid.GridItemData
import com.eblan.launcher.domain.model.grid.MoveGridItemResult
import com.eblan.launcher.feature.home.model.Drag
import com.eblan.launcher.feature.home.model.GridItemSource
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.lang.reflect.Proxy

/** Uses a screen of 360 x 800 dp with 3 pixels per dp, a dock of 100 dp and a page indicator of 20 dp. */
class DropGridItemHelperTest {
    private val appWidgetManagerWrapper = FakeAndroidAppWidgetManagerWrapper()

    @Test
    fun `tells a new widget the size of its cells`() = runTest {
        dropNewWidget(getWidgetGridItem(columnSpan = 4, rowSpan = 2))

        assertEquals(mapOf(APP_WIDGET_ID to (288 to 272)), appWidgetManagerWrapper.appWidgetSizes)
    }

    @Test
    fun `tells a new widget in the dock the size of its dock cells`() = runTest {
        dropNewWidget(
            getWidgetGridItem(
                columnSpan = 2,
                rowSpan = 1,
                associate = Associate.Dock,
            ),
        )

        assertEquals(mapOf(APP_WIDGET_ID to (180 to 100)), appWidgetManagerWrapper.appWidgetSizes)
    }

    @Test
    fun `tells a widget that another app asked to add its size`() = runTest {
        dropNewWidget(
            gridItem = getWidgetGridItem(
                columnSpan = 2,
                rowSpan = 1,
                associate = Associate.Dock,
            ),
            gridItemSource = GridItemSource.Pin(getPinItemRequest()),
        )

        assertEquals(mapOf(APP_WIDGET_ID to (180 to 100)), appWidgetManagerWrapper.appWidgetSizes)
    }

    @Test
    fun `tells a widget its size after the user allows adding it`() {
        allowNewWidget(getWidgetGridItem(columnSpan = 4, rowSpan = 2))

        assertEquals(mapOf(APP_WIDGET_ID to (288 to 272)), appWidgetManagerWrapper.appWidgetSizes)
    }

    @Test
    fun `tells a widget in the dock its size after the user allows adding it`() {
        allowNewWidget(
            getWidgetGridItem(
                columnSpan = 2,
                rowSpan = 1,
                associate = Associate.Dock,
            ),
        )

        assertEquals(mapOf(APP_WIDGET_ID to (180 to 100)), appWidgetManagerWrapper.appWidgetSizes)
    }

    private fun allowNewWidget(gridItem: GridItem) {
        handleAppWidgetLauncherResult(
            // Result and Manager
            androidAppWidgetManagerWrapper = appWidgetManagerWrapper,
            moveGridItemResult = MoveGridItemResult(
                isSuccess = true,
                movingGridItem = gridItem,
                conflictingGridItem = null,
            ),
            result = ActivityResult(
                resultCode = Activity.RESULT_OK,
                data = object : Intent() {
                    override fun getIntExtra(
                        name: String?,
                        defaultValue: Int,
                    ): Int = APP_WIDGET_ID
                },
            ),
            lastAppWidgetId = APP_WIDGET_ID,
            // Screen and Grid Configuration
            columns = 5,
            density = Density(3f),
            rows = 5,
            dockColumns = 4,
            dockRows = 1,
            safeDrawingWidth = 1_080,
            safeDrawingHeight = 2_400,
            dockHeightPx = 300,
            pageIndicatorHeightPx = 60,
            // Callbacks
            onUpdateWidgetGridItem = {},
            onResetGridAfterDeleteGridItem = {},
            onUpdateLastAppWidgetId = {},
        )
    }

    private suspend fun dropNewWidget(
        gridItem: GridItem,
        gridItemSource: GridItemSource = GridItemSource.New,
    ) {
        handleDropGridItem(
            // Context and Environment
            context = ContextWrapper(null),
            density = Density(3f),
            // Android System Wrappers
            androidAppWidgetHostWrapper = FakeAndroidAppWidgetHostWrapper(nextAppWidgetId = APP_WIDGET_ID),
            androidAppWidgetManagerWrapper = appWidgetManagerWrapper,
            androidLauncherAppsWrapper = unused(),
            androidUserManagerWrapper = unused(),
            // Grid and Layout Configuration
            columns = 5,
            rows = 5,
            dockColumns = 4,
            dockRows = 1,
            safeDrawingHeight = 2_400,
            safeDrawingWidth = 1_080,
            dockHeightPx = 300,
            pageIndicatorHeightPx = 60,
            // Drag and Drop State
            drag = Drag.End,
            gridItemSource = gridItemSource,
            isDragging = true,
            moveGridItemResult = MoveGridItemResult(
                isSuccess = true,
                movingGridItem = gridItem,
                conflictingGridItem = null,
            ),
            lockMovement = false,
            isVisibleOverlay = true,
            // Callbacks
            onResetGridAfterDeleteGridItem = {},
            onResetGrid = {},
            onUpdateGridItemsAfterMove = {},
            onUpdateGridItemsAfterMoveNewFolder = { _, _ -> },
            onLaunchShortcutConfigIntent = {},
            onLaunchShortcutConfigIntentSenderRequest = {},
            onLaunchWidgetIntent = {},
            onUpdateAppWidgetId = {},
            onUpdateIsDragging = {},
            onUpdateWidgetGridItem = {},
            onUpdateIsVisibleOverlay = {},
        )
    }

    private fun getWidgetGridItem(
        columnSpan: Int,
        rowSpan: Int,
        associate: Associate = Associate.Grid,
    ) = GridItem(
        id = "widget",
        page = 0,
        startColumn = 0,
        startRow = 0,
        columnSpan = columnSpan,
        rowSpan = rowSpan,
        data = GridItemData.Widget(
            appWidgetId = 0,
            componentName = "com.example/.Widget",
            packageName = "com.example",
            serialNumber = 0L,
            configure = null,
            minWidth = 750,
            minHeight = 330,
            resizeMode = 3,
            minResizeWidth = 330,
            minResizeHeight = 120,
            maxResizeWidth = 0,
            maxResizeHeight = 0,
            targetCellHeight = 0,
            targetCellWidth = 0,
            preview = null,
            label = null,
            icon = null,
        ),
        associate = associate,
        override = false,
        gridItemSettings = getGridItemSettings(),
        doubleTap = getEblanAction(),
        swipeUp = getEblanAction(),
        swipeDown = getEblanAction(),
    )

    /** Only Android itself can create a [PinItemRequest], so its constructor is not public. */
    private fun getPinItemRequest(): PinItemRequest = PinItemRequest::class.java.getDeclaredConstructor()
        .apply { isAccessible = true }
        .newInstance()

    /** Creates a [T] that fails when it is used. */
    private inline fun <reified T> unused(): T = Proxy.newProxyInstance(
        T::class.java.classLoader,
        arrayOf(T::class.java),
    ) { _, method, _ -> error("${method.name} is not needed to drop a widget") } as T

    private companion object {
        const val APP_WIDGET_ID = 7
    }
}
