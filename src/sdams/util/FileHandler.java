package sdams.util;

import java.io.*;
import java.util.*;

public class FileHandler {

    private static final String FOLDER = "data/";

    public static ArrayList<String> readLines(String fileName) {
        ArrayList<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(FOLDER + fileName))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    lines.add(line);
                }
            }
        } catch (IOException e) {
            System.out.println("Could not read " + fileName);
        }
        return lines;
    }

    public static void writeLines(String fileName, ArrayList<String> lines) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(FOLDER + fileName))) {
            for (String line : lines) {
                writer.println(line);
            }
        } catch (IOException e) {
            System.out.println("Could not write " + fileName);
        }
    }

    public static void appendLine(String fileName, String line) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(FOLDER + fileName, true))) {
            writer.println(line);
        } catch (IOException e) {
            System.out.println("Could not write " + fileName);
        }
    }
}
