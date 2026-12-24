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
package com.eblan.launcher.domain.usecase.grid

import com.eblan.launcher.domain.model.getEblanAction
import com.eblan.launcher.domain.model.getGridItemSettings
import com.eblan.launcher.domain.model.grid.Associate
import com.eblan.launcher.domain.model.grid.GridItem
import com.eblan.launcher.domain.model.grid.GridItemData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GridChangeSchedulerTest {
    private val applied = mutableListOf<Int>()

    private val otherGridItem = getGridItem(id = "other", startColumn = 3)

    private var job: Job? = null

    @Test
    fun `applies a change to free cells at once`() = runTest {
        val scheduler = getScheduler()

        scheduler.scheduleMove(startColumn = 1)
        runCurrent()

        assertEquals(listOf(1), applied)
    }

    @Test
    fun `ignores items on other pages`() = runTest {
        val scheduler = getScheduler()

        scheduler.scheduleMove(startColumn = 3, gridItems = listOf(otherGridItem.copy(page = 1)))
        runCurrent()

        assertEquals(listOf(3), applied)
    }

    @Test
    fun `waits until the finger rests before pushing items away`() = runTest {
        val scheduler = getScheduler()

        scheduler.scheduleMove(startColumn = 3)
        advanceTimeBy(40)
        scheduler.scheduleMove(startColumn = 3)
        advanceTimeBy(40)

        assertEquals(emptyList<Int>(), applied)

        advanceTimeBy(11)

        assertEquals(listOf(3), applied)
    }

    @Test
    fun `pushes items away while the finger keeps moving over the same target`() = runTest {
        val scheduler = getScheduler()

        repeat(24) {
            scheduler.scheduleMove(startColumn = 3)
            advanceTimeBy(10)
        }

        assertEquals(emptyList<Int>(), applied)

        repeat(3) {
            scheduler.scheduleMove(startColumn = 3)
            advanceTimeBy(10)
        }

        assertEquals(3, applied.first())
    }

    @Test
    fun `does not push items away that are passed over`() = runTest {
        val scheduler = getScheduler()

        scheduler.scheduleMove(startColumn = 3)
        advanceTimeBy(40)
        scheduler.scheduleMove(startColumn = 4)
        advanceUntilIdle()

        assertEquals(listOf(4), applied)
    }

    @Test
    fun `does not restart a change that is being applied`() = runTest {
        val scheduler = getScheduler()

        repeat(5) {
            scheduler.scheduleMove(startColumn = 1, duration = 30)
            advanceTimeBy(5)
        }
        scheduler.cancelPending(job)
        advanceUntilIdle()

        assertEquals(listOf(1), applied)
    }

    @Test
    fun `cancels a change that is still waiting`() = runTest {
        val scheduler = getScheduler()

        scheduler.scheduleMove(startColumn = 3)
        advanceTimeBy(10)
        scheduler.cancelPending(job)
        advanceUntilIdle()

        assertEquals(emptyList<Int>(), applied)
    }

    @Test
    fun `applies a waiting change at once when it is finished`() = runTest {
        val scheduler = getScheduler()

        scheduler.scheduleMove(startColumn = 3, duration = 30)
        advanceTimeBy(10)
        scheduler.finish(job)

        assertEquals(listOf(3), applied)
        assertEquals(40, currentTime)
    }

    @Test
    fun `waits for a change that is being applied when it is finished`() = runTest {
        val scheduler = getScheduler()

        scheduler.scheduleMove(startColumn = 1, duration = 30)
        advanceTimeBy(10)
        scheduler.finish(job)

        assertEquals(listOf(1), applied)
        assertEquals(30, currentTime)
    }

    private fun TestScope.getScheduler() = GridChangeScheduler(
        scope = this,
        timeSource = testTimeSource,
    )

    private fun GridChangeScheduler.scheduleMove(
        startColumn: Int,
        gridItems: List<GridItem> = listOf(otherGridItem),
        duration: Long = 0,
    ) {
        job = schedule(
            currentJob = job,
            targetGridItem = getGridItem(id = "moving", startColumn = startColumn),
            gridItems = gridItems,
        ) {
            delay(duration)

            applied.add(startColumn)
        }
    }

    private fun getGridItem(
        id: String,
        startColumn: Int,
    ) = GridItem(
        id = id,
        page = 0,
        startColumn = startColumn,
        startRow = 0,
        columnSpan = 1,
        rowSpan = 1,
        data = GridItemData.Folder(
            label = "Folder",
            icon = null,
            index = -1,
            folderId = null,
        ),
        associate = Associate.Grid,
        override = false,
        gridItemSettings = getGridItemSettings(),
        doubleTap = getEblanAction(),
        swipeUp = getEblanAction(),
        swipeDown = getEblanAction(),
    )
}
