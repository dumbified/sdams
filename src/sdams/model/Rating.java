/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sdams.model;

/**
 *
 * @author yeeern
 */
public class Rating {
    
    private String ratingID;
    private String bookingID;
    private String studentID;
    private String instructorID;
    private int score;
    private String comment;
    private String ratingDate;
    
    public Rating(String ratingID, String bookingID, String studentID, String instructorID, int score, String comment, String ratingDate) {
        this.ratingID = ratingID;
        this.bookingID = bookingID;
        this.studentID = studentID;
        this.instructorID = instructorID;
        this.score = score;
        this.comment = comment;
        this.ratingDate = ratingDate;
    }
    
    public String getRatingID() {
        return ratingID;
    }
    
    public String getBookingID() {
        return bookingID;
    }
    
    public String getStudentID() {
        return studentID;
    }
    
    public String getInstructorID() {
        return instructorID;
    }
    
    public int getScore() {
        return score;
    }
    
    public String getComment() {
        return comment;
    }
    
    public String getRatingDate() {
        return ratingDate;
    }
    
    public String toFileLine() {
        return ratingID + "|" + bookingID + "|" + studentID + "|" + instructorID + "|" + score + "|" + comment + "|" + ratingDate;
    }
    
    public static Rating fromFileLine(String line) {
        String[] fields = line.split("\\|");
        return new Rating(fields[0], fields[1], fields[2], fields[3], Integer.parseInt(fields[4]), fields[5], fields[6]);
    }
}
