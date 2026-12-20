package states;

import enums.Denomination;
import models.SelectedProduct;
import repositories.CashRepository;
import repositories.Inventory;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

public class VendingMachineContext {
    private SelectedProduct selectedProduct;
    private CashRepository cashRepository;
    private Inventory inventory;
    private final ReentrantLock lock = new ReentrantLock();
    private IState currentState = IdleState.INSTANCE;
    private Map<Denomination,Integer> userMoney = new HashMap<>();

    public VendingMachineContext(SelectedProduct selectedProduct, CashRepository cashRepository, Inventory inventory) {
        this.selectedProduct = selectedProduct;
        this.cashRepository = cashRepository;
        this.inventory = inventory;
    }

    public void setSelectedProduct(SelectedProduct selectedProduct) {
        this.selectedProduct = selectedProduct;
    }

    public ReentrantLock lock() {
        return lock;
    }

    public Inventory inventory() {
        return inventory;
    }

    public CashRepository cashRepo() {
        return cashRepository;
    }

    public void setCurrentState(IState currentState) {
        this.currentState = currentState;
    }

    public void addUserMoney(Map<Denomination,Integer> money){
        money.forEach((denom,count)-> userMoney.merge(denom, count, Integer::sum));
    }

}
