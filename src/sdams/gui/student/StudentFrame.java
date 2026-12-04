package sdams.gui.student;

import java.time.*;
import java.util.*;
import javax.swing.*;
import javax.swing.table.*;
import sdams.*;
import sdams.model.*;
import sdams.util.*;


public class StudentFrame extends javax.swing.JFrame {

    private Student student;

    public StudentFrame(Student student) {
        initComponents();
        this.student = student;
        lblWelcome.setText("Welcome, " + student.getName());
        loadClasses();
        loadBookings();
        loadPayBookings();
        loadPayments();
        loadRateClasses();
        loadRatings();
        setLocationRelativeTo(null); // open in the centre of the screen
    }

    private void loadClasses() {
        DefaultTableModel model = (DefaultTableModel) tblClasses.getModel();
        model.setRowCount(0);
        String keyword = txtSearch.getText().trim().toLowerCase();
        String discipline = cboxDiscipline.getSelectedItem().toString();
        for (String line : FileHandler.readLines("classes.txt")) {
            String[] fields = line.split("\\|");
            boolean matchesKeyword = fields[0].toLowerCase().contains(keyword) || fields[3].toLowerCase().contains(keyword);
            boolean matchesDiscipline = discipline.equals("All") || fields[2].equals(discipline);
            boolean upcoming = !LocalDate.parse(fields[4]).isBefore(LocalDate.now());
            if (fields[10].equals("AVAILABLE") && upcoming && !hasBooked(fields[0]) && matchesKeyword && matchesDiscipline) {
                int slotsLeft = Integer.parseInt(fields[8]) - countBookings(fields[0]);
                model.addRow(new Object[]{fields[0], fields[2], fields[3], fields[4], fields[5] + " - " + fields[6], getUserName(fields[1]), slotsLeft, fields[9]});
            }
        }
    }

    private void loadBookings() {
        DefaultTableModel model = (DefaultTableModel) tblBookings.getModel();
        model.setRowCount(0);
        for (String line : FileHandler.readLines("bookings.txt")) {
            Booking booking = Booking.fromFileLine(line);
            if (booking.getStudentID().equals(student.getUserID())) {
                String[] fields = findClass(booking.getClassID());
                if (fields != null) {
                    model.addRow(new Object[]{booking.getBookingID(), fields[3], fields[4], fields[5] + " - " + fields[6], booking.getStatus()});
                }
            }
        }
    }

    private void loadPayBookings() {
        cboxPayBooking.removeAllItems();
        cboxPayBooking.addItem("Select a booking");
        for (String line : FileHandler.readLines("bookings.txt")) {
            Booking booking = Booking.fromFileLine(line);
            if (booking.getStudentID().equals(student.getUserID()) && booking.getStatus().equals("PENDING_PAYMENT")) {
                String[] fields = findClass(booking.getClassID());
                if (fields != null && !LocalDate.parse(fields[4]).isBefore(LocalDate.now())) {
                    cboxPayBooking.addItem(booking.getBookingID() + " - " + fields[3] + " (" + fields[4] + ")");
                }
            }
        }
    }

    private void loadPayments() {
        DefaultTableModel model = (DefaultTableModel) tblPayments.getModel();
        model.setRowCount(0);
        String keyword = txtPaymentSearch.getText().trim().toLowerCase();
        String method = cboxMethodFilter.getSelectedItem().toString();
        for (String line : FileHandler.readLines("payments.txt")) {
            Payment payment = Payment.fromFileLine(line);
            if (payment.getStudentID().equals(student.getUserID())) {
                String className = findClass(findBooking(payment.getBookingID()).getClassID())[3];
                boolean matchesKeyword = payment.getPaymentID().toLowerCase().contains(keyword) || payment.getBookingID().toLowerCase().contains(keyword) || className.toLowerCase().contains(keyword);
                boolean matchesMethod = method.equals("All") || payment.getMethod().equals(method);
                if (matchesKeyword && matchesMethod) {
                    model.addRow(new Object[]{payment.getPaymentID(), payment.getBookingID(), className, String.format("%.2f", payment.getAmount()), payment.getMethod(), payment.getPaymentDate()});
                }
            }
        }
    }

    private void loadRateClasses() {
        cboxRateClass.removeAllItems();
        cboxRateClass.addItem("Select a class");
        for (String line : FileHandler.readLines("bookings.txt")) {
            Booking booking = Booking.fromFileLine(line);
            if (booking.getStudentID().equals(student.getUserID()) && hasAttended(booking.getBookingID()) && !hasRated(booking.getBookingID())) {
                String[] fields = findClass(booking.getClassID());
                if (fields != null) {
                    cboxRateClass.addItem(booking.getBookingID() + " - " + fields[3] + " (" + getUserName(fields[1]) + ")");
                }
            }
        }
    }

