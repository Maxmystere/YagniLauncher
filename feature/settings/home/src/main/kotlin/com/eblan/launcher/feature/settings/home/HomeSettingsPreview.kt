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
package com.eblan.launcher.feature.settings.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.eblan.launcher.domain.grid.getPageIndicatorHeight
import com.eblan.launcher.domain.model.preview.PreviewItem
import com.eblan.launcher.domain.model.userdata.HomeSettings
import com.eblan.launcher.domain.model.userdata.TextColor
import com.eblan.launcher.ui.component.PageIndicator
import com.eblan.launcher.ui.preview.GridItemPreviewRow
import com.eblan.launcher.ui.preview.PreviewGridItem
import com.eblan.launcher.ui.preview.PreviewItemIcon
import com.eblan.launcher.ui.preview.getHomeCellSizes
import com.eblan.launcher.ui.preview.getPreviewTextColor
import com.eblan.launcher.ui.util.getBackgroundColor
import com.eblan.launcher.ui.util.getGridItemTextColor

/** Shows applications like the pages of the home screen do. */
@Composable
internal fun HomeGridItemPreview(
    previewItems: List<PreviewItem>,
    homeSettings: HomeSettings,
    systemTextColor: TextColor,
    modifier: Modifier = Modifier,
) {
    GridItemPreviewRow(
        // Item Data
        previewItems = previewItems,
        gridItemSettings = homeSettings.gridItemSettings,
        // Appearance
        textColor = getPreviewTextColor(
            gridItemSettings = homeSettings.gridItemSettings,
            systemTextColor = systemTextColor,
            systemCustomTextColor = homeSettings.gridItemSettings.customTextColor,
        ),
        cellSize = getHomeCellSizes(homeSettings).grid,
        // Layout
        modifier = modifier,
    )
}

/**
 * Shows the first row of the dock and the navigation bar area below it.
 *
 * Only the wallpaper is visible when the dock is disabled.
 */
@Composable
internal fun DockPreview(
    previewItems: List<PreviewItem>,
    homeSettings: HomeSettings,
    systemTextColor: TextColor,
    modifier: Modifier = Modifier,
) {
    val dockGridItemSettings = homeSettings.dockGridItemSettings

    // The height stays the same when the dock gets disabled, so that the settings do not move
    val dockHeight = getHomeCellSizes(homeSettings.copy(enableDock = true)).dock.height

    val navigationBarHeight = with(LocalDensity.current) {
        WindowInsets.systemBars.getBottom(this).toDp()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(dockHeight + navigationBarHeight),
    ) {
        if (homeSettings.enableDock) {
            Spacer(
                modifier = Modifier
                    .matchParentSize()
                    .padding(homeSettings.dockPadding.dp)
                    .padding(bottom = if (homeSettings.addDockBottomPadding) navigationBarHeight else 0.dp)
                    .background(
                        color = getBackgroundColor(
                            backgroundColor = homeSettings.dockBackgroundColor,
                            customBackgroundColor = homeSettings.dockCustomBackgroundColor,
                        ),
                        shape = RoundedCornerShape(
                            topStart = homeSettings.dockTopStartCornerRadius.dp,
                            topEnd = homeSettings.dockTopEndCornerRadius.dp,
                            bottomStart = homeSettings.dockBottomStartCornerRadius.dp,
                            bottomEnd = homeSettings.dockBottomEndCornerRadius.dp,
                        ),
                    ),
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = navigationBarHeight),
            ) {
                repeat(homeSettings.dockColumns) { index ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                    ) {
                        previewItems.getOrNull(index)?.let { currentPreviewItem ->
                            PreviewGridItem(
                                // Item Data
                                label = currentPreviewItem.label,
                                gridItemSettings = dockGridItemSettings,
                                // Appearance
                                textColor = getPreviewTextColor(
                                    gridItemSettings = dockGridItemSettings,
                                    systemTextColor = systemTextColor,
                                    systemCustomTextColor = homeSettings.gridItemSettings.customTextColor,
                                ),
                                // Layout
                                modifier = Modifier.fillMaxSize(),
                            ) { currentModifier ->
                                PreviewItemIcon(
                                    previewItem = currentPreviewItem,
                                    modifier = currentModifier,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Shows the page indicator, which goes through its pages each time another type is selected. */
@Composable
internal fun PageIndicatorPreview(
    homeSettings: HomeSettings,
    systemTextColor: TextColor,
    modifier: Modifier = Modifier,
) {
    val pageCount = homeSettings.pageCount.coerceAtLeast(MIN_PREVIEW_PAGE_COUNT)

    val pagerState = rememberPagerState(pageCount = { pageCount })

    LaunchedEffect(homeSettings.pageIndicatorType) {
        for (page in 1 until pageCount) {
            pagerState.animateScrollToPage(page)
        }

        pagerState.animateScrollToPage(0)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp),
        contentAlignment = Alignment.Center,
    ) {
        PageIndicator(
            // Pager State and Pagination
            gridHorizontalPagerState = pagerState,
            pageCount = pageCount,
            infiniteScroll = false,
            // Appearance and Layout
            color = getGridItemTextColor(
                // Grid Item Text Colors
                gridItemTextColor = homeSettings.gridItemSettings.textColor,
                gridItemCustomTextColor = homeSettings.gridItemSettings.customTextColor,
                // System Text Colors
                systemTextColor = systemTextColor,
                systemCustomTextColor = homeSettings.gridItemSettings.customTextColor,
            ),
            pageIndicatorType = homeSettings.pageIndicatorType,
            modifier = Modifier.height(getPageIndicatorHeight(homeSettings.pageIndicatorType).dp),
        )

        // Lets the user swipe between the pages
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.matchParentSize(),
        ) {
            Spacer(modifier = Modifier.fillMaxSize())
        }
    }
}

private const val MIN_PREVIEW_PAGE_COUNT = 3
