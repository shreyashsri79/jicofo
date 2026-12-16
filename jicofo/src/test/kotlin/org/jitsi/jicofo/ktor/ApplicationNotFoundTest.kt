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
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.jitsi.config.withNewConfig
import org.jitsi.jicofo.bridgeload.BridgeNotFoundException
import org.jitsi.jicofo.bridgeload.ConferenceNotFoundException
import org.jitsi.jicofo.bridgeload.LoadRedistributor
import java.net.ServerSocket
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

class ApplicationNotFoundTest : ShouldSpec() {
    init {
        should("return 404 when moving an endpoint with a missing bridge or conference") {
            val port = ServerSocket(0).use { it.localPort }
            withNewConfig("""jicofo.rest { port = $port, host = "127.0.0.1" }""") {
                val loadRedistributor = mockk<LoadRedistributor>()
                val app = Application(null, mockk(), mockk(), loadRedistributor, mockk(), mockk())
                try {
                    val client = HttpClient.newHttpClient()
                    val uri = URI(
                        "http://127.0.0.1:$port/move-endpoints/move-endpoint?conference=a@b.c&endpoint=e&bridge=x"
                    )
                    val request = HttpRequest.newBuilder(uri).GET().build()
                    for (failure in listOf(BridgeNotFoundException("x"), ConferenceNotFoundException("a@b.c"))) {
                        every { loadRedistributor.moveEndpoint("a@b.c", "e", "x") } throws failure
                        client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode() shouldBe 404
                    }
                    verify(exactly = 2) { loadRedistributor.moveEndpoint("a@b.c", "e", "x") }
                } finally {
                    app.stop()
                }
            }
        }
    }
}
