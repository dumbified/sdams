package sdams.model;

import javax.swing.*;

/**
 * Parent class of every account. Each role extends this class and decides
 * which menu window it opens after login.
 */
public abstract class User {

    private String userID;
    private String password;
    private String name;

    public User(String userID, String password, String name) {
        this.userID = userID;
        this.password = password;
        this.name = name;
    }

    public String getUserID() {
        return userID;
    }

    public String getPassword() {
        return password;
    }

    public String getName() {
        return name;
    }

    /**
     * Every role must return its own menu window.*/
    public abstract JFrame createMenuFrame();

    /**
     * Creates the right role object from one users.txt line.
     * users.txt line: userID|password|name|gender|email|phone|address|role|status|dateJoined
     */
    public static User createUser(String[] fields) {
        switch (fields[7]) {
            case "ADMIN":
                return new Administrator(fields[0], fields[1], fields[2]);
            case "STUDENT":
                return new Student(fields[0], fields[1], fields[2]);
            // Each teammate adds a case for their own role here, e.g.
            // case "INSTRUCTOR":
            //     return new Instructor(fields[0], fields[1], fields[2]);
            default:
                return null;
        }
    }
}
