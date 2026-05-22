package com.hearmind.controller;

import com.hearmind.dto.category.CategoryResponse;
import com.hearmind.dto.common.ErrorResponse;
import com.hearmind.dto.common.MessageResponse;
import com.hearmind.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/client")
@Tag(name = "Client", description = "내담자 API")
@SecurityRequirement(name = "BearerAuth")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    @Operation(summary = "내담자 목록 조회")
    @ApiResponse(responseCode = "200", description = "내담자 목록",
            content = @Content(array = @ArraySchema(schema = @Schema(implementation = CategoryResponse.class))))
    public ResponseEntity<List<CategoryResponse>> list(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("currentUserId");
        return ResponseEntity.ok(categoryService.listCategories(userId));
    }

    @PostMapping
    @Operation(summary = "내담자 등록")
    @Parameters({
            @Parameter(name = "name", required = true, example = "김민수"),
            @Parameter(name = "age", required = false, example = "19"),
            @Parameter(name = "gender", required = false, example = "남성")
    })
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "등록 성공",
                    content = @Content(schema = @Schema(implementation = CategoryResponse.class))),
            @ApiResponse(responseCode = "401", description = "인증 필요",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<CategoryResponse> create(
            HttpServletRequest request,
            @RequestParam("name") String name,
            @RequestParam(value = "age", required = false) Integer age,
            @RequestParam(value = "gender", required = false) String gender) {
        Long userId = (Long) request.getAttribute("currentUserId");
        return ResponseEntity.ok(categoryService.createCategory(userId, name, age, gender));
    }

    @PutMapping("/{clientId}")
    @Operation(summary = "내담자 수정")
    @Parameters({
            @Parameter(name = "name", required = true),
            @Parameter(name = "age", required = false),
            @Parameter(name = "gender", required = false)
    })
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "수정 성공",
                    content = @Content(schema = @Schema(implementation = CategoryResponse.class))),
            @ApiResponse(responseCode = "404", description = "내담자 없음",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<CategoryResponse> update(
            HttpServletRequest request,
            @Parameter(description = "내담자 ID") @PathVariable Long clientId,
            @RequestParam("name") String name,
            @RequestParam(value = "age", required = false) Integer age,
            @RequestParam(value = "gender", required = false) String gender) {
        Long userId = (Long) request.getAttribute("currentUserId");
        return ResponseEntity.ok(categoryService.updateCategory(userId, clientId, name, age, gender));
    }

    @DeleteMapping("/{clientId}")
    @Operation(summary = "내담자 삭제")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "삭제 완료",
                    content = @Content(schema = @Schema(implementation = MessageResponse.class))),
            @ApiResponse(responseCode = "404", description = "내담자 없음",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    public ResponseEntity<MessageResponse> delete(
            HttpServletRequest request,
            @Parameter(description = "내담자 ID") @PathVariable Long clientId) {
        Long userId = (Long) request.getAttribute("currentUserId");
        categoryService.deleteCategory(userId, clientId);
        return ResponseEntity.ok(new MessageResponse("Deleted"));
    }
}
