package app;

public class Customer {

    private int id;
    private String name;
    private String level;
    private String phone;
    private double debt;

    public Customer(int id, String name, String level, String phone, double debt) {
        this.id = id;
        this.name = name;
        this.level = level;
        this.phone = phone;
        this.debt = debt;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getLevel() {
        return level;
    }

    public String getPhone() {
        return phone;
    }

    public double getDebt() {
        return debt;
    }
}
