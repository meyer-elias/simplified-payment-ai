package com.eliasmeyer.spai.app.adapter.web

import com.eliasmeyer.spai.core.application.ports.`in`.ConsultarTransferenciaUseCase
import com.eliasmeyer.spai.core.application.ports.`in`.TransferirUseCase
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.servlet.support.ServletUriComponentsBuilder
import java.util.*

@RestController
@RequestMapping("/transfer", produces = [MediaType.APPLICATION_JSON_VALUE])
class TransferController(
    private val transferirUseCase: TransferirUseCase,
    private val consultarTransferenciaUseCase: ConsultarTransferenciaUseCase
) {

    @PostMapping(consumes = [MediaType.APPLICATION_JSON_VALUE])
    fun transferir(@RequestBody request: TransferRequest): ResponseEntity<TransferResponse> {
        val resultado = transferirUseCase.transferir(request.toCommand())
        val location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(resultado.id)
            .toUri()
        return ResponseEntity.created(location).body(TransferResponse.from(resultado))
    }

    @GetMapping("/{id}")
    fun buscar(@PathVariable id: UUID): TransferResponse =
        TransferResponse.from(consultarTransferenciaUseCase.buscar(id))
}
