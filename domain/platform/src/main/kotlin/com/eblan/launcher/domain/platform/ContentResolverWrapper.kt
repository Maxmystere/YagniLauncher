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
package com.eblan.launcher.domain.platform

import java.io.InputStream
import java.io.OutputStream

interface ContentResolverWrapper {
    suspend fun openInputStream(uri: String): ByteArray?

    /** Streams the content of [uri] to [block], or returns `null` if its provider is not available. */
    suspend fun <T> readFrom(
        uri: String,
        block: (InputStream) -> T,
    ): T?

    /** Replaces the content of [uri] with what [block] writes, or returns `null` if its provider is not available. */
    suspend fun <T> writeTo(
        uri: String,
        block: (OutputStream) -> T,
    ): T?
}
