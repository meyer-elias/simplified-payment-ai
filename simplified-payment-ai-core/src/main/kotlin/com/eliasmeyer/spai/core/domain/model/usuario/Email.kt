package com.eliasmeyer.spai.core.domain.model.usuario

import java.util.regex.Pattern

data class Email(val address: String) {

    companion object {
        val EMAIL_PATTERN: Pattern =
            Pattern.compile("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$")
    }

    init {
        require(
            EMAIL_PATTERN.matcher(
                address
            ).matches(), { "O endereço de email não é válido" })
    }
}
