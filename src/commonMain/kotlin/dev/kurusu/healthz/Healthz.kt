package dev.kurusu.healthz

import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationPlugin
import io.ktor.server.application.createApplicationPlugin
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing

public val Healthz: ApplicationPlugin<Unit> =
    createApplicationPlugin(name = "Healthz") {
        application.routing {
            get("/healthz") {
                call.respondText(
                    text = "ok",
                    contentType = ContentType.Text.Plain,
                    status = HttpStatusCode.OK,
                )
            }
        }
    }
