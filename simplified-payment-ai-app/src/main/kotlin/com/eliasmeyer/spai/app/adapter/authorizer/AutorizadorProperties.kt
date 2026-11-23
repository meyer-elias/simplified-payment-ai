package com.eliasmeyer.spai.app.adapter.authorizer

import org.springframework.boot.context.properties.ConfigurationProperties
import java.net.URI
import java.time.Duration

@ConfigurationProperties("spai.autorizador")
data class AutorizadorProperties(
    val url: URI,
    val connectTimeout: Duration = Duration.ofSeconds(2),
    val readTimeout: Duration = Duration.ofSeconds(3)
)
