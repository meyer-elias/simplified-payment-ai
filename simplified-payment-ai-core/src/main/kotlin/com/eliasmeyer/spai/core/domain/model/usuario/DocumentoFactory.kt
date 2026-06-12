package com.eliasmeyer.spai.core.domain.model.usuario

class DocumentoFactory private constructor() {
    companion object {
        private const val CPF_LENGTH: Int = 11
        private const val CNPJ_LENGTH: Int = 14

        /**
         * Cria um documento a partir de um número.
         *
         * @param numeroDocumento número do documento (com ou sem formatação)
         * @return instância de CPF ou CNPJ
         * @throws IllegalArgumentException se o documento é inválido
         */
        fun make(numeroDocumento: String): Documento {
            require(!(numeroDocumento.isBlank())) { "Número de documento é obrigatório" }

            val digits = removeNonDigits(numeroDocumento)

            require(!digits.isBlank()) { "Documento inválido: nenhum dígito encontrado" }

            return when (digits.length) {
                CPF_LENGTH -> Cpf(
                    digits
                )

                CNPJ_LENGTH -> Cnpj(
                    digits
                )

                else -> throw IllegalArgumentException(
                    String.format(
                        "Documento inválido: deve ter %d (CPF) ou %d (CNPJ) dígitos, mas tem %d",
                        CPF_LENGTH, CNPJ_LENGTH, digits.length
                    )
                )
            }
        }

        /**
         * Remove caracteres não numéricos.
         */
        private fun removeNonDigits(value: String): String {
            return value.replace("\\D".toRegex(), "")
        }
    }
}