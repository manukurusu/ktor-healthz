package dev.kurusu.healthz

import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.application.install
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals

class HealthzTest {
    @Test
    fun `healthz returns 200 ok`() =
        testApplication {
            application {
                install(Healthz)
            }

            val response = client.get("/healthz")

            assertEquals(HttpStatusCode.OK, response.status)
            assertEquals(ContentType.Text.Plain, response.contentType()?.withoutParameters())
            assertEquals("ok", response.bodyAsText())
        }
}
