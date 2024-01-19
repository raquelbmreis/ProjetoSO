import java.io.FileNotFoundException;
import java.util.concurrent.Semaphore;

public class AjPseudoEvolutivo {
    private static Semaphore writeInMemDone = new Semaphore(1);
    private static Semaphore updateDone = new Semaphore(0);
    private static Solution bestSolution;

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


    private static void ajEvolutivo(int[][] distanceMatrix, int numCities) {
        Solution currentSolution = new Solution(numCities);
        while (true){
            // Apply mutation
            exchangeMutation(currentSolution.path);

            // Calculate distance of the mutated path
            int newDistance = calculateDistance(distanceMatrix, currentSolution.path);

            // Update the current solution if the new path is better
            if (newDistance < currentSolution.distance) {
                currentSolution.distance = newDistance;
            }

            // Update the best solution if the current solution is better
            try {
                writeInMemDone.acquire();
                if (currentSolution.distance < bestSolution.distance) {
                    //bestSolution = new Solution(numCities);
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


    public static void main(String[] args) {
        if (args.length != 3) {
            System.err.println("Usage: java AjPseudoEvolutivo <input_file> <num_threads> <max_execution_time>");
            System.exit(1);
        }

        int numThreads = Integer.parseInt(args[1]);
        int maxExecutionTime = Integer.parseInt(args[2]);

        // Read input from file
        try {
            Reader reader = new Reader(args[0]);
            int numCities = reader.getNumCities();
            int[][] distanceMatrix = reader.getDistanceMatrix();

            bestSolution = new Solution(numCities);

            // Create and start threads
            Thread[] threads = new Thread[numThreads];
            for (int i = 0; i < numThreads; i++) {
                threads[i] = new Thread(() -> ajEvolutivo(distanceMatrix, numCities));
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

    public static Solution[] bestPath(int [][] distanceMatrix, Solution[] solutions, int numCities){

        Solution[] bestPaths = new Solution[2];
        bestPaths[0] = new Solution(numCities);
        bestPaths[1] = new Solution(numCities);

        bestPaths[0].distance = Integer.MAX_VALUE;
        bestPaths[1].distance = Integer.MAX_VALUE;

        for(int i = 0; i < solutions.length; i++){

            if (calculateDistance(distanceMatrix, solutions[i].path) < bestPaths[0].distance){
                bestPaths[1] = bestPaths[0];
                bestPaths[0] = solutions[i];
            } else if (calculateDistance(distanceMatrix, solutions[i].path) < bestPaths[1].distance) {
                bestPaths[1] = solutions[i];
            }
        }
        return bestPaths;

    }
    public static int[] badPath(int [][] distanceMatrix, Solution[] solutions, int numCities){

        Solution[] badPaths = new Solution[2];
        badPaths[0] = new Solution(numCities);
        badPaths[1] = new Solution(numCities);
        int[] index = new int[2];

        badPaths[0].distance = Integer.MIN_VALUE;
        badPaths[1].distance = Integer.MIN_VALUE;

        for(int i = 0; i < solutions.length; i++){

            if (calculateDistance(distanceMatrix, solutions[i].path) > badPaths[0].distance){
                badPaths[1] = badPaths[0];
                index[1] = index[0];
                badPaths[0] = solutions[i];
                index[0] = i;
            } else if (calculateDistance(distanceMatrix, solutions[i].path) > badPaths[1].distance) {
                badPaths[1] = solutions[i];
                index[1] = i;
            }
        }
        return index;

    }
    private static Solution[] createPopulation(int[][] distanceMatrix,int numCities){
        Solution[] population = new Solution[maxPopulation];
        for(int i = 0; i<population.length;i++){
            population[i] = new Solution(numCities);
            exchangeMutation(population[i].path);
            population[i].distance = calculateDistance(distanceMatrix,population[i].path);
        }

        return population;
    }

    private static int extractThreadNumber(String threadName) {
        // Extract numeric part from the thread name
        StringBuilder numericPart = new StringBuilder();
        for (char c : threadName.toCharArray()) {
            if (Character.isDigit(c)) {
                numericPart.append(c);
            }
        }

        // Convert the numeric part to an integer
        try {
            return Integer.parseInt(numericPart.toString());
        } catch (NumberFormatException e) {
            // Handle the case where the numeric part is not a valid integer
            e.printStackTrace();
            return -1; // or throw an exception, depending on your requirements
        }
    }
}
