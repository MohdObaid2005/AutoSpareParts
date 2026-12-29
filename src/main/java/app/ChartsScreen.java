package app;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class ChartsScreen {

    private DatePicker dpFrom = new DatePicker(LocalDate.now().minusMonths(3));
    private DatePicker dpTo = new DatePicker(LocalDate.now());
    private BarChart<String, Number> branchChart = new BarChart<>(new CategoryAxis(), new NumberAxis());
    private BarChart<String, Number> partsChart = new BarChart<>(new CategoryAxis(), new NumberAxis());
    private LineChart<String, Number> monthChart = new LineChart<>(new CategoryAxis(), new NumberAxis());

    public VBox getView() {
        Button btnShow = new Button("Show");
        btnShow.setOnAction(e -> loadCharts());

        setupChart(branchChart, "Sales and purchases of each branch", "Amount (ILS)");
        setupChart(partsChart, "Top five sold parts", "Quantity");
        setupChart(monthChart, "Sales of each month", "Amount (ILS)");
        branchChart.setLegendVisible(true);

        HBox topCharts = new HBox(10, branchChart, monthChart);
        HBox.setHgrow(branchChart, Priority.ALWAYS);
        HBox.setHgrow(monthChart, Priority.ALWAYS);

        loadCharts();
        VBox box = new VBox(10, new HBox(10, new Label("From"), dpFrom, new Label("To"), dpTo, btnShow),
                topCharts, partsChart);
        box.getStyleClass().add("tab-content-box");
        return box;
    }

    private void setupChart(XYChart<String, Number> chart, String title, String yLabel) {
        chart.setTitle(title);
        chart.getYAxis().setLabel(yLabel);
        chart.setAnimated(false);
        chart.setLegendVisible(false);
        chart.setPrefSize(400, 260);
        chart.setMinHeight(200);
        chart.setStyle("CHART_COLOR_1: #2980b9; CHART_COLOR_2: #e67e22;");
    }

    private void loadCharts() {
        if (dpFrom.getValue() == null || dpTo.getValue() == null) {
            Helper.showError("Choose the dates");
            return;
        }
        String salesSql = "SELECT b.Branch_Name, SUM(d.Quantity * d.Unit_Price * (1 - s.Discount / 100)) "
                + "FROM Branch b "
                + "JOIN Sale s ON b.Branch_ID = s.Branch_ID "
                + "JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID "
                + "WHERE s.Sale_Date BETWEEN ? AND ? "
                + "GROUP BY b.Branch_ID, b.Branch_Name ORDER BY b.Branch_Name";

        String purchasesSql = "SELECT b.Branch_Name, SUM(d.Quantity * d.Unit_Price) "
                + "FROM Branch b "
                + "JOIN Purchase u ON b.Branch_ID = u.Branch_ID "
                + "JOIN Purchase_Details d ON u.Purchase_ID = d.Purchase_ID "
                + "WHERE u.Purchase_Date BETWEEN ? AND ? "
                + "GROUP BY b.Branch_ID, b.Branch_Name ORDER BY b.Branch_Name";

        String monthSql = "SELECT DATE_FORMAT(s.Sale_Date, '%Y-%m') AS Sale_Month, "
                + "SUM(d.Quantity * d.Unit_Price * (1 - s.Discount / 100)) "
                + "FROM Sale s JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID "
                + "WHERE s.Sale_Date BETWEEN ? AND ? "
                + "GROUP BY Sale_Month ORDER BY Sale_Month";

        String partsSql = "SELECT CONCAT(p.Part_Name, ' ', p.Manufacturer), SUM(d.Quantity) AS Total_Sold "
                + "FROM Sale s "
                + "JOIN Sale_Details d ON s.Sale_ID = d.Sale_ID "
                + "JOIN Spare_Part p ON d.Part_ID = p.Part_ID "
                + "WHERE s.Sale_Date BETWEEN ? AND ? "
                + "GROUP BY p.Part_ID, p.Part_Name, p.Manufacturer "
                + "ORDER BY Total_Sold DESC LIMIT 5";

        branchChart.getData().clear();
        monthChart.getData().clear();
        partsChart.getData().clear();
        branchChart.getData().add(loadSeries("Sales", salesSql));
        branchChart.getData().add(loadSeries("Purchases", purchasesSql));
        monthChart.getData().add(loadSeries("Sales", monthSql));
        partsChart.getData().add(loadSeries("Sold", partsSql));
    }

    private XYChart.Series<String, Number> loadSeries(String name, String sql) {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName(name);
        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setString(1, dpFrom.getValue().toString());
            stmt.setString(2, dpTo.getValue().toString());
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                series.getData().add(new XYChart.Data<>(rs.getString(1), rs.getDouble(2)));
            }
        } catch (Exception e) {
            Helper.showError(e.getMessage());
        }
        return series;
    }
}
