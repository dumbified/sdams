/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sdams.model;

/**
 *
 * @author yeeern
 */
import javax.swing.*;
import sdams.gui.student.*;

/**
 * A student account. Opens the Student menu after login.
 */
public class Student extends User {

    public Student(String userID, String password, String name) {
        super(userID, password, name);
    }

    @Override
    public JFrame createMenuFrame() {
        return new StudentFrame(this);
    }
}