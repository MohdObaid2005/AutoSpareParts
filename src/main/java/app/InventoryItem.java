package app;

public class InventoryItem {

    private int partId;
    private String number;
    private String name;
    private int warehouse;
    private int shop;
    private int total;
    private int minimum;

    public InventoryItem(int partId, String number, String name, int warehouse, int shop, int total, int minimum) {
        this.partId = partId;
        this.number = number;
        this.name = name;
        this.warehouse = warehouse;
        this.shop = shop;
        this.total = total;
        this.minimum = minimum;
    }

    public int getPartId() {
        return partId;
    }

    public String getNumber() {
        return number;
    }

    public String getName() {
        return name;
    }

    public int getWarehouse() {
        return warehouse;
    }

    public int getShop() {
        return shop;
    }

    public int getTotal() {
        return total;
    }

    public int getMinimum() {
        return minimum;
    }
}
