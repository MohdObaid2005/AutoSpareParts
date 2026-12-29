package app;

public class Employee {

    private int id;
    private String name;
    private String phone;
    private String branch;
    private String role;
    private String username;

    public Employee(int id, String name, String phone, String branch, String role, String username) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.branch = branch;
        this.role = role;
        this.username = username;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    public String getBranch() {
        return branch;
    }

    public String getRole() {
        return role;
    }

    public String getUsername() {
        return username;
    }
}