    private void loadRatings() {
        DefaultTableModel model = (DefaultTableModel) tblRatings.getModel();
        model.setRowCount(0);
        String keyword = txtRatingSearch.getText().trim().toLowerCase();
        String score = cboxScoreFilter.getSelectedItem().toString();
        for (String line : FileHandler.readLines("ratings.txt")) {
            Rating rating = Rating.fromFileLine(line);
            if (rating.getStudentID().equals(student.getUserID())) {
                String className = findClass(findBooking(rating.getBookingID()).getClassID())[3];
                String instructorName = getUserName(rating.getInstructorID());
                boolean matchesKeyword = rating.getRatingID().toLowerCase().contains(keyword) || className.toLowerCase().contains(keyword) || instructorName.toLowerCase().contains(keyword);
                boolean matchesScore = score.equals("All") || rating.getScore() == Integer.parseInt(score);
                if (matchesKeyword && matchesScore) {
                    model.addRow(new Object[]{rating.getRatingID(), className, instructorName, rating.getScore(), rating.getComment(), String.format("%.1f", averageScore(rating.getInstructorID()))});
                }
            }
        }
    }

    private boolean hasBooked(String classID) {
        for (String line : FileHandler.readLines("bookings.txt")) {
            Booking booking = Booking.fromFileLine(line);
            if (booking.getStudentID().equals(student.getUserID()) && booking.getClassID().equals(classID) && !booking.getStatus().equals("CANCELLED")) {
                return true;
            }
        }
        return false;
    }

    private boolean hasClash(String classID, String ignoreBookingID) {
        String[] newClass = findClass(classID);
        LocalTime start = LocalTime.parse(newClass[5]);
        LocalTime end = LocalTime.parse(newClass[6]);
        for (String line : FileHandler.readLines("bookings.txt")) {
            Booking booking = Booking.fromFileLine(line);
            if (booking.getStudentID().equals(student.getUserID()) && !booking.getStatus().equals("CANCELLED") && !booking.getBookingID().equals(ignoreBookingID)) {
                String[] bookedClass = findClass(booking.getClassID());
                if (bookedClass != null && bookedClass[4].equals(newClass[4]) && start.isBefore(LocalTime.parse(bookedClass[6])) && LocalTime.parse(bookedClass[5]).isBefore(end)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean hasAttended(String bookingID) {
        for (String line : FileHandler.readLines("attendance.txt")) {
            String[] fields = line.split("\\|");
            if (fields[1].equals(bookingID) && (fields[4].equals("PRESENT") || fields[4].equals("LATE"))) {
                return true;
            }
        }
        return false;
    }

    private boolean hasRated(String bookingID) {
        for (String line : FileHandler.readLines("ratings.txt")) {
            if (Rating.fromFileLine(line).getBookingID().equals(bookingID)) {
                return true;
            }
        }
        return false;
    }

    private double averageScore(String instructorID) {
        int total = 0;
        int count = 0;
        for (String line : FileHandler.readLines("ratings.txt")) {
            Rating rating = Rating.fromFileLine(line);
            if (rating.getInstructorID().equals(instructorID)) {
                total += rating.getScore();
                count++;
            }
        }
        return (double) total / count;
    }

    private Booking findBooking(String bookingID) {
        for (String line : FileHandler.readLines("bookings.txt")) {
            Booking booking = Booking.fromFileLine(line);
            if (booking.getBookingID().equals(bookingID)) {
                return booking;
            }
        }
        return null;
    }

    private String[] findClass(String classID) {
        for (String line : FileHandler.readLines("classes.txt")) {
            String[] fields = line.split("\\|");
            if (fields[0].equals(classID)) {
                return fields;
            }
        }
        return null;
    }

    private int countBookings(String classID) {
        int count = 0;
        for (String line : FileHandler.readLines("bookings.txt")) {
            Booking booking = Booking.fromFileLine(line);
            if (booking.getClassID().equals(classID) && !booking.getStatus().equals("CANCELLED")) {
                count++;
            }
        }
        return count;
    }

    private String getUserName(String userID) {
        for (String line : FileHandler.readLines("users.txt")) {
            String[] fields = line.split("\\|");
            if (fields[0].equals(userID)) {
                return fields[2];
            }
        }
        return userID;
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblWelcome = new javax.swing.JLabel();
        btnLogout = new javax.swing.JButton();
        tabMenu = new javax.swing.JTabbedPane();
        pnlBookClasses = new javax.swing.JPanel();
        lblSearch = new javax.swing.JLabel();
        txtSearch = new javax.swing.JTextField() {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty()) {
                    g.setColor(java.awt.Color.GRAY);
                    g.setFont(getFont());
                    g.drawString("Class name or ID", getInsets().left, g.getFontMetrics().getMaxAscent() + getInsets().top);
                }
            }
        };
        lblDiscipline = new javax.swing.JLabel();
        cboxDiscipline = new javax.swing.JComboBox<>();
        btnSearch = new javax.swing.JButton();
        btnResetSearch = new javax.swing.JButton();
        lblAvailable = new javax.swing.JLabel();
        scrClasses = new javax.swing.JScrollPane();
        tblClasses = new javax.swing.JTable();
        btnBook = new javax.swing.JButton();
        lblMyBookings = new javax.swing.JLabel();
        scrBookings = new javax.swing.JScrollPane();
        tblBookings = new javax.swing.JTable();
        btnReschedule = new javax.swing.JButton();
        btnCancelBooking = new javax.swing.JButton();
        btnClearBooking = new javax.swing.JButton();
        pnlPayment = new javax.swing.JPanel();
        lblMakePayment = new javax.swing.JLabel();
        lblPayBooking = new javax.swing.JLabel();
        cboxPayBooking = new javax.swing.JComboBox<>();
        lblAmount = new javax.swing.JLabel();
        txtAmount = new javax.swing.JTextField();
        lblMethod = new javax.swing.JLabel();
        cboxMethod = new javax.swing.JComboBox<>();
        btnPay = new javax.swing.JButton();
        btnClearPayment = new javax.swing.JButton();
        lblPaymentHistory = new javax.swing.JLabel();
        lblPaymentSearch = new javax.swing.JLabel();
        txtPaymentSearch = new javax.swing.JTextField();
        lblMethodFilter = new javax.swing.JLabel();
        cboxMethodFilter = new javax.swing.JComboBox<>();
        btnPaymentSearch = new javax.swing.JButton();
        btnResetPayment = new javax.swing.JButton();
        scrPayments = new javax.swing.JScrollPane();
        tblPayments = new javax.swing.JTable();
        pnlRating = new javax.swing.JPanel();
        lblRateInstructor = new javax.swing.JLabel();
        lblRateClass = new javax.swing.JLabel();
        cboxRateClass = new javax.swing.JComboBox<>();
        lblScore = new javax.swing.JLabel();
        cboxScore = new javax.swing.JComboBox<>();
        lblComment = new javax.swing.JLabel();
        txtComment = new javax.swing.JTextField();
        btnSubmitRating = new javax.swing.JButton();
        btnClearRating = new javax.swing.JButton();
        lblMyRatings = new javax.swing.JLabel();
        lblRatingSearch = new javax.swing.JLabel();
        txtRatingSearch = new javax.swing.JTextField();
        lblScoreFilter = new javax.swing.JLabel();
        cboxScoreFilter = new javax.swing.JComboBox<>();
        btnRatingSearch = new javax.swing.JButton();
        btnResetRating = new javax.swing.JButton();
        scrRatings = new javax.swing.JScrollPane();
        tblRatings = new javax.swing.JTable();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("SDAMS");

        lblWelcome.setFont(new java.awt.Font("SansSerif", 1, 20)); // NOI18N
        lblWelcome.setText("Welcome (placeholder)");

        btnLogout.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        btnLogout.setText("Logout");
        btnLogout.addActionListener(this::btnLogoutActionPerformed);

        tabMenu.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N

        lblSearch.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblSearch.setText("Search");

        txtSearch.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        txtSearch.addActionListener(this::txtSearchActionPerformed);

        lblDiscipline.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblDiscipline.setText("Discipline");

        cboxDiscipline.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cboxDiscipline.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "All", "KARATE", "JUDO", "MUAY_THAI" }));
        cboxDiscipline.addActionListener(this::cboxDisciplineActionPerformed);

