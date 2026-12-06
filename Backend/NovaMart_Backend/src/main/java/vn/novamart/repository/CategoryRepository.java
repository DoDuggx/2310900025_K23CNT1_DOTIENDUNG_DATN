package vn.novamart.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.novamart.dto.CategoryResponse;
import vn.novamart.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, String> {
    @Query("""
            select new vn.novamart.dto.CategoryResponse(c.id, c.name, c.image, count(p.id))
            from Category c left join Product p on p.category = c and p.active = true
            group by c.id, c.name, c.image, c.sortOrder
            order by c.sortOrder, c.id
            """)
    List<CategoryResponse> findCatalogCategories();
}
