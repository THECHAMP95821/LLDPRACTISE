package repositories;

import models.Product;
import models.SlotView;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class Inventory {
    private Map<Long, Product>productMapping = new HashMap<>();
    private Map<Long,Integer>quantityMapping = new HashMap<>();

    public Inventory(Map<Long, Product> productMapping, Map<Long, Integer> quantityMapping) {
        this.productMapping = productMapping;
        this.quantityMapping = quantityMapping;
    }

    public Optional<SlotView> findByID(long productID){
        if(!productMapping.containsKey(productID)) return Optional.empty();
        Product product = productMapping.get(productID);
        int quantity = quantityMapping.get(productID);
        return Optional.of(new SlotView(product,quantity));
    }

}
