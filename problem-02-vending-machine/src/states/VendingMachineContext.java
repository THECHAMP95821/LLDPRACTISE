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

    //ADD STATE OPERATIONS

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

    public long totalUserCash(){
        long val=0;
        for(Map.Entry<Denomination,Integer>entry: userMoney.entrySet()){
            val+= (long) entry.getKey().getVal() * entry.getValue();
        }
        return val;
    }

    public long totalSelectedProductValue(){
        return (long) selectedProduct.getProduct().price() * selectedProduct.getQuantity();
    }

    public void refundUserMoney(){
        userMoney.clear();
    }

    public void refundUserMoney(Map<Denomination,Integer> money){

    }

}
