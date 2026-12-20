package states;

import enums.Denomination;

import java.util.Map;

public class InsertMoneyState implements IState{

    static final InsertMoneyState INSTANCE = new InsertMoneyState();
    private InsertMoneyState() {}

    @Override
    public void cancel(VendingMachineContext ctx) {
        ctx.setSelectedProduct(null);
        ctx.refundUserMoney();
        ctx.setCurrentState(IdleState.INSTANCE);
    }

    @Override
    public void insertMoney(VendingMachineContext ctx, Map<Denomination, Integer> money) {
        ctx.addUserMoney(money);
        if(ctx.totalUserCash()>=ctx.totalSelectedProductValue()){
            ctx.setCurrentState(DispenseState.INSTANCE);
        }
    }
}
