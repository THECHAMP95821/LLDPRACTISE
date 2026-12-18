package states;

import enums.Denominations;
import models.SelectedProduct;
import repositories.CashRepository;
import repositories.InventoryRepository;

import java.util.HashMap;
import java.util.Map;

public class VendingMachineContext {
    private IVendingMachineState currentState;
    private SelectedProduct selectedProduct;
    private CashRepository cashRepository;
    private InventoryRepository inventoryRepository;

    public VendingMachineContext(IVendingMachineState state,
                          CashRepository cashRepository,
                          InventoryRepository inventoryRepository){
        this.currentState = state;
        this.cashRepository = cashRepository;
        this.inventoryRepository = inventoryRepository;
    }

    public void setState(IVendingMachineState next){
        this.currentState=next;
    }

    public void setSelectedProduct(SelectedProduct selectedProduct) {
        this.selectedProduct = selectedProduct;
    }

    public CashRepository cashRepository() {
        return cashRepository;
    }

    public InventoryRepository inventoryRepository() {
        return inventoryRepository;
    }
}
