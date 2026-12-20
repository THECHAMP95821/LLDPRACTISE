package repositories;

import models.Product;
import models.SlotView;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class Inventory {
    public Inventory(Map<Long, SlotView> inventory) {
        this.inventory = inventory;
    }

    private Map<Long, SlotView>inventory = new HashMap<>();

    public Optional<SlotView> findByID(long productID){
        return Optional.ofNullable(inventory.get(productID));
    }

}
