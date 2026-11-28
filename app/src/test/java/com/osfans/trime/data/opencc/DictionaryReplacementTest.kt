// SPDX-License-Identifier: GPL-3.0-or-later

package com.osfans.trime.data.opencc

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.io.IOException
import java.nio.file.Files

class DictionaryReplacementTest :
    FunSpec({
        test("a failed recompile preserves the last dictionary and can be retried") {
            val dir = Files.createTempDirectory("opencc-test").toFile()
            try {
                val dest = dir.resolve("custom.ocd2").apply { writeText("last good") }
                shouldThrow<IOException> {
                    replaceCompiledDictionary(dest) {
                        it.writeText("partial")
                        throw IOException("bad source")
                    }
                }
                dest.readText() shouldBe "last good"
                shouldThrow<IllegalStateException> { replaceCompiledDictionary(dest) {} }
                dest.readText() shouldBe "last good"
                replaceCompiledDictionary(dest) { it.writeText("new dictionary") }
                dest.readText() shouldBe "new dictionary"
                dir.list()!!.toList() shouldBe listOf("custom.ocd2")
            } finally {
                dir.deleteRecursively()
            }
        }
    })
