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
package com.eblan.launcher.activity.widget

import android.appwidget.AppWidgetManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.eblan.launcher.domain.model.grid.UNBOUND_APP_WIDGET_ID
import com.eblan.launcher.domain.model.grid.WidgetGridItem
import com.eblan.launcher.domain.platform.AppWidgetHostWrapper
import com.eblan.launcher.platform.usermanager.AndroidUserManagerWrapper
import com.eblan.launcher.platform.widgetmanager.AndroidAppWidgetHostWrapper
import com.eblan.launcher.platform.widgetmanager.AndroidAppWidgetManagerWrapper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Sets up restored widgets one after the other, without showing any content of its own.
 *
 * For each widget, the user may have to allow it and to choose its settings. Widgets that the user
 * declines stay on the home screen as placeholders.
 */
@AndroidEntryPoint
class WidgetSetupActivity : ComponentActivity() {
    @Inject
    lateinit var androidAppWidgetHostWrapper: AndroidAppWidgetHostWrapper

    @Inject
    lateinit var androidAppWidgetManagerWrapper: AndroidAppWidgetManagerWrapper

    @Inject
    lateinit var appWidgetHostWrapper: AppWidgetHostWrapper

    @Inject
    lateinit var androidUserManagerWrapper: AndroidUserManagerWrapper

    private val viewModel: WidgetSetupActivityViewModel by viewModels()

    private val bindLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { activityResult ->
        if (activityResult.resultCode == RESULT_OK) {
            configure()
        } else {
            finishWidget(isAccepted = false)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Otherwise, the result for the current widget is about to be delivered.
        if (viewModel.appWidgetId == UNBOUND_APP_WIDGET_ID) {
            setUpNextWidget()
        }
    }

    override fun onDestroy() {
        // The user left, such as with the home button, so no result is going to arrive for this widget.
        if (isFinishing) {
            deleteAppWidgetId(viewModel.takeAppWidgetId())
        }

        super.onDestroy()
    }

    @Suppress("DEPRECATION")
    @Deprecated("AppWidgetHost only supports the deprecated result callback.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == AndroidAppWidgetHostWrapper.CONFIGURE_REQUEST_CODE) {
            finishWidget(isAccepted = resultCode == RESULT_OK)
        }
    }

    private fun setUpNextWidget() {
        lifecycleScope.launch {
            val widgetGridItem = viewModel.nextWidgetGridItem()

            if (widgetGridItem == null) {
                finish()
            } else {
                bind(widgetGridItem)
            }
        }
    }

    private fun bind(widgetGridItem: WidgetGridItem) {
        val provider = ComponentName.unflattenFromString(widgetGridItem.componentName)
        val userHandle = androidUserManagerWrapper.getUserForSerialNumber(widgetGridItem.serialNumber)

        if (provider == null || userHandle == null) {
            setUpNextWidget()
            return
        }

        val appWidgetId = androidAppWidgetHostWrapper.allocateAppWidgetId()

        viewModel.appWidgetId = appWidgetId

        val isBound = androidAppWidgetManagerWrapper.bindAppWidgetIdIfAllowed(
            appWidgetId = appWidgetId,
            userHandle = userHandle,
            provider = provider,
        )

        if (isBound) {
            configure()
        } else {
            try {
                bindLauncher.launch(
                    Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, userHandle),
                )
            } catch (_: ActivityNotFoundException) {
                finishWidget(isAccepted = false)
            }
        }
    }

    private fun configure() {
        val appWidgetId = viewModel.appWidgetId

        if (androidAppWidgetManagerWrapper.getAppWidgetInfo(appWidgetId)?.configure == null) {
            finishWidget(isAccepted = true)
            return
        }

        try {
            androidAppWidgetHostWrapper.startAppWidgetConfigureActivityForResult(
                activity = this,
                appWidgetId = appWidgetId,
                intentFlags = 0,
                requestCode = AndroidAppWidgetHostWrapper.CONFIGURE_REQUEST_CODE,
                bundle = null,
            )
        } catch (_: ActivityNotFoundException) {
            finishWidget(isAccepted = false)
        } catch (_: SecurityException) {
            finishWidget(isAccepted = false)
        }
    }

    private fun finishWidget(isAccepted: Boolean) {
        // Taken before saving it, so that onDestroy cannot delete a widget that is about to be used.
        val appWidgetId = viewModel.takeAppWidgetId()

        lifecycleScope.launch {
            withContext(NonCancellable) {
                if (!isAccepted || !viewModel.saveAppWidgetId(appWidgetId)) {
                    deleteAppWidgetId(appWidgetId)
                }
            }

            setUpNextWidget()
        }
    }

    private fun deleteAppWidgetId(appWidgetId: Int) {
        if (appWidgetId != UNBOUND_APP_WIDGET_ID) {
            appWidgetHostWrapper.deleteAppWidgetId(appWidgetId)
        }
    }

    companion object {
        /** Sets up the widget with [gridItemId], or all widgets that need it if it is `null`. */
        fun start(
            context: Context,
            gridItemId: String?,
        ) {
            context.startActivity(
                Intent(context, WidgetSetupActivity::class.java)
                    .putExtra(WidgetSetupActivityViewModel.EXTRA_GRID_ITEM_ID, gridItemId),
            )
        }
    }
}
