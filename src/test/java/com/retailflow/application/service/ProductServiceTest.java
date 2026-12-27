package com.retailflow.application.service;

import com.retailflow.application.port.out.ProductRepositoryPort;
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

    private ProductService productService;

    private UUID companyId;
    private UUID productId;

    @BeforeEach
    void setUp() {
        productService = new ProductService(productRepository);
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
                new BigDecimal("999.99")
        );

        assertNotNull(result.getId());
        assertEquals(companyId, result.getCompanyId());
        assertEquals("SKU-001", result.getSku());
        assertEquals("Laptop", result.getName());
        assertTrue(result.isActive());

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
                        new BigDecimal("999.99")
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
                new BigDecimal("1299.99")
        );

        assertEquals("Gaming Laptop", result.getName());
        assertEquals("Updated description", result.getDescription());
        assertEquals(new BigDecimal("1299.99"), result.getPrice());

        verify(productRepository).save(product);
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
                        new BigDecimal("1299.99")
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
}