        btnSearch.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        btnSearch.setText("Search");
        btnSearch.addActionListener(this::btnSearchActionPerformed);

        btnResetSearch.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        btnResetSearch.setText("Reset");
        btnResetSearch.addActionListener(this::btnResetSearchActionPerformed);

        lblAvailable.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        lblAvailable.setText("Available classes");

        tblClasses.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        tblClasses.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Class ID", "Discipline", "Class Name", "Date", "Time", "Instructor", "Slots Left", "Fee"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblClasses.setRowHeight(24);
        tblClasses.getTableHeader().setFont(new java.awt.Font("SansSerif", 1, 14));
        tblClasses.getTableHeader().setReorderingAllowed(false);
        scrClasses.setViewportView(tblClasses);

        btnBook.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        btnBook.setText("Book");
        btnBook.addActionListener(this::btnBookActionPerformed);

        lblMyBookings.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        lblMyBookings.setText("My bookings");

        tblBookings.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        tblBookings.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Booking ID", "Class", "Date", "Time", "Status"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblBookings.setRowHeight(24);
        tblBookings.getTableHeader().setFont(new java.awt.Font("SansSerif", 1, 14));
        tblBookings.getTableHeader().setReorderingAllowed(false);
        scrBookings.setViewportView(tblBookings);

        btnReschedule.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        btnReschedule.setText("Reschedule");
        btnReschedule.addActionListener(this::btnRescheduleActionPerformed);

        btnCancelBooking.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        btnCancelBooking.setText("Cancel Booking");
        btnCancelBooking.addActionListener(this::btnCancelBookingActionPerformed);

        btnClearBooking.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        btnClearBooking.setText("Clear");
        btnClearBooking.addActionListener(this::btnClearBookingActionPerformed);

