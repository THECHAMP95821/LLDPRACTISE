package states;

import enums.Denomination;

import java.util.Map;

public class InsertMoneyState implements IState{

    static final InsertMoneyState INSTANCE = new InsertMoneyState();
    private InsertMoneyState() {}

    @Override
    public void cancel() {
        IState.super.cancel();
    }

    @Override
    public void insertMoney(Map<Denomination, Integer> money) {

    }
}
