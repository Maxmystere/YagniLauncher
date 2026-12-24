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
package com.eblan.launcher.feature.settings.icons

import android.content.ComponentName
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.eblan.launcher.designsystem.theme.EblanSpacing
import com.eblan.launcher.domain.model.aiicons.ActiveIconSource
import com.eblan.launcher.domain.model.preview.PreviewItem
import com.eblan.launcher.domain.model.userdata.GeneralSettings
import com.eblan.launcher.domain.model.userdata.IconsSettings
import com.eblan.launcher.domain.usecase.util.getDrawableNameByComponentName
import com.eblan.launcher.platform.iconpackmanager.AndroidIconPackManager
import com.eblan.launcher.platform.imageserializer.AndroidImageSerializer
import com.eblan.launcher.ui.local.LocalIconPackManager
import com.eblan.launcher.ui.local.LocalImageSerializer
import com.eblan.launcher.ui.preview.PreviewItemIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Shows icons with the selected source, tint and shape, before they are applied to the home screen. */
@Composable
internal fun IconsPreview(
    previewItems: List<PreviewItem>,
    iconsSettings: IconsSettings,
    generalSettings: GeneralSettings,
    modifier: Modifier = Modifier,
) {
    val shownPreviewItems = previewItems.take(MAX_PREVIEW_ICONS)

    val icons by produceIconsState(
        componentNames = shownPreviewItems.mapNotNull(PreviewItem::componentName),
        iconsSettings = iconsSettings,
        generalSettings = generalSettings,
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = EblanSpacing.extraLarge)
            .height(ICON_SIZE),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        shownPreviewItems.forEach { currentPreviewItem ->
            if (iconsSettings.activeIconSource is ActiveIconSource.AiIcons) {
                PreviewItemIcon(
                    previewItem = currentPreviewItem,
                    modifier = Modifier.size(ICON_SIZE),
                )
            } else {
                AsyncImage(
                    model = icons[currentPreviewItem.componentName],
                    contentDescription = null,
                    modifier = Modifier.size(ICON_SIZE),
                )
            }
        }
    }
}

@Composable
private fun produceIconsState(
    componentNames: List<String>,
    iconsSettings: IconsSettings,
    generalSettings: GeneralSettings,
): State<Map<String, Drawable?>> {
    val packageManager = LocalContext.current.packageManager
    val iconPackManager = LocalIconPackManager.current
    val imageSerializer = LocalImageSerializer.current

    val iconPackPackageName = (iconsSettings.activeIconSource as? ActiveIconSource.IconPack)?.packageName

    // Reading all names of an icon pack is slow, so this only happens when another one is selected
    val drawableNames by produceState<Map<String, String>?>(
        initialValue = null,
        key1 = iconPackPackageName,
    ) {
        value = null
        value = iconPackPackageName?.let { currentIconPackPackageName ->
            withContext(Dispatchers.Default) {
                iconPackManager.getIconPackComponents(currentIconPackPackageName)
                    .getDrawableNameByComponentName()
            }
        }.orEmpty()
    }

    return produceState(
        initialValue = emptyMap(),
        componentNames,
        iconPackPackageName,
        iconsSettings.iconTint,
        iconsSettings.iconShape,
        generalSettings,
        drawableNames,
    ) {
        val currentDrawableNames = drawableNames ?: return@produceState

        value = withContext(Dispatchers.Default) {
            componentNames.associateWith { currentComponentName ->
                val drawableName = currentDrawableNames[currentComponentName]

                if (iconPackPackageName != null && drawableName != null) {
                    iconPackManager.loadDrawable(
                        iconPackPackageName = iconPackPackageName,
                        drawableName = drawableName,
                        iconsSettings = iconsSettings,
                        generalSettings = generalSettings,
                    )
                } else {
                    null
                } ?: imageSerializer.getDrawable(
                    drawable = packageManager.getActivityIconOrNull(currentComponentName),
                    iconsSettings = iconsSettings,
                    generalSettings = generalSettings,
                )
            }
        }
    }
}

private suspend fun AndroidIconPackManager.loadDrawable(
    iconPackPackageName: String,
    drawableName: String,
    iconsSettings: IconsSettings,
    generalSettings: GeneralSettings,
): Drawable? = loadDrawableFromIconPack(
    packageName = iconPackPackageName,
    drawableName = drawableName,
    iconTint = iconsSettings.iconTint,
    colorSource = generalSettings.colorSource,
    customSeedColor = generalSettings.customSeedColor,
    iconShape = iconsSettings.iconShape,
    theme = generalSettings.theme,
    colorSchemeSettings = generalSettings.colorSchemeSettings,
)

private fun AndroidImageSerializer.getDrawable(
    drawable: Drawable?,
    iconsSettings: IconsSettings,
    generalSettings: GeneralSettings,
): Drawable? = when {
    drawable == null -> null

    iconsSettings.iconTint -> getTintedAndShapedDrawable(
        drawable = drawable,
        colorSource = generalSettings.colorSource,
        customSeedColor = generalSettings.customSeedColor,
        theme = generalSettings.theme,
        iconShape = iconsSettings.iconShape,
        colorSchemeSettings = generalSettings.colorSchemeSettings,
    )

    else -> getShapedDrawable(
        drawable = drawable,
        iconShape = iconsSettings.iconShape,
    )
}

private fun PackageManager.getActivityIconOrNull(componentName: String): Drawable? = try {
    ComponentName.unflattenFromString(componentName)?.let(::getActivityIcon)
} catch (_: PackageManager.NameNotFoundException) {
    null
}

private const val MAX_PREVIEW_ICONS = 4

private val ICON_SIZE = 64.dp
