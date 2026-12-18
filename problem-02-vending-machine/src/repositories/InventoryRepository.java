package repositories;

import models.Product;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class InventoryRepository {
    private Map<Integer, Product> productMapping = new HashMap<>();
    private Map<Integer, Integer> quantityMapping = new HashMap<>();

    public InventoryRepository(Map<Integer, Product> inventory) {
        this.productMapping = inventory;
    }

    public Optional<Product> findById(int productId){
        return Optional.ofNullable(productMapping.get(productId));
    }

    public Optional<Integer> getQuantitiy(int productId){
        return Optional.ofNullable(quantityMapping.get(productId));
    }
}
