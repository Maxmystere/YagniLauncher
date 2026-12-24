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

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.FileUriExposedException
import java.net.URISyntaxException

/** Reads the intent of a shortcut, or returns null when it is damaged. */
fun parseShortcutIntent(shortcutIntentUri: String): Intent? = try {
    Intent.parseUri(shortcutIntentUri, 0)
} catch (_: URISyntaxException) {
    null
} catch (_: IllegalArgumentException) {
    null
}

/**
 * Starts the intent of a shortcut, which comes from another app or a backup and so must not use the access of the
 * launcher: it can neither share files of the launcher nor open its private screens.
 *
 * @return Whether it was started.
 */
fun Context.startShortcutIntent(intent: Intent): Boolean {
    val activityInfo = packageManager.resolveActivity(intent, 0)?.activityInfo

    if (activityInfo != null && activityInfo.packageName == packageName && !activityInfo.exported) return false

    intent.removeFlags(
        Intent.FLAG_GRANT_READ_URI_PERMISSION or
            Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
            Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
            Intent.FLAG_GRANT_PREFIX_URI_PERMISSION,
    )

    return try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    } catch (_: FileUriExposedException) {
        false
    }
}
