package com.hearmind.controller;

import com.hearmind.dto.client.ClientReportResponse;
import com.hearmind.dto.common.ErrorResponse;
import com.hearmind.service.ClientReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/client")
@Tag(name = "ClientReport", description = "내담자 종합 리포트 API")
@SecurityRequirement(name = "BearerAuth")
public class ClientReportController {

    private final ClientReportService clientReportService;

    public ClientReportController(ClientReportService clientReportService) {
        this.clientReportService = clientReportService;
    }

    @GetMapping("/{clientId}/report")
    @Operation(summary = "내담자 종합 리포트 조회")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "리포트",
                    content = @Content(schema = @Schema(implementation = ClientReportResponse.class))),
            @ApiResponse(responseCode = "404", description = "내담자 없음",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<ClientReportResponse> getReport(
            HttpServletRequest request,
            @Parameter(description = "내담자 ID") @PathVariable Long clientId) {
        Long userId = (Long) request.getAttribute("currentUserId");
        return ResponseEntity.ok(clientReportService.getClientReport(userId, clientId));
    }
}
