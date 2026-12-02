package com.nexo.sistema_gestao.controller;

import com.nexo.sistema_gestao.integration.*;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/integracoes")
public class IntegracoesController {
    private final ProvedorIa ia;
    private final GatewayPagamento pagamento;
    private final CanalComunicacao comunicacao;

    public IntegracoesController(ProvedorIa ia, GatewayPagamento pagamento, CanalComunicacao comunicacao) {
        this.ia = ia; this.pagamento = pagamento; this.comunicacao = comunicacao;
    }

    /** Apenas metadados. Credenciais e endereços de provedores nunca são enviados ao navegador. */
    @GetMapping
    public ResponseEntity<?> status() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of(
                "ia", status(ia), "pagamento", status(pagamento), "comunicacao", status(comunicacao)));
    }

    private record Status(String provedor, boolean configurada) {}
    private static Status status(IntegracaoExterna integracao) {
        return new Status(integracao.provedor(), integracao.configurada());
    }
}
