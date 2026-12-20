package enums;

public enum Denomination {
    ONE(1),
    TWO(2),
    FIVE(5),
    TEN(10),
    FIFTY(50),
    HUNDRED(100);

    public int getVal() {
        return val;
    }

    private final int val;

    Denomination(int val) {
        this.val = val;
    }

}
