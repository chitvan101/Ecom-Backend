package com.ecommerce.productservice;

import com.ecommerce.productservice.entity.Product;
import com.ecommerce.productservice.exception.*;
import com.ecommerce.productservice.repository.ProductRepository;
import com.ecommerce.productservice.service.ProductService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductService Unit Tests")
class ProductServiceTest {

    @Mock private ProductRepository productRepository;
    @InjectMocks private ProductService productService;

    private Product sampleProduct;

    @BeforeEach
    void setUp() {
        sampleProduct = Product.builder()
                .id(1L)
                .name("iPhone 15")
                .description("Apple iPhone 15 128GB")
                .price(new BigDecimal("79999.00"))
                .stockQuantity(50)
                .category("Electronics")
                .build();
    }

    // ───── getAllProducts() ─────

    @Test
    @DisplayName("Should return all products")
    void getAllProducts_ReturnsList() {
        when(productRepository.findAll()).thenReturn(List.of(sampleProduct));

        List<Product> result = productService.getAllProducts();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("iPhone 15");
    }

    @Test
    @DisplayName("Should return empty list when no products")
    void getAllProducts_Empty() {
        when(productRepository.findAll()).thenReturn(Collections.emptyList());

        List<Product> result = productService.getAllProducts();

        assertThat(result).isEmpty();
    }

    // ───── getById() ─────

    @Test
    @DisplayName("Should return product when id exists")
    void getById_Found() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));

        Product result = productService.getById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getPrice()).isEqualByComparingTo("79999.00");
    }

    @Test
    @DisplayName("Should throw ProductNotFoundException when id missing")
    void getById_NotFound_ThrowsException() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getById(99L))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining("99");
    }

    // ───── create() ─────

    @Test
    @DisplayName("Should create and return saved product")
    void create_Success() {
        when(productRepository.save(any(Product.class))).thenReturn(sampleProduct);

        Product result = productService.create(sampleProduct);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        verify(productRepository).save(sampleProduct);
    }

    // ───── update() ─────

    @Test
    @DisplayName("Should update product fields correctly")
    void update_Success() {
        Product updatedData = Product.builder()
                .name("iPhone 15 Pro")
                .description("Updated desc")
                .price(new BigDecimal("99999.00"))
                .stockQuantity(30)
                .category("Electronics")
                .build();

        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        Product result = productService.update(1L, updatedData);

        assertThat(result.getName()).isEqualTo("iPhone 15 Pro");
        assertThat(result.getPrice()).isEqualByComparingTo("99999.00");
        assertThat(result.getStockQuantity()).isEqualTo(30);
    }

    @Test
    @DisplayName("Should throw exception when updating non-existent product")
    void update_NotFound_ThrowsException() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.update(99L, sampleProduct))
                .isInstanceOf(ProductNotFoundException.class);
    }

    // ───── delete() ─────

    @Test
    @DisplayName("Should delete product when it exists")
    void delete_Success() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));

        productService.delete(1L);

        verify(productRepository).deleteById(1L);
    }

    @Test
    @DisplayName("Should throw exception when deleting non-existent product")
    void delete_NotFound_ThrowsException() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.delete(99L))
                .isInstanceOf(ProductNotFoundException.class);

        verify(productRepository, never()).deleteById(any());
    }

    // ───── reduceStock() ─────

    @Test
    @DisplayName("Should reduce stock correctly when enough stock available")
    void reduceStock_Success() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        productService.reduceStock(1L, 10);

        assertThat(sampleProduct.getStockQuantity()).isEqualTo(40);
        verify(productRepository).save(sampleProduct);
    }

    @Test
    @DisplayName("Should throw InsufficientStockException when stock is too low")
    void reduceStock_InsufficientStock_ThrowsException() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));

        assertThatThrownBy(() -> productService.reduceStock(1L, 100))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("iPhone 15");

        verify(productRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should reduce stock to exactly zero when quantity equals stock")
    void reduceStock_ExactAmount_ReducesToZero() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));
        when(productRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        productService.reduceStock(1L, 50);

        assertThat(sampleProduct.getStockQuantity()).isEqualTo(0);
    }

    // ───── search() ─────

    @Test
    @DisplayName("Should return matching products on name search")
    void searchByName_ReturnsMatches() {
        when(productRepository.findByNameContainingIgnoreCase("iphone"))
                .thenReturn(List.of(sampleProduct));

        List<Product> result = productService.searchByName("iphone");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).contains("iPhone");
    }

    @Test
    @DisplayName("Should return products by category")
    void getByCategory_ReturnsFiltered() {
        when(productRepository.findByCategory("Electronics")).thenReturn(List.of(sampleProduct));

        List<Product> result = productService.getByCategory("Electronics");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getCategory()).isEqualTo("Electronics");
    }
}
