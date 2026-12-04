/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sdams.util;

/**
 *
 * @author yeeern
 */

public class IDGenerator {

    public static String nextID(String fileName, String prefix) {
        int max = 0;
        for (String line : FileHandler.readLines(fileName)) {
            String id = line.split("\\|")[0];
            int number = Integer.parseInt(id.substring(prefix.length()));
            if (number > max) {
                max = number;
            }
        }
        return String.format("%s%03d", prefix, max + 1);
    }
}