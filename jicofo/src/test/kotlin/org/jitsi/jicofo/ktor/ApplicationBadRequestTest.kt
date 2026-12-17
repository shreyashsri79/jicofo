/*
 * Jicofo, the Jitsi Conference Focus.
 *
 * Copyright @ 2026 - present 8x8, Inc
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.jitsi.jicofo.ktor

import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import io.mockk.verify
import org.jitsi.config.withNewConfig
import org.jitsi.jicofo.bridgeload.LoadRedistributor
import java.net.ServerSocket
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

class ApplicationBadRequestTest : ShouldSpec() {
    init {
        should("return 400 for a non-numeric numEndpoints or fraction") {
            val port = ServerSocket(0).use { it.localPort }
            withNewConfig("""jicofo.rest { port = $port, host = "127.0.0.1" }""") {
                val loadRedistributor = mockk<LoadRedistributor>()
                val app = Application(null, mockk(), mockk(), loadRedistributor, mockk(), mockk())
                try {
                    val client = HttpClient.newHttpClient()
                    for (path in listOf(
                        "move-endpoints?bridge=x&numEndpoints=abc",
                        "move-fraction?bridge=x&fraction=abc"
                    )) {
                        val request = HttpRequest.newBuilder(URI("http://127.0.0.1:$port/move-endpoints/$path"))
                            .GET().build()
                        client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode() shouldBe 400
                    }
                    verify(exactly = 0) { loadRedistributor.moveEndpoints(any(), any(), any()) }
                    verify(exactly = 0) { loadRedistributor.moveFraction(any(), any()) }
                } finally {
                    app.stop()
                }
            }
        }
    }
}
