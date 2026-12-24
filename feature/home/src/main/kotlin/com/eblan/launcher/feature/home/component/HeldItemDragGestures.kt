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
package com.eblan.launcher.feature.home.component

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.input.pointer.positionChangedIgnoreConsumed
import kotlinx.coroutines.CancellationException

/**
 * Detects drags after a long press, like detectDragGesturesAfterLongPress, but does not let go of an item
 * that is already held.
 *
 * The screen that an item is picked up from can still consume a few movements while it closes, which would
 * otherwise cancel the drag.
 *
 * @param isItemHeld Returns whether an item is picked up, so that consumed movements still move it.
 * @param onDragStart Called with the position of the finger after a long press.
 * @param onDragEnd Called when the last finger is lifted.
 * @param onDragCancel Called when something else took over the gesture.
 * @param onDrag Called with the distance of each movement.
 */
internal suspend fun PointerInputScope.detectHeldItemDragGestures(
    isItemHeld: () -> Boolean,
    onDragStart: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onDrag: (Offset) -> Unit,
) {
    awaitEachGesture {
        try {
            val down = awaitFirstDown(requireUnconsumed = false)

            val longPress = awaitLongPressOrCancellation(down.id)

            if (longPress != null) {
                onDragStart(longPress.position)

                val isLifted = dragUntilLifted(
                    initialPointerId = longPress.id,
                    isItemHeld = isItemHeld,
                    onDrag = onDrag,
                )

                if (isLifted) onDragEnd() else onDragCancel()
            }
        } catch (exception: CancellationException) {
            onDragCancel()

            throw exception
        }
    }
}

/** Returns whether the drag ended because the last finger was lifted. */
private suspend fun AwaitPointerEventScope.dragUntilLifted(
    initialPointerId: PointerId,
    isItemHeld: () -> Boolean,
    onDrag: (Offset) -> Unit,
): Boolean {
    var pointerId = initialPointerId

    while (true) {
        val changes = awaitPointerEvent().changes

        val change = changes.find { currentChange -> currentChange.id == pointerId } ?: return false

        if (change.changedToUpIgnoreConsumed()) {
            val otherChange = changes.find { currentChange -> currentChange.pressed }

            if (otherChange == null) {
                // Compose also reports a gesture that Android cancelled as lifted, but consumed
                val isLifted = !change.isConsumed

                change.consume()

                return isLifted
            }

            pointerId = otherChange.id
        } else if (change.positionChangedIgnoreConsumed()) {
            if (change.isConsumed && !isItemHeld()) return false

            onDrag(change.positionChangeIgnoreConsumed())

            change.consume()
        }
    }
}
