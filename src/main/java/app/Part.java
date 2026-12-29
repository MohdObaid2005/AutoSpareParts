package app;

public class Part {

    private int id;
    private String number;
    private String name;
    private String manufacturer;
    private String type;
    private double purchasePrice;
    private double sellingPrice;
    private int minimum;

    public Part(int id, String number, String name, String manufacturer, String type, double purchasePrice, double sellingPrice, int minimum) {
        this.id = id;
        this.number = number;
        this.name = name;
        this.manufacturer = manufacturer;
        this.type = type;
        this.purchasePrice = purchasePrice;
        this.sellingPrice = sellingPrice;
        this.minimum = minimum;
    }

    public int getId() {
        return id;
    }

    public String getNumber() {
        return number;
    }

    public String getName() {
        return name;
    }

    public String getManufacturer() {
        return manufacturer;
    }

    public String getType() {
        return type;
    }

    public double getPurchasePrice() {
        return purchasePrice;
    }

    public double getSellingPrice() {
        return sellingPrice;
    }

    public int getMinimum() {
        return minimum;
    }
}
