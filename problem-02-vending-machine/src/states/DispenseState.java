package states;

public class DispenseState implements IState{
    static final DispenseState INSTANCE = new DispenseState();
    private DispenseState() {}

    @Override
    public void dispense(VendingMachineContext ctx) {

    }
}
