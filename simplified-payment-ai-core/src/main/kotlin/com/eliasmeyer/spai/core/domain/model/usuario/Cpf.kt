package com.eliasmeyer.spai.core.domain.model.usuario

class Cpf(numero: String) : Documento(numero) {

    companion object {

        private val ONZE_DIGITOS = "\\d{11}".toRegex()

        private fun isValid(digits: String): Boolean {
            // Exige exatamente 11 dígitos numéricos (evita StringIndexOutOfBounds abaixo)
            if (!digits.matches(ONZE_DIGITOS)) {
                return false
            }

            // Rejeita CPF com todos os dígitos iguais
            if (digits.matches("(\\d)\\1{10}".toRegex())) {
                return false
            }

            // Valida primeiro dígito verificador
            var sum = 0
            for (i in 0..8) {
                sum += (10 - i) * (digits.get(i).code - '0'.code)
            }
            var firstDigit = 11 - (sum % 11)
            if (firstDigit > 9) {
                firstDigit = 0
            }

            // Valida segundo dígito verificador
            sum = 0
            for (i in 0..9) {
                sum += (11 - i) * (if (i < 9) (digits[i].code - '0'.code) else firstDigit)
            }
            var secondDigit = 11 - (sum % 11)
            if (secondDigit > 9) {
                secondDigit = 0
            }

            // Compara dígitos calculados com os fornecidos
            return digits[9].code - '0'.code == firstDigit &&
                    digits[10].code - '0'.code == secondDigit
        }
    }

    init {
        require(
            isValid(numero),
            { "CPF inválido: dígitos verificadores não correspondem" })
    }

    override fun getNumero(): String {
        return rawNumero.replace("(\\d{3})(\\d{3})(\\d{3})(\\d{2})".toRegex(), "$1.$2.$3-$4")
    }
}