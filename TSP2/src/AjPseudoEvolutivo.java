import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;
import java.util.concurrent.Semaphore;

class Solution {
    int[] path;
    int distance;

    public Solution(int numCities) {
        path = new int[numCities];
        for (int i = 0; i < numCities; i++) {
            path[i] = i;
        }
        distance = Integer.MAX_VALUE;
    }
}

public class AjPseudoEvolutivo {
    private static final int MAX_CITIES = 20;
    private static final int MAX_ITERATIONS = 1000000;

    private static Semaphore writeInMemDone = new Semaphore(1);
    private static Semaphore updateDone = new Semaphore(0);

    private static Solution currentSolution;
    private static Solution bestSolution;

    public static void main(String[] args) {
        if (args.length != 3) {
            System.err.println("Usage: java AjPseudoEvolutivo <input_file> <num_threads> <max_execution_time>");
            System.exit(1);
        }

        int numThreads = Integer.parseInt(args[1]);
        int maxExecutionTime = Integer.parseInt(args[2]);

        bestSolution = new Solution(MAX_CITIES);

        // Read input from file
        try {
            Scanner scanner = new Scanner(new File(args[0]));
            int numCities = scanner.nextInt();
            int[][] distanceMatrix = new int[MAX_CITIES][MAX_CITIES];

            for (int i = 0; i < numCities; i++) {
                for (int j = 0; j < numCities; j++) {
                    distanceMatrix[i][j] = scanner.nextInt();
                }
            }

            scanner.close();

            // Initialize current solution
            currentSolution = new Solution(numCities);

            // Create and start threads
            Thread[] threads = new Thread[numThreads];
            for (int i = 0; i < numThreads; i++) {
                threads[i] = new Thread(() -> ajPseudoEvolutivo(distanceMatrix, numCities));
                threads[i].start();
            }

            // Wait for threads to finish
            try {
                Thread.sleep(maxExecutionTime * 1000);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }

            for (Thread thread : threads) {
                thread.interrupt();
            }

            // Print the best solution
            System.out.print("Best solution found: { ");
            for (int i = 0; i < numCities; i++) {
                System.out.print(bestSolution.path[i] + 1 + " "); // Adding 1 to convert from 0-based to 1-based index
            }
            System.out.println("} with distance " + bestSolution.distance);

        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }
    }

    private static void ajPseudoEvolutivo(int[][] distanceMatrix, int numCities) {
        for (int i = 0; i < MAX_ITERATIONS; i++) {
            // Apply mutation
            exchangeMutation(currentSolution.path);

            // Calculate distance of the mutated path
            int newDistance = calculateDistance(distanceMatrix, currentSolution.path);

            // Update the current solution if the new path is better
            if (newDistance < currentSolution.distance) {
                currentSolution.distance = newDistance;
            } else {
                // Revert the mutation if the new path is not better
                exchangeMutation(currentSolution.path);
            }

            // Update the best solution if the current solution is better
            try {
                writeInMemDone.acquire();
                if (currentSolution.distance < bestSolution.distance) {
                    bestSolution = new Solution(numCities);
                    System.arraycopy(currentSolution.path, 0, bestSolution.path, 0, numCities);
                    bestSolution.distance = currentSolution.distance;
                }
                writeInMemDone.release();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            // Notify parent
            updateDone.release();
        }
    }

    private static int calculateDistance(int[][] distanceMatrix, int[] path) {
        int distance = 0;
        for (int i = 0; i < path.length - 1; i++) {
            distance += distanceMatrix[path[i]][path[i + 1]];
        }
        distance += distanceMatrix[path[path.length - 1]][path[0]]; // Return to the starting city
        return distance;
    }

    private static void exchangeMutation(int[] path) {
        int i = (int) (Math.random() * path.length);
        int j = (int) (Math.random() * path.length);
        if (i != j) {
            int temp = path[i];
            path[i] = path[j];
            path[j] = temp;
        }
    }
}
