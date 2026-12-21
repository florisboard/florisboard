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

import io.kotest.assertions.assertSoftly
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.property.Arb
import io.kotest.property.checkAll
import okio.Path.Companion.toPath
import org.florisboard.ime.extension.extensionId

class FlorisRefTest : FunSpec({
    context("isXYZ properties match created ref type") {
        test("flioAssets() ref should be flio assets ref") {
            checkAll(Arb.filePath(ABSOLUTE or RELATIVE)) { path ->
                val ref = FlorisRef.flioAssets(path)
                ref.isFlio shouldBe true
                ref.isFlioAssets shouldBe true
                ref.isFlioCache shouldBe false
                ref.isFlioData shouldBe false
                ref.isFlex shouldBe false
            }
        }

        test("flioCache() ref should be flio cache ref") {
            checkAll(Arb.filePath(ABSOLUTE or RELATIVE)) { path ->
                val ref = FlorisRef.flioCache(path)
                ref.isFlio shouldBe true
                ref.isFlioAssets shouldBe false
                ref.isFlioCache shouldBe true
                ref.isFlioData shouldBe false
                ref.isFlex shouldBe false
            }
        }

        test("flioData() ref should be flio data ref") {
            checkAll(Arb.filePath(ABSOLUTE or RELATIVE)) { path ->
                val ref = FlorisRef.flioData(path)
                ref.isFlio shouldBe true
                ref.isFlioAssets shouldBe false
                ref.isFlioCache shouldBe false
                ref.isFlioData shouldBe true
                ref.isFlex shouldBe false
            }
        }

        test("flex() ref should be flex ref") {
            checkAll(Arb.extensionId(), Arb.filePath(ABSOLUTE or RELATIVE)) { extensionId, path ->
                val ref = FlorisRef.flex(extensionId, path)
                ref.isFlio shouldBe false
                ref.isFlioAssets shouldBe false
                ref.isFlioCache shouldBe false
                ref.isFlioData shouldBe false
                ref.isFlex shouldBe true
            }
        }
    }

    context("extensionId matches for any created flex ref") {
        checkAll(Arb.extensionId(), Arb.filePath(ABSOLUTE or RELATIVE)) { extensionId, path ->
            val ref = FlorisRef.flex(extensionId, path)
            ref.extensionId shouldBe extensionId
        }
    }

    context("flio root paths") {
        withData(
            nameFn = { "`$it`" },
            "",
            ".",
            "..",
            "/",
            "//",
            "/.",
            "/..",
            "/a/..",
            "/a/b/../..",
            "/a/b/../../c/..",
        ) { rootPath ->
            val ref = FlorisRef.flio("test", rootPath)
            assertSoftly {
                ref.parentRef.shouldBeNull()
                ref.okioAbsPath shouldBe "/".toPath()
                ref.okioRelPath shouldBe ".".toPath()
            }
        }
    }

    context("out-of-root paths are truncated") {
        withData(
            nameFn = { "`$it`" },
            "../a",
            "..//a",
            ".././a",
            "../../a",
            "../..//a",
            "../.././a",
            "../../../a",
            "../../..//a",
            "../../.././a",
            "../../../../a",
        ) { rootPath ->
            val ref = FlorisRef.flio("test", rootPath)
            assertSoftly {
                ref.parentRef shouldBe FlorisRef.flio("test", "/")
                ref.okioAbsPath shouldBe "/a".toPath()
                ref.okioRelPath shouldBe "a".toPath()
            }
        }
    }

    context("relative paths to base ref") {
        checkAll(Arb.filePath(ABSOLUTE), Arb.filePathSegment()) { basePath, relSubPath ->
            val baseRef = FlorisRef.flio("test", basePath)
            assertSoftly {
                val subRef = baseRef.subRef(relSubPath)
                subRef shouldNotBe baseRef
                subRef.parentRef shouldBe baseRef
                subRef.relativeTo(baseRef) shouldBe relSubPath
            }
        }
    }

    context("okioPathName") {
        data class Case(val path: String, val expectedPathName: String)
        withData(
            Case(path = "", expectedPathName = ""),
            Case(path = ".", expectedPathName = ""),
            Case(path = "/", expectedPathName = ""),
            Case(path = "/a", expectedPathName = "a"),
            Case(path = "/a/", expectedPathName = "a"),
            Case(path = "/a/.", expectedPathName = "a"),
            Case(path = "/a//", expectedPathName = "a"),
            Case(path = "test.txt", expectedPathName = "test.txt"),
            Case(path = "/test.txt", expectedPathName = "test.txt"),
            Case(path = "/a/b", expectedPathName = "b"),
            Case(path = "/a/b/", expectedPathName = "b"),
            Case(path = "/a/test.txt", expectedPathName = "test.txt"),
            Case(path = "/a/b/../test.txt", expectedPathName = "test.txt"),
        ) { [path, pathName] ->
            val ref = FlorisRef.flio("test", path)
            ref.okioPathName shouldBe pathName
        }
    }

    context("subRef()") {
        context("succeeds for any relative path") {
            checkAll(Arb.filePath(RELATIVE)) { relPath ->
                val flioRef = FlorisRef.flio("test", "/")
                flioRef.subRef(relPath) shouldBe FlorisRef.flio("test", "/$relPath")
                val flexRef = FlorisRef.flex("com.example.test", "/")
                flexRef.subRef(relPath) shouldBe FlorisRef.flex("com.example.test", "/$relPath")
            }
        }

        context("fails for any absolute path") {
            checkAll(Arb.filePath(ABSOLUTE)) { absPath ->
                val flioRef = FlorisRef.flio("test", "/")
                shouldThrow<IllegalArgumentException> { flioRef.subRef(absPath) }
                val flexRef = FlorisRef.flex("com.example.test", "/")
                shouldThrow<IllegalArgumentException> { flexRef.subRef(absPath) }
            }
        }
    }

    // TODO more tests
})
