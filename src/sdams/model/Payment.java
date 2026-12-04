/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sdams.model;

/**
 *
 * @author yeeern
 */
public class Payment {
    
    private String paymentID;
    private String bookingID;
    private String studentID;
    private double amount;
    private String paymentDate;
    private String method;
    
    public Payment(String paymentID, String bookingID, String studentID, double amount, String paymentDate, String method) {
        this.paymentID = paymentID;
        this.bookingID = bookingID;
        this.studentID = studentID;
        this.amount = amount;
        this.paymentDate = paymentDate;
        this.method = method;
    }
    
    public String getPaymentID() {
        return paymentID;
    }
    
    public String getBookingID() {
        return bookingID;
    }
    
    public String getStudentID() {
        return studentID;
    }
    
    public double getAmount() {
        return amount;
    }
    
    public String getPaymentDate() {
        return paymentDate;
    }
    
    public String getMethod() {
        return method;
    }
    
    public String toFileLine() {
        return paymentID + "|" + bookingID + "|" + studentID + "|" + String.format("%.2f", amount) + "|" + paymentDate + "|" + method;
    }
    
    public static Payment fromFileLine(String line) {
        String[] fields = line.split("\\|");
        return new Payment(fields[0], fields[1], fields[2], Double.parseDouble(fields[3]), fields[4], fields[5]);
    }
}
