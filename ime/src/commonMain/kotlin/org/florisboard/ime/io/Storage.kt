/*
 * Copyright (C) 2026 The FlorisBoard Contributors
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

import okio.FileMetadata
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Sink
import okio.Source
import okio.buffer

/**
 * An interface providing basic operations on an underlying storage medium.
 *
 * This API is designed to closely follow [okio.FileSystem].
 */
abstract class Storage {
    abstract fun canAccessStorage(ref: FlorisRef): Boolean

    abstract fun resolve(ref: FlorisRef): ResolveResult

    fun delete(ref: FlorisRef, mustExist: Boolean = false) {
        val (fs, path) = resolve(ref)
        fs.delete(path, mustExist)
    }

    fun deleteContents(ref: FlorisRef) {
        val (fs, path) = resolve(ref)
        fs.listRecursively(path, followSymlinks = false).forEach { subPath ->
            if (subPath != path) {
                fs.deleteRecursively(subPath)
            }
        }
    }

    fun deleteRecursively(ref: FlorisRef, mustExist: Boolean = false) {
        val (fs, path) = resolve(ref)
        fs.deleteRecursively(path, mustExist)
    }

    fun exists(ref: FlorisRef): Boolean {
        val (fs, path) = resolve(ref)
        return fs.exists(path)
    }

    fun list(ref: FlorisRef): List<FlorisRef> {
        val (fs, path) = resolve(ref)
        return fs.list(path).map { ref.subRef(it.name) }
    }

    fun listOrNull(ref: FlorisRef): List<FlorisRef>? {
        val (fs, path) = resolve(ref)
        return fs.listOrNull(path)?.map { ref.subRef(it.name) }
    }

    fun metadataOrNull(ref: FlorisRef): FileMetadata? {
        val (fs, path) = resolve(ref)
        return fs.metadataOrNull(path)
    }

    fun mkdirs(ref: FlorisRef) {
        val (fs, path) = resolve(ref)
        fs.createDirectories(path)
    }

    fun source(ref: FlorisRef): Source {
        val (fs, path) = resolve(ref)
        return fs.source(path)
    }

    fun sink(ref: FlorisRef): Sink {
        val (fs, path) = resolve(ref)
        return fs.sink(path)
    }

    fun copy(srcRef: FlorisRef, dstRef: FlorisRef) {
        (val srcFs = fs, val srcPath = path) = resolve(srcRef)
        (val dstFs = fs, val dstPath = path) = resolve(dstRef)
        copyFile(srcFs, srcPath, dstFs, dstPath)
    }

    private fun copyFile(
        srcFs: FileSystem,
        srcPath: Path,
        dstFs: FileSystem,
        dstPath: Path,
    ) {
        if (srcFs === dstFs) {
            srcFs.copy(srcPath, dstPath)
        } else {
            srcFs.source(srcPath).use { source ->
                dstFs.sink(dstPath).buffer().use { sink ->
                    sink.writeAll(source)
                }
            }
        }
    }

    fun copyRecursively(srcRef: FlorisRef, dstRef: FlorisRef) {
        (val srcFs = fs, val srcPath = path) = resolve(srcRef)
        (val dstFs = fs, val dstPath = path) = resolve(dstRef)
        val srcMetadata = srcFs.metadataOrNull(srcPath)
        val dstMetadata = dstFs.metadataOrNull(dstPath)
        if (srcMetadata == null) {
            throw IOException("srcRef must exist and either be a directory or a file")
        }
        if (srcMetadata.isRegularFile) {
            if (dstMetadata != null && dstMetadata.isDirectory) {
                throw IOException("srcRef is a file, but dstRef a directory")
            }
            copyFile(srcFs, srcPath, dstFs, dstPath)
            return
        } else if (srcMetadata.isDirectory) {
            dstFs.metadataOrNull(dstPath)?.let { dstMetadata ->
                if (!dstMetadata.isDirectory) {
                    throw IOException("dstRef exists, but is not a directory")
                }
                if (dstFs.list(dstPath).isNotEmpty()) {
                    throw IOException("dstRef exists, but is a non-empty directory")
                }
            }
            dstFs.createDirectories(dstPath)
            val srcPath = srcFs.canonicalize(srcPath)
            val dstPath = dstFs.canonicalize(dstPath)
            if (srcPath == dstPath) {
                throw IOException("srcRef and dstRef point to same dir")
            }
            for (entrySrcPath in srcFs.listRecursively(srcPath)) {
                val entryDstPath = dstPath / entrySrcPath.relativeTo(srcPath)
                if (srcFs.metadata(entrySrcPath).isDirectory) {
                    dstFs.createDirectories(entryDstPath)
                } else {
                    copyFile(srcFs, entrySrcPath, dstFs, entryDstPath)
                }
            }

        } else {
            throw IOException("srcRef must exist and either be a directory or a file")
        }
    }

    fun atomicMove(srcRef: FlorisRef, dstRef: FlorisRef) {
        (val srcFs = fs, val srcPath = path) = resolve(srcRef)
        (val dstFs = fs, val dstPath = path) = resolve(dstRef)
        if (srcFs === dstFs) {
            srcFs.atomicMove(srcPath, dstPath)
        } else {
            throw IOException("atomic move requires same fs, but was different: srcFs=$srcFs, dstFs=$dstFs")
        }
    }

    data class ResolveResult(
        val fs: FileSystem,
        val path: Path,
    )
}
