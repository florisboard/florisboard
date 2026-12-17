/*
 * Copyright (C) 2021-2026 The FlorisBoard Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.florisboard.ime.io

import dev.patrickgold.jetpref.datastore.model.PreferenceSerializer
import io.ktor.http.URLBuilder
import io.ktor.http.URLProtocol
import io.ktor.http.Url
import io.ktor.http.appendEncodedPathSegments
import io.ktor.http.authority
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import okio.Path
import okio.Path.Companion.toPath
import org.k3lp.lib.meta.source.SourceFileRef

/**
 * A universal resource reference, capable to point to destinations within
 * FlorisBoard's app user interface screens, APK assets, cache and internal
 * storage, external resources provided to FlorisBoard via content URIs, as
 * well as hyperlinks.
 *
 * [io.ktor.http.Url] is used as the underlying implementation for storing the
 * reference and also handles parsing of raw string Urls.
 *
 * The reference is immutable. If a change is required, consider constructing
 * a new reference with the provided builder methods.
 *
 * @property url The underlying Url, which can be used for external references
 *  to pass along to the system.
 */
@Serializable(with = FlorisRef.Serializer::class)
@JvmInline
value class FlorisRef private constructor(internal val url: Url) : SourceFileRef {
    companion object {
        internal val PROTOCOL_FLORIS = URLProtocol.createOrDefault("florisboard")

        internal const val AUTHORITY_APP_UI = "app-ui"

        internal const val AUTHORITY_ASSETS = "assets"

        internal const val AUTHORITY_CACHE = "cache"

        internal const val AUTHORITY_INTERNAL = "internal"

        private const val URL_HTTP_PREFIX = "http://"
        private const val URL_HTTPS_PREFIX = "https://"
        private const val URL_MAILTO_PREFIX = "mailto:"

        private val OKIO_ROOT_PATH = "/".toPath()

        /**
         * Constructs a new [FlorisRef] pointing to a UI screen within the app
         * user interface.
         *
         * @param path The relative path of the UI screen this ref should point
         *  too, including optional data arguments.
         *
         * @return The newly constructed reference.
         */
        fun app(path: String): FlorisRef {
            val urlBuilder = URLBuilder(
                protocol = PROTOCOL_FLORIS,
                host = AUTHORITY_APP_UI,
                pathSegments = path.toPath(normalize = true).segments,
            )
            return FlorisRef(urlBuilder.build())
        }

        /**
         * Constructs a new [FlorisRef] pointing to a resource within the
         * FlorisBoard APK assets.
         *
         * @param path The relative path from the APK assets root the resource
         *  is located.
         *
         * @return The newly constructed reference.
         */
        fun assets(path: String): FlorisRef {
            val urlBuilder = URLBuilder(
                protocol = PROTOCOL_FLORIS,
                host = AUTHORITY_ASSETS,
                pathSegments = path.toPath(normalize = true).segments,
            )
            return FlorisRef(urlBuilder.build())
        }

        /**
         * Constructs a new [FlorisRef] pointing to a resource within the
         * cache storage of FlorisBoard.
         *
         * @param path The relative path from the cache root directory.
         *
         * @return The newly constructed reference.
         */
        fun cache(path: String): FlorisRef {
            val urlBuilder = URLBuilder(
                protocol = PROTOCOL_FLORIS,
                host = AUTHORITY_CACHE,
                pathSegments = path.toPath(normalize = true).segments,
            )
            return FlorisRef(urlBuilder.build())
        }

        /**
         * Constructs a new [FlorisRef] pointing to a resource within the
         * internal storage of FlorisBoard.
         *
         * @param path The relative path from the internal storage root directory.
         *
         * @return The newly constructed reference.
         */
        fun internal(path: String): FlorisRef {
            val urlBuilder = URLBuilder(
                protocol = PROTOCOL_FLORIS,
                host = AUTHORITY_INTERNAL,
                pathSegments = path.toPath(normalize = true).segments,
            )
            return FlorisRef(urlBuilder.build())
        }

        /**
         * Constructs a new reference from given [uri], this can point to any
         * destination, regardless of within FlorisBoard or not.
         *
         * @param uri The destination, denoted by a system URI format.
         *
         * @return The newly constructed reference.
         */
        fun from(uri: Url) = FlorisRef(uri)

        /**
         * Constructs a new reference from given [str], this can point to any
         * destination, regardless of within FlorisBoard or not.
         *
         * @param str An RFC 2396-compliant, encoded URI string.
         *
         * @return The newly constructed reference.
         */
        fun from(str: String): FlorisRef {
            // First two entries only kept due to backwards-compatibility reasons.
            return when {
                str.startsWith("assets:") -> assets(str.substring(7))
                str.startsWith("internal:") -> internal(str.substring(9))
                else -> FlorisRef(Url(str))
            }
        }

        /**
         * Constructs a new reference from given [url], which is a URL.
         *
         * @param url An URL pointing to a web page. If the scheme is missing, `https` is assumed.
         *
         * @return The newly constructed reference.
         */
        fun fromUrl(url: String): FlorisRef {
            return FlorisRef(when {
                url.startsWith(URL_HTTP_PREFIX) ||
                    url.startsWith(URL_HTTPS_PREFIX) ||
                    url.startsWith(URL_MAILTO_PREFIX) -> Url(url)
                else -> Url("$URL_HTTPS_PREFIX$url")
            })
        }

        /**
         * Constructs a new reference from given [scheme] and [path], this can
         * point to any destination, regardless of within FlorisBoard or not.
         *
         * @param scheme The scheme of this reference.
         * @param path The relative path of this reference.
         *
         * @return The newly constructed reference.
         */
        fun from(scheme: String, path: String): FlorisRef {
            val urlBuilder = URLBuilder(
                protocol = URLProtocol.createOrDefault(scheme),
            )
            urlBuilder.appendEncodedPathSegments(path)
            return FlorisRef(urlBuilder.build())
        }
    }

    /**
     * True if the scheme and authority indicates a reference to an app user interface
     * component (screen), false otherwise.
     */
    val isAppUi: Boolean
        get() = url.protocol == PROTOCOL_FLORIS && url.authority == AUTHORITY_APP_UI

    /**
     * True if the scheme and authority indicates a reference to a FlorisBoard APK asset
     * resource, false otherwise.
     */
    val isAssets: Boolean
        get() = url.protocol == PROTOCOL_FLORIS && url.authority == AUTHORITY_ASSETS

    /**
     * True if the scheme indicates a reference to a FlorisBoard cache
     * resource, false otherwise.
     */
    val isCache: Boolean
        get() = url.protocol == PROTOCOL_FLORIS && url.authority == AUTHORITY_CACHE

    /**
     * True if the scheme indicates a reference to a FlorisBoard internal
     * storage resource, false otherwise.
     */
    val isInternal: Boolean
        get() = url.protocol == PROTOCOL_FLORIS && url.authority == AUTHORITY_INTERNAL

    /**
     * True if the scheme references any other external resource (URL, content
     * resolver, etc.), false otherwise.
     */
    val isExternal: Boolean
        get() = url.protocol != PROTOCOL_FLORIS

    /**
     * Returns the scheme of this URI, or an empty string if no scheme is
     * specified.
     */
    val scheme: String
        get() = url.protocol.name

    /**
     * Returns the authority of this URI, or an empty string if no authority
     * is specified.
     */
    val authority: String
        get() = url.authority

    val okioAbsPath: Path
        get() = url.encodedPath.toPath(normalize = true)

    /**
     * Returns the relative path of this URI, without a leading forward slash.
     * Works only for assets, cache or internal references.
     */
    val okioRelPath: Path
        get() = okioAbsPath.relativeTo(OKIO_ROOT_PATH)

    /**
     * Returns the name segment of the relative path, that is the last segment in
     * relative path separated by a slash. Returns the full relative path if no
     * slashes are present.
     */
    val okioPathName: String
        get() = okioAbsPath.name

    val parentRef: FlorisRef?
        get() {
            val parent = okioAbsPath.parent ?: return null
            return URLBuilder(url).run {
                pathSegments = parent.segments
                FlorisRef(build())
            }
        }

    /**
     * Returns a new reference appending given [relPathStr] to this ref.
     *
     * @param relPathStr The relative path to append.
     *
     * @return The newly constructed reference.
     */
    fun subRef(relPathStr: String): FlorisRef {
        val relPath = relPathStr.toPath(normalize = true)
        require(relPath.isRelative)
        val newAbsPath = (okioAbsPath / relPath).normalized()
        return URLBuilder(url).run {
            pathSegments = newAbsPath.segments
            FlorisRef(build())
        }
    }

    fun relativeTo(other: FlorisRef): String {
        require(isAssets && other.isAssets || isCache && other.isCache || isInternal && other.isInternal) {
            "relativeTo behavior is only defined for assets/cache/internal refs"
        }
        val relPath = okioAbsPath.relativeTo(other.okioAbsPath)
        return relPath.toString()
    }

    /**
     * Returns the encoded string representation of this URI.
     */
    override fun toString(): String {
        return url.toString()
    }

    object Serializer : PreferenceSerializer<FlorisRef>, KSerializer<FlorisRef> {
        override val descriptor = PrimitiveSerialDescriptor("FlorisRef", PrimitiveKind.STRING)

        override fun serialize(value: FlorisRef): String {
            return value.toString()
        }

        override fun serialize(encoder: Encoder, value: FlorisRef) {
            encoder.encodeString(value.toString())
        }

        override fun deserialize(value: String): FlorisRef {
            return from(value)
        }

        override fun deserialize(decoder: Decoder): FlorisRef {
            return from(decoder.decodeString())
        }
    }
}
