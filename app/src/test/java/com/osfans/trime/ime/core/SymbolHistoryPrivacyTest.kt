/* SPDX-License-Identifier: GPL-3.0-or-later */
package com.osfans.trime.ime.core

import com.osfans.trime.core.CommitProto
import com.osfans.trime.core.RimeMessage
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class SymbolHistoryPrivacyTest :
    StringSpec({
        val normal = EditorCapabilities(false, false, false)

        "a delayed private candidate cannot enter history after focus moves" {
            val commit = RimeMessage.nativeCreate(4, arrayOf(CommitProto("🤬"), true)) as RimeMessage.CommitTextMessage
            normal.allowsSymbolHistory(false, commit.privateMode) shouldBe false
        }

        "ordinary candidates and direct symbol taps still count" {
            val commit = RimeMessage.nativeCreate(4, arrayOf(CommitProto("∞"))) as RimeMessage.CommitTextMessage
            normal.allowsSymbolHistory(true, commit.privateMode) shouldBe true
            normal.allowsSymbolHistory(true) shouldBe true
        }

        "password and detached editors never record symbols" {
            normal.copy(isPassword = true).allowsSymbolHistory(false) shouldBe false
            null.allowsSymbolHistory(false) shouldBe false
        }

        "app opt-out follows the same preference as librime" {
            val editor = normal.copy(requestsNoPersonalizedLearning = true)
            editor.allowsSymbolHistory(true) shouldBe false
            editor.allowsSymbolHistory(false) shouldBe true
        }
    })
