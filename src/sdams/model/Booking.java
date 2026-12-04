/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sdams.model;

/**
 *
 * @author yeeern
 */
public class Booking {

    private String bookingID;
    private String studentID;
    private String classID;
    private String bookingDate;
    private String status;

    public Booking(String bookingID, String studentID, String classID, String bookingDate, String status) {
        this.bookingID = bookingID;
        this.studentID = studentID;
        this.classID = classID;
        this.bookingDate = bookingDate;
        this.status = status;
    }

    public String getBookingID() {
        return bookingID;
    }

    public String getStudentID() {
        return studentID;
    }

    public String getClassID() {
        return classID;
    }

    public String getBookingDate() {
        return bookingDate;
    }

    public String getStatus() {
        return status;
    }

    public void setClassID(String classID) {
        this.classID = classID;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String toFileLine() {
        return bookingID + "|" + studentID + "|" + classID + "|" + bookingDate + "|" + status;
    }

    public static Booking fromFileLine(String line) {
        String[] fields = line.split("\\|");
        return new Booking(fields[0], fields[1], fields[2], fields[3], fields[4]);
    }
}
