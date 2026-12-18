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
 * FlorisBoard's APK assets, cache and internal storage, and external resources
 * provided to FlorisBoard via content URIs.
 *
 * [io.ktor.http.Url] is used as the underlying implementation for storing the
 * reference and also handles parsing of raw string Urls.
 *
 * The reference is immutable. If a change is required, consider constructing
 * a new reference with the provided builder methods.
 */
@Serializable(with = FlorisRef.Serializer::class)
@JvmInline
value class FlorisRef private constructor(private val url: Url) : SourceFileRef {
    companion object {
        private val PROTOCOL_FLIO = URLProtocol.createOrDefault("flio")
        private val PROTOCOL_FLEX = URLProtocol.createOrDefault("flex")

        private const val FS_ASSETS = "assets"
        private const val FS_CACHE = "cache"
        private const val FS_DATA = "data"

        private val OKIO_ROOT_PATH = "/".toPath()

        private fun from(protocol: URLProtocol, host: String, path: String): FlorisRef {
            val urlBuilder = URLBuilder(
                protocol = protocol,
                host = host,
                pathSegments = path.toPath(normalize = true).segments,
            )
            return FlorisRef(urlBuilder.build())
        }

        /**
         * Constructs a new [FlorisRef] pointing to a resource on the filesystem pointed to by [fsId].
         *
         * @param fsId The filesystem id, used for identification of the filesystem by the storage implementation.
         * @param path The relative path from the root of the filesystem.
         *
         * @return The newly constructed reference.
         */
        fun flio(fsId: String, path: String): FlorisRef = from(PROTOCOL_FLIO, fsId, path)

        /**
         * Constructs a new [FlorisRef] pointing to a resource within the
         * FlorisBoard APK assets.
         *
         * @param path The relative path from the APK assets root the resource
         *  is located.
         *
         * @return The newly constructed reference.
         */
        fun flioAssets(path: String): FlorisRef = flio(FS_ASSETS, path)

        /**
         * Constructs a new [FlorisRef] pointing to a resource within the
         * cache storage of FlorisBoard.
         *
         * @param path The relative path from the cache root directory.
         *
         * @return The newly constructed reference.
         */
        fun flioCache(path: String): FlorisRef = flio(FS_CACHE, path)

        /**
         * Constructs a new [FlorisRef] pointing to a resource within the persistent
         * app data storage of FlorisBoard.
         *
         * @param path The relative path from the internal storage root directory.
         *
         * @return The newly constructed reference.
         */
        fun flioData(path: String): FlorisRef = flio(FS_DATA, path)

        /**
         * Constructs a new [FlorisRef] pointing to a resource in an extension identified by [extensionId].
         *
         * Example: `flex://com.example.test/path/to/file.txt`
         *
         * @param extensionId The extension ID.
         * @param path The relative path of the resource within the extension.
         *
         * @return The newly constructed reference.
         */
        fun flex(extensionId: String, path: String): FlorisRef = from(PROTOCOL_FLEX, extensionId, path)

        /**
         * Constructs a new reference from given [str], this can point to any
         * destination, regardless of within FlorisBoard or not.
         *
         * @param str An RFC 2396-compliant, encoded URI string.
         *
         * @return The newly constructed reference.
         */
        fun from(str: String): FlorisRef = FlorisRef(Url(str))
    }

    /**
     * True if this is a flio reference, false otherwise.
     */
    val isFlio: Boolean
        get() = url.protocol == PROTOCOL_FLIO

    /**
     * True if this is a flio reference pointing to the assets storage, false otherwise.
     */
    val isFlioAssets: Boolean
        get() = isFlio && url.host == FS_ASSETS

    /**
     * True if this is a flio reference pointing to the cache storage, false otherwise.
     */
    val isFlioCache: Boolean
        get() = isFlio && url.host == FS_CACHE

    /**
     * True if this is a flio reference pointing to the data storage, false otherwise.
     */
    val isFlioData: Boolean
        get() = isFlio && url.host == FS_DATA

    /**
     * True if this is a flex reference, false otherwise.
     */
    val isFlex: Boolean
        get() = url.protocol == PROTOCOL_FLEX

    /**
     * Returns the extension ID of this ref. Undefined behavior if [isFlex] does not hold.
     */
    val extensionId: String
        get() = url.host

    /**
     * Returns the scheme of this URI, or an empty string if no scheme is
     * specified.
     */
    val protocolName: String
        get() = url.protocol.name

    val okioAbsPath: Path
        get() = OKIO_ROOT_PATH.resolve(url.encodedPath.toPath(normalize = true))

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
        require((isFlio && other.isFlio || isFlex && other.isFlex) && url.host == other.url.host) {
            "relativeTo is only defined for flio/flex refs and the respective file systems/extension IDs must match."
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
