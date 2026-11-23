package com.eliasmeyer.spai.app

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@SpringBootApplication
@ConfigurationPropertiesScan
class SpaiApplication

fun main(args: Array<String>) {
    runApplication<SpaiApplication>(*args)
}
