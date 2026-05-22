package com.hearmind.service;

import com.hearmind.dto.category.CategoryResponse;
import com.hearmind.entity.Category;
import com.hearmind.repository.CategoryRepository;
import com.hearmind.repository.VoiceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class CategoryService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy.MM.dd")
            .withZone(ZoneId.systemDefault());

    private final CategoryRepository categoryRepository;
    private final VoiceRepository voiceRepository;

    public CategoryService(CategoryRepository categoryRepository, VoiceRepository voiceRepository) {
        this.categoryRepository = categoryRepository;
        this.voiceRepository = voiceRepository;
    }

    public List<CategoryResponse> listCategories(Long userId) {
        List<Category> categories = categoryRepository.findByUserIdOrderByIdDesc(userId);
        List<CategoryResponse> result = new ArrayList<>();
        for (Category cat : categories) {
            result.add(toCategoryResponse(cat, true));
        }
        return result;
    }

    public CategoryResponse createCategory(Long userId, String name, Integer age, String gender) {
        Category cat = new Category();
        cat.setUserId(userId);
        cat.setName(name);
        cat.setAge(age);
        cat.setGender(normalizeGender(gender));
        categoryRepository.save(cat);
        return toCategoryResponse(cat, true);
    }

    public CategoryResponse updateCategory(Long userId, Long id, String name, Integer age, String gender) {
        Category cat = getOwnedCategory(userId, id);
        cat.setName(name);
        if (age != null) cat.setAge(age);
        if (gender != null && !gender.isBlank()) cat.setGender(normalizeGender(gender));
        categoryRepository.save(cat);
        return toCategoryResponse(cat, true);
    }

    public void deleteCategory(Long userId, Long id) {
        Category cat = getOwnedCategory(userId, id);
        categoryRepository.delete(cat);
    }

    public Category getOwnedCategory(Long userId, Long id) {
        Category cat = categoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));
        if (!cat.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        return cat;
    }

    private CategoryResponse toCategoryResponse(Category cat, boolean includeStats) {
        Long totalSessions = null;
        String lastSession = null;
        if (includeStats) {
            totalSessions = voiceRepository.countByCategoryId(cat.getId());
            lastSession = voiceRepository.findTopByCategoryIdOrderByCreatedAtDesc(cat.getId())
                    .map(v -> DATE_FMT.format(v.getCreatedAt()))
                    .orElse("-");
        }
        return new CategoryResponse(
                cat.getId(), cat.getName(), cat.getAge(), cat.getGender(),
                totalSessions, lastSession
        );
    }

    private String normalizeGender(String gender) {
        if (gender == null) return "";
        return switch (gender.toUpperCase()) {
            case "M", "MALE" -> "남성";
            case "F", "FEMALE" -> "여성";
            default -> gender;
        };
    }
}
