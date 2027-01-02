package com.retailflow.application.service;

import com.retailflow.application.exception.InvalidProductCategoryException;
import com.retailflow.application.port.out.CategoryRepositoryPort;
import com.retailflow.application.port.out.ProductRepositoryPort;
import com.retailflow.domain.model.Category;
import com.retailflow.domain.model.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProductServiceTest {

    @Mock
    private ProductRepositoryPort productRepository;

    @Mock
    private CategoryRepositoryPort categoryRepository;

    private ProductService productService;

    private UUID companyId;
    private UUID productId;

    @BeforeEach
    void setUp() {
        productService = new ProductService(productRepository, categoryRepository);
        companyId = UUID.randomUUID();
        productId = UUID.randomUUID();
    }

    @Test
    void shouldCreateProductWhenSkuDoesNotExist() {
        when(productRepository.existsByCompanyIdAndSku(companyId, "SKU-001"))
                .thenReturn(false);

        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Product result = productService.createProduct(
                companyId,
                "SKU-001",
                "Laptop",
                "Business laptop",
                new BigDecimal("999.99"),
                null
        );

        assertNotNull(result.getId());
        assertEquals(companyId, result.getCompanyId());
        assertEquals("SKU-001", result.getSku());
        assertEquals("Laptop", result.getName());
        assertNull(result.getCategoryId());
        assertTrue(result.isActive());

        verify(productRepository).save(any(Product.class));
        verifyNoInteractions(categoryRepository);
    }

    @Test
    void shouldCreateProductWithActiveCategory() {
        UUID categoryId = UUID.randomUUID();
        Category category = new Category(
                categoryId,
                companyId,
                "Electronics",
                "Electronic products",
                true
        );

        when(productRepository.existsByCompanyIdAndSku(companyId, "SKU-001"))
                .thenReturn(false);
        when(categoryRepository.findByCompanyIdAndId(companyId, categoryId))
                .thenReturn(Optional.of(category));
        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Product result = productService.createProduct(
                companyId,
                "SKU-001",
                "Laptop",
                "Business laptop",
                new BigDecimal("999.99"),
                categoryId
        );

        assertEquals(categoryId, result.getCategoryId());
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void shouldThrowExceptionWhenCreatingProductWithExistingSku() {
        when(productRepository.existsByCompanyIdAndSku(companyId, "SKU-001"))
                .thenReturn(true);

        assertThrows(IllegalArgumentException.class, () ->
                productService.createProduct(
                        companyId,
                        "SKU-001",
                        "Laptop",
                        "Business laptop",
                        new BigDecimal("999.99"),
                        null
                )
        );

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void shouldThrowExceptionWhenCreatingProductWithNonExistentOrForeignCategory() {
        UUID categoryId = UUID.randomUUID();

        when(productRepository.existsByCompanyIdAndSku(companyId, "SKU-001"))
                .thenReturn(false);
        when(categoryRepository.findByCompanyIdAndId(companyId, categoryId))
                .thenReturn(Optional.empty());

        assertThrows(InvalidProductCategoryException.class, () ->
                productService.createProduct(
                        companyId,
                        "SKU-001",
                        "Laptop",
                        "Business laptop",
                        new BigDecimal("999.99"),
                        categoryId
                )
        );

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void shouldThrowExceptionWhenCreatingProductWithInactiveCategory() {
        UUID categoryId = UUID.randomUUID();
        Category inactiveCategory = new Category(
                categoryId,
                companyId,
                "Electronics",
                "Electronic products",
                false
        );

        when(productRepository.existsByCompanyIdAndSku(companyId, "SKU-001"))
                .thenReturn(false);
        when(categoryRepository.findByCompanyIdAndId(companyId, categoryId))
                .thenReturn(Optional.of(inactiveCategory));

        assertThrows(InvalidProductCategoryException.class, () ->
                productService.createProduct(
                        companyId,
                        "SKU-001",
                        "Laptop",
                        "Business laptop",
                        new BigDecimal("999.99"),
                        categoryId
                )
        );

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void shouldUpdateProductWhenProductExists() {
        Product product = new Product(
                productId,
                companyId,
                "SKU-001",
                "Laptop",
                "Old description",
                new BigDecimal("999.99"),
                true
        );

        when(productRepository.findByCompanyIdAndId(companyId, productId))
                .thenReturn(Optional.of(product));

        when(productRepository.save(product)).thenReturn(product);

        Product result = productService.updateProduct(
                companyId,
                productId,
                "Gaming Laptop",
                "Updated description",
                new BigDecimal("1299.99"),
                null
        );

        assertEquals("Gaming Laptop", result.getName());
        assertEquals("Updated description", result.getDescription());
        assertEquals(new BigDecimal("1299.99"), result.getPrice());
        assertNull(result.getCategoryId());

        verify(productRepository).save(product);
        verifyNoInteractions(categoryRepository);
    }

    @Test
    void shouldUpdateProductWithActiveCategory() {
        UUID categoryId = UUID.randomUUID();
        UUID oldCategoryId = UUID.randomUUID();
        Product product = new Product(
                productId,
                companyId,
                "SKU-001",
                "Laptop",
                "Old description",
                new BigDecimal("999.99"),
                oldCategoryId,
                true
        );
        Category category = new Category(
                categoryId,
                companyId,
                "Electronics",
                "Electronic products",
                true
        );

        when(productRepository.findByCompanyIdAndId(companyId, productId))
                .thenReturn(Optional.of(product));
        when(categoryRepository.findByCompanyIdAndId(companyId, categoryId))
                .thenReturn(Optional.of(category));
        when(productRepository.save(product)).thenReturn(product);

        Product result = productService.updateProduct(
                companyId,
                productId,
                "Gaming Laptop",
                "Updated description",
                new BigDecimal("1299.99"),
                categoryId
        );

        assertEquals(categoryId, result.getCategoryId());
        verify(productRepository).save(product);
    }

    @Test
    void shouldThrowExceptionWhenUpdatingProductWithInactiveCategory() {
        UUID categoryId = UUID.randomUUID();
        Product product = new Product(
                productId,
                companyId,
                "SKU-001",
                "Laptop",
                "Old description",
                new BigDecimal("999.99"),
                true
        );
        Category inactiveCategory = new Category(
                categoryId,
                companyId,
                "Electronics",
                "Electronic products",
                false
        );

        when(productRepository.findByCompanyIdAndId(companyId, productId))
                .thenReturn(Optional.of(product));
        when(categoryRepository.findByCompanyIdAndId(companyId, categoryId))
                .thenReturn(Optional.of(inactiveCategory));

        assertThrows(InvalidProductCategoryException.class, () ->
                productService.updateProduct(
                        companyId,
                        productId,
                        "Gaming Laptop",
                        "Updated description",
                        new BigDecimal("1299.99"),
                        categoryId
                )
        );

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void shouldThrowExceptionWhenUpdatingNonExistingProduct() {
        when(productRepository.findByCompanyIdAndId(companyId, productId))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
                productService.updateProduct(
                        companyId,
                        productId,
                        "Gaming Laptop",
                        "Updated description",
                        new BigDecimal("1299.99"),
                        null
                )
        );

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void shouldDeactivateProductWhenProductExists() {
        Product product = new Product(
                productId,
                companyId,
                "SKU-001",
                "Laptop",
                "Business laptop",
                new BigDecimal("999.99"),
                true
        );

        when(productRepository.findByCompanyIdAndId(companyId, productId))
                .thenReturn(Optional.of(product));

        productService.deactivateProduct(companyId, productId);

        assertFalse(product.isActive());
        verify(productRepository).save(product);
    }

    @Test
    void shouldThrowExceptionWhenDeactivatingNonExistingProduct() {
        when(productRepository.findByCompanyIdAndId(companyId, productId))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
                productService.deactivateProduct(companyId, productId)
        );

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void shouldListProductsForCompany() {
        Product firstProduct = new Product(
                UUID.randomUUID(),
                companyId,
                "SKU-001",
                "Laptop",
                "Business laptop",
                new BigDecimal("999.99"),
                true
        );

        Product secondProduct = new Product(
                UUID.randomUUID(),
                companyId,
                "SKU-002",
                "Keyboard",
                "Mechanical keyboard",
                new BigDecimal("79.99"),
                true
        );

        List<Product> products = List.of(firstProduct, secondProduct);

        when(productRepository.findAllByCompanyId(companyId))
                .thenReturn(products);

        List<Product> result = productService.listProducts(companyId);

        assertEquals(2, result.size());
        assertEquals("Laptop", result.get(0).getName());
        assertEquals("Keyboard", result.get(1).getName());

        verify(productRepository).findAllByCompanyId(companyId);
    }

    @Test
    void shouldGetProductByIdWhenProductExists() {
        Product product = new Product(
                productId,
                companyId,
                "SKU-001",
                "Laptop",
                "Business laptop",
                new BigDecimal("999.99"),
                true
        );

        when(productRepository.findByCompanyIdAndId(companyId, productId))
                .thenReturn(Optional.of(product));

        Product result = productService.getProductById(companyId, productId);

        assertEquals(productId, result.getId());
        assertEquals(companyId, result.getCompanyId());
        assertEquals("Laptop", result.getName());

        verify(productRepository).findByCompanyIdAndId(companyId, productId);
    }

    @Test
    void shouldThrowExceptionWhenGettingNonExistingProduct() {
        when(productRepository.findByCompanyIdAndId(companyId, productId))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
                productService.getProductById(companyId, productId)
        );

        verify(productRepository).findByCompanyIdAndId(companyId, productId);
    }

    @Test
    void shouldRejectNullCompanyIdOnProductOperations() {
        assertThrows(IllegalArgumentException.class, () ->
                productService.createProduct(
                        null,
                        "SKU-001",
                        "Laptop",
                        "Business laptop",
                        new BigDecimal("999.99"),
                        null
                )
        );
        assertThrows(IllegalArgumentException.class, () ->
                productService.listProducts(null)
        );
        assertThrows(IllegalArgumentException.class, () ->
                productService.getProductById(null, productId)
        );
        assertThrows(IllegalArgumentException.class, () ->
                productService.updateProduct(
                        null,
                        productId,
                        "Gaming Laptop",
                        "Updated description",
                        new BigDecimal("1299.99"),
                        null
                )
        );
        assertThrows(IllegalArgumentException.class, () ->
                productService.deactivateProduct(null, productId)
        );

        verifyNoInteractions(productRepository, categoryRepository);
    }

    @Test
    void shouldRejectNullProductIdOnProductLookupAndMutation() {
        assertThrows(IllegalArgumentException.class, () ->
                productService.getProductById(companyId, null)
        );
        assertThrows(IllegalArgumentException.class, () ->
                productService.updateProduct(
                        companyId,
                        null,
                        "Gaming Laptop",
                        "Updated description",
                        new BigDecimal("1299.99"),
                        null
                )
        );
        assertThrows(IllegalArgumentException.class, () ->
                productService.deactivateProduct(companyId, null)
        );

        verifyNoInteractions(productRepository, categoryRepository);
    }
}
