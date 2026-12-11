package com.merchantplatform.identity.controller;

import com.merchantplatform.common.constants.ApiPaths;
import com.merchantplatform.common.response.ApiResponse;
import com.merchantplatform.identity.dto.CategoryRequest;
import com.merchantplatform.identity.dto.CategoryResponse;
import com.merchantplatform.identity.dto.CategorySearchResponse;
import com.merchantplatform.identity.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Category")
@RestController
@RequestMapping(ApiPaths.API_V1)
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @Operation(summary = "Add or update category by categoryId")
    @PutMapping("/add-update-category")
    public ResponseEntity<ApiResponse<CategoryResponse>> updateCategory(
            @RequestBody CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.success("Offer updated successfully",
                        categoryService.addOrUpdateCategory(request)));
    }

    @Operation(summary = "Delete category by categoryId")
    @PatchMapping("/delete-category")
    public ResponseEntity<ApiResponse<CategoryResponse>> inactiveCategory(
            @RequestParam Long categoryId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.success("Category deleted successfully",
                        categoryService.inactiveCategory(categoryId)));
    }

    @Operation(summary = "Get category details against categoryId")
    @GetMapping("/category")
    public ResponseEntity<ApiResponse<CategoryResponse>> getCategoryAgainstCategoryId(
            @RequestParam Long categoryId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.success("Category fetch successfully",
                        categoryService.getCategoryAgainstCategoryId(categoryId)));
    }

    @Operation(summary = "Fetch all category details with pagination")
    @GetMapping("/all-categories")
    public ResponseEntity<ApiResponse<Page<CategoryResponse>>> getAllCategoryDetails(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                categoryService.getAllCategoryDetails(page, size)));
    }

    @Operation(summary = "Search all categories by code, name, description")
    @GetMapping("/search-category")
    public ResponseEntity<ApiResponse<Page<CategorySearchResponse>>> searchCategories(
            @RequestParam String search, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success(categoryService.searchCategories(search, page, size)));
    }

}
