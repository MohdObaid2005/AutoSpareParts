package app;

public class Sale {

    private int id;
    private String date;
    private String branch;
    private String customer;
    private String employee;
    private String paymentType;
    private double discount;
    private double total;

    public Sale(int id, String date, String branch, String customer, String employee, String paymentType, double discount, double total) {
        this.id = id;
        this.date = date;
        this.branch = branch;
        this.customer = customer;
        this.employee = employee;
        this.paymentType = paymentType;
        this.discount = discount;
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

    public String getCustomer() {
        return customer;
    }

    public String getEmployee() {
        return employee;
    }

    public String getPaymentType() {
        return paymentType;
    }

    public double getDiscount() {
        return discount;
    }

    public double getTotal() {
        return total;
    }
}
