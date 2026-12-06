package vn.novamart.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "products")
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    private String slug;
    private String name;
    private String sku;
    private String brand;
    private long price;
    private Long oldPrice;
    private int stockQty;
    private String description;
    private String image;

    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> gallery;

    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> specs;

    private BigDecimal rating;
    private int reviewCount;
    private String badge;
    private boolean active;
    private Instant createdAt;

    protected Product() {}

    public static Product newProduct() {
        var product = new Product();
        product.createdAt = Instant.now();
        product.rating = BigDecimal.ZERO;
        return product;
    }

    public void updateCatalog(Category category, String slug, String name, String sku, String brand, long price,
                              Long oldPrice, int stockQty, String description, String image, List<String> gallery,
                              Map<String, Object> specs, String badge, boolean active) {
        this.category = category;
        this.slug = slug;
        this.name = name;
        this.sku = sku;
        this.brand = brand;
        this.price = price;
        this.oldPrice = oldPrice;
        this.stockQty = stockQty;
        this.description = description;
        this.image = image;
        this.gallery = gallery;
        this.specs = specs;
        this.badge = badge;
        this.active = active;
    }

    public void deactivate() { active = false; }
    public boolean isActive() { return active; }

    public Long getId() { return id; }
    public Category getCategory() { return category; }
    public String getSlug() { return slug; }
    public String getName() { return name; }
    public String getSku() { return sku; }
    public String getBrand() { return brand; }
    public long getPrice() { return price; }
    public Long getOldPrice() { return oldPrice; }
    public int getStockQty() { return stockQty; }
    public String getDescription() { return description; }
    public String getImage() { return image; }
    public List<String> getGallery() { return gallery; }
    public Map<String, Object> getSpecs() { return specs; }
    public BigDecimal getRating() { return rating; }
    public int getReviewCount() { return reviewCount; }
    public String getBadge() { return badge; }
    public Instant getCreatedAt() { return createdAt; }
}
