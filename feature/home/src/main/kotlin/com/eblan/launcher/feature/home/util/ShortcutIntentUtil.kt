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

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.eblan.launcher.feature.home.R
import com.eblan.launcher.platform.shortcutintent.parseShortcutIntent
import com.eblan.launcher.platform.shortcutintent.startShortcutIntent

/** Starts the intent of a shortcut, see [rememberStartShortcutIntent]. */
internal val LocalStartShortcutIntent = staticCompositionLocalOf<(shortcutIntentUri: String) -> Unit> {
    {}
}

/**
 * Starts the intent of a shortcut, and asks for the phone permission first when the shortcut calls directly.
 * The dialer opens instead when the permission is refused.
 *
 * Remember it at the root of the home screen: an open folder closes on tap, before the user answers.
 */
@Composable
internal fun rememberStartShortcutIntent(): (shortcutIntentUri: String) -> Unit {
    val context = LocalContext.current

    var callIntentUri by rememberSaveable { mutableStateOf<String?>(null) }

    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { permissions ->
        // There is no answer when the user leaves without choosing, or when a second tap asks again.
        val isGranted = permissions[Manifest.permission.CALL_PHONE]
        val currentCallIntentUri = callIntentUri

        if (isGranted != null && currentCallIntentUri != null) {
            val callIntent = parseShortcutIntent(currentCallIntentUri)

            context.startOrShowMessage(
                intent = if (isGranted) callIntent else Intent(Intent.ACTION_DIAL, callIntent?.data),
            )

            callIntentUri = null
        }
    }

    return remember(key1 = context, key2 = callPermissionLauncher) {
        { shortcutIntentUri ->
            val intent = parseShortcutIntent(shortcutIntentUri)

            if (intent?.action == Intent.ACTION_CALL && !hasCallPhonePermission(context = context)) {
                callIntentUri = shortcutIntentUri

                callPermissionLauncher.launch(arrayOf(Manifest.permission.CALL_PHONE))
            } else {
                context.startOrShowMessage(intent = intent)
            }
        }
    }
}

private fun Context.startOrShowMessage(intent: Intent?) {
    if (intent == null || !startShortcutIntent(intent)) {
        Toast.makeText(
            this,
            R.string.this_shortcut_can_t_be_opened,
            Toast.LENGTH_SHORT,
        ).show()
    }
}

private fun hasCallPhonePermission(context: Context): Boolean = ContextCompat.checkSelfPermission(
    context,
    Manifest.permission.CALL_PHONE,
) == PackageManager.PERMISSION_GRANTED
