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
package com.eblan.launcher

import android.app.Application
import android.os.Build
import android.util.Log
import com.eblan.launcher.platform.crashreport.lastCrashReportFile
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class EblanApplication :
    Application(),
    Thread.UncaughtExceptionHandler {
    private val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()

    override fun onCreate() {
        super.onCreate()

        Thread.setDefaultUncaughtExceptionHandler(this)
    }

    @Suppress("DEPRECATION")
    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        try {
            val device = "${Build.MANUFACTURER} ${Build.MODEL}"

            val androidVersion = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"

            val appVersion = try {
                val packageInfo = packageManager.getPackageInfo(packageName, 0)

                "${packageInfo.versionName} (${packageInfo.longVersionCode})"
            } catch (_: Exception) {
                "Unknown"
            }

            val crashInfo = buildString {
                appendLine("=== Crash Report ===")
                appendLine("Device: $device")
                appendLine("OS: $androidVersion")
                appendLine("App: $appVersion")
                appendLine("Time: ${java.util.Date()}")
                appendLine("GitHub: https://github.com/T31n/YagniLauncher")
                appendLine()
                appendLine(Log.getStackTraceString(throwable))
            }

            lastCrashReportFile.parentFile?.mkdirs()
            lastCrashReportFile.writeText(crashInfo)
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }
}
