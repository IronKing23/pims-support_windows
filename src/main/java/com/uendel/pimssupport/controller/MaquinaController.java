package com.uendel.pimssupport.controller;

import com.uendel.pimssupport.model.Maquina;
import com.uendel.pimssupport.service.MaquinaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController // Diz que essa classe responde a requisições WEB
@RequestMapping("/api/maquinas") // O endereço base será: localhost:8080/api/maquinas
public class MaquinaController {

    @Autowired
    private MaquinaService maquinaService;

    @PostMapping // Para criar nova máquina
    public ResponseEntity<?> criarMaquina(@RequestBody Maquina maquina) {
        try {
            Maquina novaMaquina = maquinaService.salvarMaquina(maquina);
            return ResponseEntity.ok(novaMaquina);
        } catch (Exception e) {
            // Se der erro (duplicada), devolve erro 400 com a mensagem
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping // Para listar todas
    public List<Maquina> listarMaquinas() {
        return maquinaService.listarTodas();
    }
}