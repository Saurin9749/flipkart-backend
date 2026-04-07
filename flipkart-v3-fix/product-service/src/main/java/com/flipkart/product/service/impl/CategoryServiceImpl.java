package com.flipkart.product.service.impl;

import com.flipkart.common.exception.BusinessException;
import com.flipkart.common.exception.ResourceNotFoundException;
import com.flipkart.product.dto.request.CategoryRequest;
import com.flipkart.product.dto.response.CategoryResponse;
import com.flipkart.product.entity.Category;
import com.flipkart.product.repository.CategoryRepository;
import com.flipkart.product.service.CategoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;


    // GET ROOT CATEGORIES
    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> getAllRootCategories() {

        return categoryRepository
                .findByParentIsNullAndIsActiveTrueOrderBySortOrderAsc()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }


    // GET CATEGORY BY ID
    @Override
    @Transactional(readOnly = true)
    public CategoryResponse getCategoryById(String id) {

        Category category = categoryRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Category", "id", id));

        if (!Boolean.TRUE.equals(category.getIsActive())) {
            throw new ResourceNotFoundException("Category", "id", id);
        }

        return mapToResponse(category);
    }


    // GET CATEGORY BY SLUG
    @Override
    @Transactional(readOnly = true)
    public CategoryResponse getCategoryBySlug(String slug) {

        Category category = categoryRepository
                .findBySlugAndIsActiveTrue(slug)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Category", "slug", slug));

        return mapToResponse(category);
    }


    // GET SUBCATEGORIES
    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> getSubCategories(String parentId) {

        return categoryRepository
                .findByParent_IdAndIsActiveTrueOrderBySortOrderAsc(parentId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }


    // CREATE CATEGORY
    @Override
    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {

        String slug = generateSlug(request.getName());

        if (categoryRepository.existsBySlug(slug)) {
            throw new BusinessException(
                    "CATEGORY_EXISTS",
                    "Category with name '" + request.getName() + "' already exists"
            );
        }

        Category category = new Category();
        category.setName(request.getName());
        category.setSlug(slug);
        category.setDescription(request.getDescription());
        category.setImageUrl(request.getImageUrl());
        category.setSortOrder(request.getSortOrder() != null ? request.getSortOrder() : 0);
        category.setIsActive(true);
        category.setLevel(0);

        if (request.getParentId() != null && !request.getParentId().isBlank()) {

            Category parent = categoryRepository
                    .findById(request.getParentId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Category",
                                    "parentId",
                                    request.getParentId()));

            category.setParent(parent);
            category.setLevel(parent.getLevel() + 1);
        }

        return mapToResponse(categoryRepository.save(category));
    }


    // UPDATE CATEGORY
    @Override
    @Transactional
    public CategoryResponse updateCategory(String id, CategoryRequest request) {

        Category category = categoryRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Category", "id", id));

        String newSlug = generateSlug(request.getName());

        if (!newSlug.equals(category.getSlug())
                && categoryRepository.existsBySlug(newSlug)) {

            throw new BusinessException(
                    "SLUG_CONFLICT",
                    "A category with the name '" + request.getName() + "' already exists"
            );
        }

        category.setName(request.getName());
        category.setSlug(newSlug);
        category.setDescription(request.getDescription());

        if (request.getImageUrl() != null) {
            category.setImageUrl(request.getImageUrl());
        }

        if (request.getSortOrder() != null) {
            category.setSortOrder(request.getSortOrder());
        }

        return mapToResponse(categoryRepository.save(category));
    }


    // DELETE CATEGORY
    @Override
    @Transactional
    public void deleteCategory(String id) {

        Category category = categoryRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Category", "id", id));

        if (categoryRepository.existsByParent_IdAndIsActiveTrue(id)) {
            throw new BusinessException(
                    "CATEGORY_HAS_CHILDREN",
                    "Cannot delete category with subcategories"
            );
        }

        category.setIsActive(false);
        categoryRepository.save(category);
    }


    // DTO MAPPING
    private CategoryResponse mapToResponse(Category c) {

        List<CategoryResponse> subCategories =
                categoryRepository
                        .findByParent_IdAndIsActiveTrueOrderBySortOrderAsc(c.getId())
                        .stream()
                        .map(child -> CategoryResponse.builder()
                                .id(child.getId())
                                .name(child.getName())
                                .slug(child.getSlug())
                                .description(child.getDescription())
                                .imageUrl(child.getImageUrl())
                                .parentId(c.getId())
                                .level(child.getLevel())
                                .isActive(child.getIsActive())
                                .sortOrder(child.getSortOrder())
                                .subCategories(List.of())
                                .build())
                        .collect(Collectors.toList());

        return CategoryResponse.builder()
                .id(c.getId())
                .name(c.getName())
                .slug(c.getSlug())
                .description(c.getDescription())
                .imageUrl(c.getImageUrl())
                .parentId(c.getParent() != null ? c.getParent().getId() : null)
                .level(c.getLevel())
                .isActive(c.getIsActive())
                .sortOrder(c.getSortOrder())
                .subCategories(subCategories)
                .build();
    }


    // SLUG GENERATOR
    private String generateSlug(String name) {

        return Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("[^\\p{ASCII}]", "")
                .toLowerCase()
                .replaceAll("[^a-z0-9\\s-]", "")
                .trim()
                .replaceAll("\\s+", "-");
    }
}