        javax.swing.GroupLayout pnlBookClassesLayout = new javax.swing.GroupLayout(pnlBookClasses);
        pnlBookClasses.setLayout(pnlBookClassesLayout);
        pnlBookClassesLayout.setHorizontalGroup(
            pnlBookClassesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBookClassesLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlBookClassesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlBookClassesLayout.createSequentialGroup()
                        .addComponent(lblSearch)
                        .addGap(10, 10, 10)
                        .addComponent(txtSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 250, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(20, 20, 20)
                        .addComponent(lblDiscipline)
                        .addGap(10, 10, 10)
                        .addComponent(cboxDiscipline, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(20, 20, 20)
                        .addComponent(btnSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(10, 10, 10)
                        .addComponent(btnResetSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(lblAvailable)
                    .addComponent(scrClasses, javax.swing.GroupLayout.DEFAULT_SIZE, 920, Short.MAX_VALUE)
                    .addComponent(btnBook, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblMyBookings)
                    .addComponent(scrBookings, javax.swing.GroupLayout.DEFAULT_SIZE, 920, Short.MAX_VALUE)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, pnlBookClassesLayout.createSequentialGroup()
                        .addComponent(btnReschedule, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(10, 10, 10)
                        .addComponent(btnCancelBooking, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(10, 10, 10)
                        .addComponent(btnClearBooking, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGap(20, 20, 20))
        );
        pnlBookClassesLayout.setVerticalGroup(
            pnlBookClassesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBookClassesLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlBookClassesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblSearch)
                    .addComponent(txtSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblDiscipline)
                    .addComponent(cboxDiscipline, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnResetSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(20, 20, 20)
                .addComponent(lblAvailable)
                .addGap(8, 8, 8)
                .addComponent(scrClasses, javax.swing.GroupLayout.DEFAULT_SIZE, 176, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addComponent(btnBook, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(20, 20, 20)
                .addComponent(lblMyBookings)
                .addGap(8, 8, 8)
                .addComponent(scrBookings, javax.swing.GroupLayout.DEFAULT_SIZE, 176, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addGroup(pnlBookClassesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnReschedule, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnCancelBooking, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnClearBooking, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(20, 20, 20))
        );

        tabMenu.addTab("Book Classes", pnlBookClasses);

        lblMakePayment.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        lblMakePayment.setText("Make payment");

        lblPayBooking.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblPayBooking.setText("Booking");

        cboxPayBooking.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cboxPayBooking.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Select a booking" }));
        cboxPayBooking.addActionListener(this::cboxPayBookingActionPerformed);

        lblAmount.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblAmount.setText("Amount");

        txtAmount.setEditable(false);
        txtAmount.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N

        lblMethod.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblMethod.setText("Method");

        cboxMethod.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cboxMethod.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "CASH", "CARD", "E_WALLET" }));

        btnPay.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        btnPay.setText("Pay");
        btnPay.addActionListener(this::btnPayActionPerformed);

        btnClearPayment.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        btnClearPayment.setText("Clear");
        btnClearPayment.addActionListener(this::btnClearPaymentActionPerformed);

        lblPaymentHistory.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        lblPaymentHistory.setText("Payment history");

        lblPaymentSearch.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblPaymentSearch.setText("Search");

        txtPaymentSearch.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N

        lblMethodFilter.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblMethodFilter.setText("Method");

        cboxMethodFilter.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cboxMethodFilter.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "All", "CASH", "CARD", "E_WALLET" }));
        cboxMethodFilter.addActionListener(this::cboxMethodFilterActionPerformed);

        btnPaymentSearch.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        btnPaymentSearch.setText("Search");
        btnPaymentSearch.addActionListener(this::btnPaymentSearchActionPerformed);

        btnResetPayment.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        btnResetPayment.setText("Reset");
        btnResetPayment.addActionListener(this::btnResetPaymentActionPerformed);

        tblPayments.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        tblPayments.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Payment ID", "Booking ID", "Class", "Amount", "Method", "Date"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblPayments.setRowHeight(24);
        tblPayments.getTableHeader().setFont(new java.awt.Font("SansSerif", 1, 14));
        tblPayments.getTableHeader().setReorderingAllowed(false);
        scrPayments.setViewportView(tblPayments);

        javax.swing.GroupLayout pnlPaymentLayout = new javax.swing.GroupLayout(pnlPayment);
        pnlPayment.setLayout(pnlPaymentLayout);
        pnlPaymentLayout.setHorizontalGroup(
            pnlPaymentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlPaymentLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlPaymentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblMakePayment)
                    .addGroup(pnlPaymentLayout.createSequentialGroup()
                        .addGroup(pnlPaymentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblPayBooking)
                            .addComponent(lblAmount)
                            .addComponent(lblMethod))
                        .addGap(20, 20, 20)
                        .addGroup(pnlPaymentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(cboxPayBooking, javax.swing.GroupLayout.PREFERRED_SIZE, 420, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(txtAmount, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(cboxMethod, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGroup(pnlPaymentLayout.createSequentialGroup()
                                .addComponent(btnPay, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(10, 10, 10)
                                .addComponent(btnClearPayment, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE))))
                    .addComponent(lblPaymentHistory)
                    .addGroup(pnlPaymentLayout.createSequentialGroup()
                        .addComponent(lblPaymentSearch)
                        .addGap(10, 10, 10)
                        .addComponent(txtPaymentSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 250, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(20, 20, 20)
                        .addComponent(lblMethodFilter)
                        .addGap(10, 10, 10)
                        .addComponent(cboxMethodFilter, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(20, 20, 20)
                        .addComponent(btnPaymentSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(10, 10, 10)
                        .addComponent(btnResetPayment, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(scrPayments, javax.swing.GroupLayout.DEFAULT_SIZE, 920, Short.MAX_VALUE))
                .addGap(20, 20, 20))
        );
        pnlPaymentLayout.setVerticalGroup(
            pnlPaymentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlPaymentLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(lblMakePayment)
                .addGap(10, 10, 10)
                .addGroup(pnlPaymentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblPayBooking)
                    .addComponent(cboxPayBooking, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlPaymentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblAmount)
                    .addComponent(txtAmount, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlPaymentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblMethod)
                    .addComponent(cboxMethod, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(15, 15, 15)
                .addGroup(pnlPaymentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnPay, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnClearPayment, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(25, 25, 25)
                .addComponent(lblPaymentHistory)
                .addGap(10, 10, 10)
                .addGroup(pnlPaymentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblPaymentSearch)
                    .addComponent(txtPaymentSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblMethodFilter)
                    .addComponent(cboxMethodFilter, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnPaymentSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnResetPayment, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addComponent(scrPayments, javax.swing.GroupLayout.DEFAULT_SIZE, 270, Short.MAX_VALUE)
                .addGap(20, 20, 20))
        );

        tabMenu.addTab("Manage Payment", pnlPayment);

        lblRateInstructor.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        lblRateInstructor.setText("Rate an instructor");

        lblRateClass.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblRateClass.setText("Class attended");

        cboxRateClass.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cboxRateClass.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Select a class" }));

        lblScore.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblScore.setText("Score");

        cboxScore.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cboxScore.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "5", "4", "3", "2", "1" }));

        lblComment.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblComment.setText("Comment");

        txtComment.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N

        btnSubmitRating.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        btnSubmitRating.setText("Submit");
        btnSubmitRating.addActionListener(this::btnSubmitRatingActionPerformed);

        btnClearRating.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        btnClearRating.setText("Clear");
        btnClearRating.addActionListener(this::btnClearRatingActionPerformed);

        lblMyRatings.setFont(new java.awt.Font("SansSerif", 1, 14)); // NOI18N
        lblMyRatings.setText("My ratings");

        lblRatingSearch.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblRatingSearch.setText("Search");

        txtRatingSearch.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N

        lblScoreFilter.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        lblScoreFilter.setText("Score");

        cboxScoreFilter.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        cboxScoreFilter.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "All", "5", "4", "3", "2", "1" }));
        cboxScoreFilter.addActionListener(this::cboxScoreFilterActionPerformed);

        btnRatingSearch.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        btnRatingSearch.setText("Search");
        btnRatingSearch.addActionListener(this::btnRatingSearchActionPerformed);

        btnResetRating.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        btnResetRating.setText("Reset");
        btnResetRating.addActionListener(this::btnResetRatingActionPerformed);

        tblRatings.setFont(new java.awt.Font("SansSerif", 0, 14)); // NOI18N
        tblRatings.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Rating ID", "Class", "Instructor", "Score", "Comment", "Overall"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblRatings.setRowHeight(24);
        tblRatings.getTableHeader().setFont(new java.awt.Font("SansSerif", 1, 14));
        tblRatings.getTableHeader().setReorderingAllowed(false);
        tblRatings.getColumnModel().getColumn(1).setPreferredWidth(150);
        tblRatings.getColumnModel().getColumn(3).setPreferredWidth(50);
        tblRatings.getColumnModel().getColumn(4).setPreferredWidth(250);
        tblRatings.getColumnModel().getColumn(5).setPreferredWidth(50);
        scrRatings.setViewportView(tblRatings);

        javax.swing.GroupLayout pnlRatingLayout = new javax.swing.GroupLayout(pnlRating);
        pnlRating.setLayout(pnlRatingLayout);
        pnlRatingLayout.setHorizontalGroup(
            pnlRatingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlRatingLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlRatingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblRateInstructor)
                    .addGroup(pnlRatingLayout.createSequentialGroup()
                        .addGroup(pnlRatingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblRateClass)
                            .addComponent(lblScore)
                            .addComponent(lblComment))
                        .addGap(20, 20, 20)
                        .addGroup(pnlRatingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(cboxRateClass, javax.swing.GroupLayout.PREFERRED_SIZE, 420, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(cboxScore, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(txtComment, javax.swing.GroupLayout.PREFERRED_SIZE, 420, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGroup(pnlRatingLayout.createSequentialGroup()
                                .addComponent(btnSubmitRating, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(10, 10, 10)
                                .addComponent(btnClearRating, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE))))
                    .addComponent(lblMyRatings)
                    .addGroup(pnlRatingLayout.createSequentialGroup()
                        .addComponent(lblRatingSearch)
                        .addGap(10, 10, 10)
                        .addComponent(txtRatingSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 250, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(20, 20, 20)
                        .addComponent(lblScoreFilter)
                        .addGap(10, 10, 10)
                        .addComponent(cboxScoreFilter, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(20, 20, 20)
                        .addComponent(btnRatingSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(10, 10, 10)
                        .addComponent(btnResetRating, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(scrRatings, javax.swing.GroupLayout.DEFAULT_SIZE, 920, Short.MAX_VALUE))
                .addGap(20, 20, 20))
        );
        pnlRatingLayout.setVerticalGroup(
            pnlRatingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlRatingLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(lblRateInstructor)
                .addGap(10, 10, 10)
                .addGroup(pnlRatingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblRateClass)
                    .addComponent(cboxRateClass, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlRatingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblScore)
                    .addComponent(cboxScore, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlRatingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblComment)
                    .addComponent(txtComment, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(15, 15, 15)
                .addGroup(pnlRatingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnSubmitRating, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnClearRating, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(25, 25, 25)
                .addComponent(lblMyRatings)
                .addGap(10, 10, 10)
                .addGroup(pnlRatingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblRatingSearch)
                    .addComponent(txtRatingSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblScoreFilter)
                    .addComponent(cboxScoreFilter, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnRatingSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnResetRating, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addComponent(scrRatings, javax.swing.GroupLayout.DEFAULT_SIZE, 270, Short.MAX_VALUE)
                .addGap(20, 20, 20))
        );

        tabMenu.addTab("Instructor Rating", pnlRating);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblWelcome)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnLogout, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(tabMenu))
                .addGap(20, 20, 20))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblWelcome)
                    .addComponent(btnLogout, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(15, 15, 15)
                .addComponent(tabMenu)
                .addGap(20, 20, 20))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void txtSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_txtSearchActionPerformed
        loadClasses();
    }//GEN-LAST:event_txtSearchActionPerformed

    private void btnSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchActionPerformed
        loadClasses();
    }//GEN-LAST:event_btnSearchActionPerformed

    private void btnBookActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnBookActionPerformed
        int row = tblClasses.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select a class to book.");
            return;
        }

        String classID = tblClasses.getValueAt(row, 0).toString();
        int slotsLeft = (int) tblClasses.getValueAt(row, 6);
        if (slotsLeft <= 0) {
            JOptionPane.showMessageDialog(this, "This class is full.");
            return;
        }
        if (hasClash(classID, "")) {
            JOptionPane.showMessageDialog(this, "This class clashes with another class you have booked.");
            return;
        }

        Booking booking = new Booking(IDGenerator.nextID("bookings.txt", "BKG"), student.getUserID(), classID, LocalDate.now().toString(), "PENDING_PAYMENT");
        FileHandler.appendLine("bookings.txt", booking.toFileLine());
        loadClasses();
        loadBookings();
        loadPayBookings();
        JOptionPane.showMessageDialog(this, "Booking " + booking.getBookingID() + " created. Please pay in the Manage Payment tab.");
    }//GEN-LAST:event_btnBookActionPerformed

    private void btnCancelBookingActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelBookingActionPerformed
        int row = tblBookings.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Please select a booking you wish to cancel.");
            return;
        }
        
        String bookingID = tblBookings.getValueAt(row, 0).toString();
        String status = tblBookings.getValueAt(row, 4).toString();
        if (!status.equals("PENDING_PAYMENT")) {
            JOptionPane.showMessageDialog(this, "Only unpaid bookings can be cancelled.");
            return;
        }

        int answer = JOptionPane.showConfirmDialog(this, "Cancel booking " + bookingID + "?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }

        ArrayList<String> lines = FileHandler.readLines("bookings.txt");
        for (int i = 0; i < lines.size(); i++) {
            Booking booking = Booking.fromFileLine(lines.get(i));
            if (booking.getBookingID().equals(bookingID)) {
                booking.setStatus("CANCELLED");
                lines.set(i, booking.toFileLine());
            }
        }
        FileHandler.writeLines("bookings.txt", lines);

        loadClasses();
        loadBookings();
        loadPayBookings();
        JOptionPane.showMessageDialog(this, "Booking " + bookingID + " has been cancelled.");
    }//GEN-LAST:event_btnCancelBookingActionPerformed

    private void btnRescheduleActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRescheduleActionPerformed
        int bookingRow = tblBookings.getSelectedRow();
        int classRow = tblClasses.getSelectedRow();
        if (bookingRow == -1 || classRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a booking and the new class.");
            return;
        }

        String bookingID = tblBookings.getValueAt(bookingRow, 0).toString();
        String status = tblBookings.getValueAt(bookingRow, 4).toString();
        String newClassID = tblClasses.getValueAt(classRow, 0).toString();
        String newDiscipline = tblClasses.getValueAt(classRow, 1).toString();
        String newFee = tblClasses.getValueAt(classRow, 7).toString();
        int slotsLeft = (int) tblClasses.getValueAt(classRow, 6);

        if (status.equals("CANCELLED")) {
            JOptionPane.showMessageDialog(this, "A cancelled booking cannot be rescheduled.");
            return;
        }
        if (slotsLeft <= 0) {
            JOptionPane.showMessageDialog(this, "The new class is full.");
            return;
        }

        String[] oldClass = findClass(findBooking(bookingID).getClassID());
        if (LocalDate.parse(oldClass[4]).isBefore(LocalDate.now())) {
            JOptionPane.showMessageDialog(this, "This class has already taken place.");
            return;
        }
        if (!oldClass[2].equals(newDiscipline)) {
            JOptionPane.showMessageDialog(this, "You can only reschedule to a class of the same discipline.");
            return;
        }
        if (!oldClass[9].equals(newFee)) {
            JOptionPane.showMessageDialog(this, "You can only reschedule to a class with the same fee.");
            return;
        }
        if (hasClash(newClassID, bookingID)) {
            JOptionPane.showMessageDialog(this, "The new class clashes with another class you have booked.");
            return;
        }

        int answer = JOptionPane.showConfirmDialog(this, "Move booking " + bookingID + " to " + newClassID + "?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }

        ArrayList<String> lines = FileHandler.readLines("bookings.txt");
        for (int i = 0; i < lines.size(); i++) {
            Booking booking = Booking.fromFileLine(lines.get(i));
            if (booking.getBookingID().equals(bookingID)) {
                booking.setClassID(newClassID);
                lines.set(i, booking.toFileLine());
            }
        }
        FileHandler.writeLines("bookings.txt", lines);

        loadClasses();
        loadBookings();
        loadPayBookings();
        JOptionPane.showMessageDialog(this, "Booking " + bookingID + " moved to " + newClassID + ".");
    }//GEN-LAST:event_btnRescheduleActionPerformed

    private void btnClearBookingActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearBookingActionPerformed
        tblClasses.clearSelection();
        tblBookings.clearSelection();
    }//GEN-LAST:event_btnClearBookingActionPerformed

    private void btnResetSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnResetSearchActionPerformed
        txtSearch.setText("");
        cboxDiscipline.setSelectedIndex(0);
        loadClasses();
    }//GEN-LAST:event_btnResetSearchActionPerformed

