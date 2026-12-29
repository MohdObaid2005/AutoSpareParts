package app;

public class Purchase {

    private int id;
    private String date;
    private String branch;
    private String supplier;
    private double total;

    public Purchase(int id, String date, String branch, String supplier, double total) {
        this.id = id;
        this.date = date;
        this.branch = branch;
        this.supplier = supplier;
        this.total = total;
    }

    public int getId() {
        return id;
    }

    public String getDate() {
        return date;
    }

    public String getBranch() {
        return branch;
    }

    public String getSupplier() {
        return supplier;
    }

    public double getTotal() {
        return total;
    }
}
