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
package com.eblan.launcher.platform.shortcutintent

import android.content.Intent
import com.eblan.launcher.domain.platform.ShortcutIntentWrapper
import javax.inject.Inject

internal class DefaultShortcutIntentWrapper @Inject constructor() : ShortcutIntentWrapper {
    override fun withoutDirectCall(shortcutIntentUri: String): String {
        val intent = parseShortcutIntent(shortcutIntentUri)

        return if (intent != null && intent.action in directCallActions) {
            Intent(Intent.ACTION_DIAL, intent.data).toUri(Intent.URI_INTENT_SCHEME)
        } else {
            shortcutIntentUri
        }
    }
}

// Android hides the last two, which only system apps can use
private val directCallActions = setOf(
    Intent.ACTION_CALL,
    "android.intent.action.CALL_PRIVILEGED",
    "android.intent.action.CALL_EMERGENCY",
)
