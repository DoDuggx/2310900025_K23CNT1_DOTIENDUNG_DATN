package vn.novamart.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "categories")
public class Category {
    @Id
    private String id;
    private String name;
    private String image;
    private int sortOrder;

    protected Category() {}

    public String getId() {
        return id;
    }
}
