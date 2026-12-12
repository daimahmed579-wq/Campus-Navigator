package app;

import core.Campus;
import core.RouteResult;
import java.util.Scanner;

/** The console menu. It only talks to Campus; all the logic lives in the core package. */
public class Main {

    public static void main(String[] args) {
        Campus campus = new Campus();
        Scanner in = new Scanner(System.in);
        System.out.println(campus.load(Campus.DEFAULT_FILE));

        boolean running = true;
        while (running) {
            printMenu(campus);
            String choice = in.nextLine().trim();
            System.out.println();
            switch (choice) {
                case "1": {
                    String from = ask(in, "From (place name): ");
                    String to = ask(in, "To (place name): ");
                    System.out.println(campus.describe(campus.route(from, to)));
                    break;
                }
                case "2": {
                    String start = ask(in, "Start from (place name): ");
                    int[] order = campus.explore(start);
                    if (order == null) {
                        System.out.println("Unknown place: " + start);
                    } else {
                        System.out.println("Reachable places in DFS order:");
                        for (int i = 0; i < order.length; i++) {
                            System.out.println("  " + (i + 1) + ". " + campus.nameOf(order[i]));
                        }
                    }
                    break;
                }
                case "3": {
                    String name = ask(in, "Place name to find: ");
                    int id = campus.lookup(name);
                    System.out.println(id >= 0 ? "Found: " + campus.nameOf(id) + " (id " + id + ")" : "Not found.");
                    break;
                }
                case "4":
                    System.out.println(campus.compareLookups(ask(in, "Place name to find: ")));
                    break;
                case "5": {
                    String[] names = campus.sortedNames();
                    for (int i = 0; i < names.length; i++) System.out.println("  " + (i + 1) + ". " + names[i]);
                    break;
                }
                case "6":
                    show(campus.addLocation(ask(in, "Name of the new place: ")), "Place added.");
                    break;
                case "7": {
                    String from = ask(in, "From (place name): ");
                    String to = ask(in, "To (place name): ");
                    double d;
                    try {
                        d = Double.parseDouble(ask(in, "Distance in metres: "));
                    } catch (NumberFormatException e) {
                        System.out.println("That is not a number.");
                        break;
                    }
                    show(campus.addPath(from, to, d), "Path added.");
                    break;
                }
                case "8": {
                    String from = ask(in, "From (place name): ");
                    String to = ask(in, "To (place name): ");
                    show(campus.removePath(from, to), "Path deleted.");
                    break;
                }
                case "9":
                    show(campus.removeLocation(ask(in, "Place to delete: ")), "Place deleted.");
                    break;
                case "10":
                    System.out.println(campus.undo());
                    break;
                case "11":
                    System.out.println(campus.report());
                    break;
                case "12":
                    System.out.println("Running the speed test (a few seconds)...\n");
                    System.out.println(Benchmark.run());
                    break;
                case "13":
                    System.out.println(campus.save(Campus.DEFAULT_FILE));
                    break;
                case "0":
                    System.out.println(campus.save(Campus.DEFAULT_FILE));   // save on exit, as in the proposal
                    running = false;
                    break;
                default:
                    System.out.println("Please type a number from the menu.");
            }
            System.out.println();
        }
    }

    private static void printMenu(Campus campus) {
        System.out.println("===== Campus Navigator (" + campus.placeCount() + " places, " + campus.pathCount() + " paths) =====");
        System.out.println(" 1  Find a route (BFS, fewest hops)");
        System.out.println(" 2  Explore reachable places (DFS)");
        System.out.println(" 3  Find a place by name (hash table)");
        System.out.println(" 4  Compare linear / binary / hash search");
        System.out.println(" 5  Show all places A to Z (insertion sort)");
        System.out.println(" 6  Add a place");
        System.out.println(" 7  Add a path");
        System.out.println(" 8  Delete a path");
        System.out.println(" 9  Delete a place");
        System.out.println("10  Undo the last change");
        System.out.println("11  Algorithm report (last operation)");
        System.out.println("12  Speed test (1,000 / 10,000 / 50,000 names)");
        System.out.println("13  Save to file");
        System.out.println(" 0  Save and exit");
        System.out.print("Choose: ");
    }

    private static String ask(Scanner in, String prompt) {
        System.out.print(prompt);
        return in.nextLine();
    }

    private static void show(String error, String okMessage) {
        System.out.println(error == null ? okMessage : error);
    }
}
