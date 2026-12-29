package app;

public class InvoiceItem {

    private int partId;
    private String name;
    private int quantity;
    private double price;

    public InvoiceItem(int partId, String name, int quantity, double price) {
        this.partId = partId;
        this.name = name;
        this.quantity = quantity;
        this.price = price;
    }

    public int getPartId() {
        return partId;
    }

    public String getName() {
        return name;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getPrice() {
        return price;
    }

    public double getTotal() {
        return quantity * price;
    }
}
