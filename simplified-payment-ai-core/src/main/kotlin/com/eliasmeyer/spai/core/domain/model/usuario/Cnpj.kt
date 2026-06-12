package com.eliasmeyer.spai.core.domain.model.usuario

class Cnpj(numero: String) : Documento(numero) {

    companion object {

        /**
         * Valida a sequência de verificação do CNPJ.
         */
        private fun isValid(cnpj: String): Boolean {
            if (cnpj.isBlank() || cnpj.length != 14) {
                return false
            }

            // Rejeita CNPJ com todos os dígitos iguais
            if (cnpj.matches("(\\d)\\1{13}".toRegex())) {
                return false
            }

            // Valida primeiro dígito verificador
            val weights1 = intArrayOf(5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2)
            var sum = 0
            for (i in 0..11) {
                sum += (cnpj[i].code - '0'.code) * weights1[i]
            }
            var firstDigit = 11 - (sum % 11)
            if (firstDigit > 9) {
                firstDigit = 0
            }

            // Valida segundo dígito verificador
            val weights2 = intArrayOf(6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2)
            sum = 0
            for (i in 0..12) {
                sum += (cnpj[i].code - '0'.code) * weights2[i]
            }
            var secondDigit = 11 - (sum % 11)
            if (secondDigit > 9) {
                secondDigit = 0
            }

            // Compara dígitos calculados com os fornecidos
            return cnpj[12].code - '0'.code == firstDigit &&
                    cnpj[13].code - '0'.code == secondDigit
        }
    }

    init {
        require(isValid(numero)) { "CNPJ inválido: dígitos verificadores não correspondem" }
    }

    override fun getNumero(): String {
        return rawNumero.replace(
            "(\\d{2})(\\d{3})(\\d{3})(\\d{4})(\\d{2})".toRegex(),
            "$1.$2.$3/$4-$5"
        )
    }
}