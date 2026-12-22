package com.pulseapi.controller;

import com.pulseapi.dto.dashboard.DashboardResumoResponseDTO;
import com.pulseapi.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.pulseapi.dto.dashboard.OeeProducaoResponseDTO;
import com.pulseapi.service.OeeService;
import org.springframework.web.bind.annotation.PathVariable;

@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;
    private final OeeService oeeService;

    public DashboardController(
            DashboardService dashboardService,
            OeeService oeeService
    ) {
        this.dashboardService = dashboardService;
        this.oeeService = oeeService;
    }

    @GetMapping("/resumo")
    @PreAuthorize(
            "hasAnyRole('ADMIN', 'GESTOR', 'SUPERVISOR', 'OPERADOR')"
    )
    public ResponseEntity<DashboardResumoResponseDTO>
    buscarResumo() {
        return ResponseEntity.ok(
                dashboardService.buscarResumo()
        );
    }

    @GetMapping("/producoes/{producaoId}/oee")
    @PreAuthorize(
            "hasAnyRole('ADMIN', 'GESTOR', 'SUPERVISOR', 'OPERADOR')"
    )
    public ResponseEntity<OeeProducaoResponseDTO> buscarOee(
            @PathVariable Long producaoId
    ) {
        return ResponseEntity.ok(
                oeeService.calcular(producaoId)
        );
    }
}