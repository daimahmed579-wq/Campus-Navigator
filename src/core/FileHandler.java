package core;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;

/**
 * Loads and saves the campus as a plain text file. Format, one item per line:
 *   L,name,x,y            a place (x,y is only its position on the GUI map)
 *   P,from,to,distance    a two-way path, distance in metres
 * Empty lines and lines starting with # are ignored. Bad lines are skipped and reported.
 */
public class FileHandler {

    public static String load(String filename, Graph g, HashTable h) {
        int places = 0, paths = 0, bad = 0;
        StringBuilder warnings = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
            String line;
            int lineNo = 0;
            while ((line = br.readLine()) != null) {
                lineNo++;
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] parts = line.split(",");
                try {
                    if (parts.length == 4 && parts[0].trim().equals("L")) {
                        String name = parts[1].trim();
                        int x = Integer.parseInt(parts[2].trim());
                        int y = Integer.parseInt(parts[3].trim());
                        if (name.isEmpty() || h.get(name) >= 0) throw new IllegalArgumentException("bad or repeated name");
                        int id = g.addLocation(name, x, y);
                        h.put(name, id);
                        places++;
                    } else if (parts.length == 4 && parts[0].trim().equals("P")) {
                        int a = h.get(parts[1].trim());
                        int b = h.get(parts[2].trim());
                        double d = Double.parseDouble(parts[3].trim());
                        if (a < 0 || b < 0 || a == b || !(d > 0)) throw new IllegalArgumentException("bad path");
                        g.addPath(a, b, d);
                        paths++;
                    } else {
                        throw new IllegalArgumentException("unknown line");
                    }
                } catch (RuntimeException e) {          // NumberFormatException is a RuntimeException too
                    bad++;
                    warnings.append("  line ").append(lineNo).append(" skipped: ").append(line).append("\n");
                }
            }
        } catch (IOException e) {
            return "ERROR: could not read '" + filename + "' (" + e.getMessage()
                 + "). Put the file in the project folder, next to the 'src' folder.";
        }
        String msg = "Loaded " + places + " places and " + paths + " paths from " + filename + ".";
        if (bad > 0) msg += "\n" + bad + " line(s) skipped:\n" + warnings;
        return msg;
    }

    public static String save(String filename, Graph g) {
        try (PrintWriter w = new PrintWriter(new FileWriter(filename))) {
            w.println("# Campus data. L,name,x,y = a place. P,from,to,distance = a two-way path (metres).");
            for (int i = 0; i < g.size(); i++) {
                if (!g.isActive(i)) continue;
                Location l = g.get(i);
                w.println("L," + l.getName() + "," + l.getX() + "," + l.getY());
            }
            double[][] e = g.edges();
            for (int k = 0; k < e.length; k++) {
                String from = g.get((int) e[k][0]).getName();
                String to = g.get((int) e[k][1]).getName();
                w.println("P," + from + "," + to + "," + format(e[k][2]));
            }
            return "Saved " + g.activeCount() + " places and " + e.length + " paths to " + filename + ".";
        } catch (IOException ex) {
            return "ERROR: could not save '" + filename + "' (" + ex.getMessage() + ").";
        }
    }

    private static String format(double d) {
        if (d == Math.rint(d)) return String.valueOf((long) d);   // 90.0 -> 90
        return String.valueOf(d);
    }
}