    private void cboxDisciplineActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cboxDisciplineActionPerformed
        loadClasses();
    }//GEN-LAST:event_cboxDisciplineActionPerformed

    private void btnLogoutActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLogoutActionPerformed
        int answer = JOptionPane.showConfirmDialog(this, "Are you sure you want to log out?", "Logout", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            new LoginFrame().setVisible(true);
            dispose();
        }
    }//GEN-LAST:event_btnLogoutActionPerformed

    private void cboxPayBookingActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cboxPayBookingActionPerformed
        if (cboxPayBooking.getSelectedIndex() <= 0) {
            txtAmount.setText("");
            return;
        }
        String bookingID = cboxPayBooking.getSelectedItem().toString().split(" - ")[0];
        String[] fields = findClass(findBooking(bookingID).getClassID());
        txtAmount.setText(fields[9]);
    }//GEN-LAST:event_cboxPayBookingActionPerformed

    private void btnPayActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPayActionPerformed
        if (cboxPayBooking.getSelectedIndex() <= 0) {
            JOptionPane.showMessageDialog(this, "Please select a booking to pay for.");
            return;
        }

        String bookingID = cboxPayBooking.getSelectedItem().toString().split(" - ")[0];
        double amount = Double.parseDouble(txtAmount.getText());
        String method = cboxMethod.getSelectedItem().toString();

        int answer = JOptionPane.showConfirmDialog(this, "Pay RM " + txtAmount.getText() + " by " + method + " for booking " + bookingID + "?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }

        Payment payment = new Payment(IDGenerator.nextID("payments.txt", "PAY"), bookingID, student.getUserID(), amount, LocalDate.now().toString(), method);
        FileHandler.appendLine("payments.txt", payment.toFileLine());

        ArrayList<String> lines = FileHandler.readLines("bookings.txt");
        for (int i = 0; i < lines.size(); i++) {
            Booking booking = Booking.fromFileLine(lines.get(i));
            if (booking.getBookingID().equals(bookingID)) {
                booking.setStatus("PAID");
                lines.set(i, booking.toFileLine());
            }
        }
        FileHandler.writeLines("bookings.txt", lines);

        loadBookings();
        loadPayBookings();
        loadPayments();
        cboxMethod.setSelectedIndex(0);
        JOptionPane.showMessageDialog(this, "Payment " + payment.getPaymentID() + " successful.");
    }//GEN-LAST:event_btnPayActionPerformed

    private void btnClearPaymentActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearPaymentActionPerformed
        cboxPayBooking.setSelectedIndex(0);
        cboxMethod.setSelectedIndex(0);
    }//GEN-LAST:event_btnClearPaymentActionPerformed

    private void btnPaymentSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPaymentSearchActionPerformed
        loadPayments();
    }//GEN-LAST:event_btnPaymentSearchActionPerformed

    private void btnResetPaymentActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnResetPaymentActionPerformed
        txtPaymentSearch.setText("");
        cboxMethodFilter.setSelectedIndex(0);
        loadPayments();
    }//GEN-LAST:event_btnResetPaymentActionPerformed

    private void cboxMethodFilterActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cboxMethodFilterActionPerformed
        loadPayments();
    }//GEN-LAST:event_cboxMethodFilterActionPerformed

    private void btnResetRatingActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnResetRatingActionPerformed
        txtRatingSearch.setText("");
        cboxScoreFilter.setSelectedIndex(0);
        loadRatings();
    }//GEN-LAST:event_btnResetRatingActionPerformed

    private void btnSubmitRatingActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSubmitRatingActionPerformed
        if (cboxRateClass.getSelectedIndex() <= 0) {
            JOptionPane.showMessageDialog(this, "Please select a class to rate.");
            return;
        }

        String comment = txtComment.getText().trim();
        if (comment.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a comment.");
            return;
        }
        if (comment.contains("|")) {
            JOptionPane.showMessageDialog(this, "Comment cannot contain the | character.");
            return;
        }

        String bookingID = cboxRateClass.getSelectedItem().toString().split(" - ")[0];
        String instructorID = findClass(findBooking(bookingID).getClassID())[1];
        int score = Integer.parseInt(cboxScore.getSelectedItem().toString());

        int answer = JOptionPane.showConfirmDialog(this, "Give " + getUserName(instructorID) + " a score of " + score + "/5?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }

        Rating rating = new Rating(IDGenerator.nextID("ratings.txt", "RAT"), bookingID, student.getUserID(), instructorID, score, comment, LocalDate.now().toString());
        FileHandler.appendLine("ratings.txt", rating.toFileLine());

        loadRateClasses();
        loadRatings();
        cboxScore.setSelectedIndex(0);
        txtComment.setText("");
        JOptionPane.showMessageDialog(this, "Rating " + rating.getRatingID() + " submitted.");
    }//GEN-LAST:event_btnSubmitRatingActionPerformed

    private void btnClearRatingActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearRatingActionPerformed
        cboxRateClass.setSelectedIndex(0);
        cboxScore.setSelectedIndex(0);
        txtComment.setText("");
    }//GEN-LAST:event_btnClearRatingActionPerformed

    private void btnRatingSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRatingSearchActionPerformed
        loadRatings();
    }//GEN-LAST:event_btnRatingSearchActionPerformed

    private void cboxScoreFilterActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cboxScoreFilterActionPerformed
        loadRatings();
    }//GEN-LAST:event_cboxScoreFilterActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnBook;
    private javax.swing.JButton btnCancelBooking;
    private javax.swing.JButton btnClearBooking;
    private javax.swing.JButton btnClearPayment;
    private javax.swing.JButton btnClearRating;
    private javax.swing.JButton btnLogout;
    private javax.swing.JButton btnPay;
    private javax.swing.JButton btnPaymentSearch;
    private javax.swing.JButton btnRatingSearch;
    private javax.swing.JButton btnReschedule;
    private javax.swing.JButton btnResetPayment;
    private javax.swing.JButton btnResetRating;
    private javax.swing.JButton btnResetSearch;
    private javax.swing.JButton btnSearch;
    private javax.swing.JButton btnSubmitRating;
    private javax.swing.JComboBox<String> cboxDiscipline;
    private javax.swing.JComboBox<String> cboxMethod;
    private javax.swing.JComboBox<String> cboxMethodFilter;
    private javax.swing.JComboBox<String> cboxPayBooking;
    private javax.swing.JComboBox<String> cboxRateClass;
    private javax.swing.JComboBox<String> cboxScore;
    private javax.swing.JComboBox<String> cboxScoreFilter;
    private javax.swing.JLabel lblAmount;
    private javax.swing.JLabel lblAvailable;
    private javax.swing.JLabel lblComment;
    private javax.swing.JLabel lblDiscipline;
    private javax.swing.JLabel lblMakePayment;
    private javax.swing.JLabel lblMethod;
    private javax.swing.JLabel lblMethodFilter;
    private javax.swing.JLabel lblMyBookings;
    private javax.swing.JLabel lblMyRatings;
    private javax.swing.JLabel lblPayBooking;
    private javax.swing.JLabel lblPaymentHistory;
    private javax.swing.JLabel lblPaymentSearch;
    private javax.swing.JLabel lblRateClass;
    private javax.swing.JLabel lblRateInstructor;
    private javax.swing.JLabel lblRatingSearch;
    private javax.swing.JLabel lblScore;
    private javax.swing.JLabel lblScoreFilter;
    private javax.swing.JLabel lblSearch;
    private javax.swing.JLabel lblWelcome;
    private javax.swing.JPanel pnlBookClasses;
    private javax.swing.JPanel pnlPayment;
    private javax.swing.JPanel pnlRating;
    private javax.swing.JScrollPane scrBookings;
    private javax.swing.JScrollPane scrClasses;
    private javax.swing.JScrollPane scrPayments;
    private javax.swing.JScrollPane scrRatings;
    private javax.swing.JTabbedPane tabMenu;
    private javax.swing.JTable tblBookings;
    private javax.swing.JTable tblClasses;
    private javax.swing.JTable tblPayments;
    private javax.swing.JTable tblRatings;
    private javax.swing.JTextField txtAmount;
    private javax.swing.JTextField txtComment;
    private javax.swing.JTextField txtPaymentSearch;
    private javax.swing.JTextField txtRatingSearch;
    private javax.swing.JTextField txtSearch;
    // End of variables declaration//GEN-END:variables
}
