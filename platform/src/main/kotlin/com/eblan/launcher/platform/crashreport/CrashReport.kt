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
package com.eblan.launcher.platform.crashreport

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/** The report of the last crash, it only exists once the launcher has crashed. */
val Context.lastCrashReportFile: File
    // The only directory that file_paths.xml allows other apps to read from
    get() = File(filesDir, "crash/last_crash.txt")

fun Context.createShareLastCrashReportIntent(): Intent {
    val uri = FileProvider.getUriForFile(
        this,
        "$packageName.fileprovider",
        lastCrashReportFile,
    )

    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    return Intent.createChooser(sendIntent, null)
}
