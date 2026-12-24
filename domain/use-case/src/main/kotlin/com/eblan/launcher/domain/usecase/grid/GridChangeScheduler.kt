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

import com.eblan.launcher.domain.grid.rectanglesOverlap
import com.eblan.launcher.domain.model.grid.GridItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Decides when an item that is being dragged or resized takes its new place.
 *
 * A change that only needs free cells is applied at once. A change that pushes other items away waits until
 * the finger rests for [REST_DELAY], or until the item has had the same target for [MAX_DELAY], so that
 * items are not pushed away by just passing over them.
 */
class GridChangeScheduler(
    private val scope: CoroutineScope,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) {
    private var scheduledChange: ScheduledChange? = null

    /**
     * Schedules [applyChange], replacing [currentJob].
     *
     * @param currentJob The job of the previous change, which is kept if it is already applying the same target.
     * @param targetGridItem The changed item with its new position and span.
     * @param gridItems The items that are currently on the grid.
     * @param applyChange Stores the change.
     * @return The job of the scheduled change.
     */
    fun schedule(
        currentJob: Job?,
        targetGridItem: GridItem,
        gridItems: List<GridItem>,
        applyChange: suspend () -> Unit,
    ): Job {
        val sameChange = scheduledChange?.takeIf { currentChange ->
            currentChange.job === currentJob &&
                currentChange.job?.isActive == true &&
                currentChange.targetGridItem == targetGridItem
        }

        if (currentJob != null && sameChange?.isApplying == true) return currentJob

        currentJob?.cancel()

        val change = ScheduledChange(
            targetGridItem = targetGridItem,
            startMark = sameChange?.startMark ?: timeSource.markNow(),
        )

        val delay = if (targetGridItem.overlapsAny(gridItems)) {
            minOf(REST_DELAY, MAX_DELAY - change.startMark.elapsedNow())
        } else {
            Duration.ZERO
        }

        scheduledChange = change

        return scope.launch {
            withTimeoutOrNull(delay) { change.finishRequest.join() }

            change.isApplying = true

            applyChange()
        }.also { job ->
            change.job = job
        }
    }

    /** Cancels [currentJob] unless it is already applying its change. */
    fun cancelPending(currentJob: Job?) {
        val isApplying = scheduledChange?.let { change ->
            change.job === currentJob && change.isApplying
        } ?: false

        if (!isApplying) {
            currentJob?.cancel()
        }
    }

    /** Applies the change of [currentJob] without waiting any longer, and returns when it is applied. */
    suspend fun finish(currentJob: Job?) {
        scheduledChange?.takeIf { change -> change.job === currentJob }?.finishRequest?.complete()

        currentJob?.join()
    }

    private fun GridItem.overlapsAny(gridItems: List<GridItem>): Boolean = gridItems.any { gridItem ->
        gridItem.id != id &&
            gridItem.page == page &&
            gridItem.associate == associate &&
            rectanglesOverlap(
                moving = this,
                other = gridItem,
            )
    }

    private class ScheduledChange(
        val targetGridItem: GridItem,
        val startMark: TimeMark,
    ) {
        var job: Job? = null

        var isApplying = false

        val finishRequest = Job()
    }

    private companion object {
        val REST_DELAY = 50.milliseconds

        val MAX_DELAY = 250.milliseconds
    }
}
