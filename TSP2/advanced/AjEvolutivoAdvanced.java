import java.io.FileNotFoundException;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.time.Duration;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadLocalRandom;

public class AjEvolutivoAdvanced {
    private static final Semaphore writeInMemDone = new Semaphore(1);
    private static final Semaphore writeInNewPopulation = new Semaphore(1);
    private static final Semaphore waitForAllThreads = new Semaphore(0);
    private static List<Solution> newPopulation;
    private static Solution[] bestSolution;
    private static LocalTime[] findTime;
    private static int[] iterations;
    private static double mutationProbability;
    private static int maxPopulation;
    private static boolean newPopulationEvent = false;
    private static int waitThreadNumber = 0;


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
    private static void ajEvolutivo(int[][] distanceMatrix, int numCities){
        int threadIndex = extractThreadNumber(Thread.currentThread().getName());
        int bestDistance = Integer.MAX_VALUE;
        Solution[] currentSolution = createPopulation(distanceMatrix,numCities);
        while (true){
            Solution[] twoBestPath = bestPath(distanceMatrix,currentSolution,numCities);
            int offSpring1[] = new int[numCities];
            int offSpring2[] = new int[numCities];
            Random rand = new Random();
            //System.out.println("Solution 1:"+ Arrays.toString(twoBestPath[0].path) +"\nDistance:"+twoBestPath[0].distance  +"\nSolution 2:"+ Arrays.toString(twoBestPath[1].path) +"\nDistance:"+twoBestPath[1].distance+"\n\n\n");
            //Thread.sleep(1);
            TestPMXCrossover.pmxCrossover(twoBestPath[0].path,twoBestPath[1].path,offSpring1, offSpring2, numCities,rand);
            twoBestPath[0].path = offSpring1;
            twoBestPath[1].path = offSpring2;


            for (Solution best: twoBestPath) {
                if(ThreadLocalRandom.current().nextDouble() < mutationProbability){
                    exchangeMutation(best.path);
                }
                best.distance = calculateDistance(distanceMatrix,best.path);
            }

            int count = 0;
            for (int index : badPath(distanceMatrix,currentSolution,numCities)) {
                if(currentSolution[index].distance > twoBestPath[count].distance) {
                    currentSolution[index].path = twoBestPath[count].path;
                    currentSolution[index].distance = twoBestPath[count].distance;
                    if(bestDistance > twoBestPath[count].distance){
                        bestDistance = twoBestPath[count].distance;
                        try {
                            writeInMemDone.acquire();
                                iterations[threadIndex] = iterations[threadIndex]+1;
                            findTime[threadIndex] = LocalTime.now();
                            writeInMemDone.release();
                        }catch (InterruptedException e){
                            writeInMemDone.release();
                            //System.out.println("Error1");
                        }
                    }
                }
                count++;
            }

            if(newPopulationEvent){
                try {
                    writeInNewPopulation.acquire();
                    newPopulation.addAll(new ArrayList<Solution>(List.of(currentSolution)));
                    waitThreadNumber++;
                    writeInNewPopulation.release();
                    waitForAllThreads.acquire();
                }catch (InterruptedException e){
                    writeInNewPopulation.release();
                    waitForAllThreads.release();
                    //System.out.println("Error");
                }
                currentSolution = updateCurrentSolution(numCities);
            }

            if(Thread.currentThread().isInterrupted()){
                bestSolution[threadIndex] = bestPath(distanceMatrix, currentSolution, numCities)[0];
                break;
            }
        }
    }
    public static void main(String[] args) {
        if (args.length != 6) {
            System.err.println("Usage: java AjEvolutivo <input_file> <num_threads> <max_execution_time> <max_population> <mutation_probability> <total_time_percentage>");
            System.exit(1);
        }

        LocalTime startTime = LocalTime.now();

        int numThreads = Integer.parseInt(args[1]);
        int maxExecutionTime = Integer.parseInt(args[2]);
        maxPopulation = Integer.parseInt(args[3]);
        mutationProbability = Double.parseDouble(args[4]);

        // Read input from file
        try {
            Reader reader = new Reader(args[0]);
            int numCities = reader.getNumCities();
            int[][] distanceMatrix = reader.getDistanceMatrix();

            //bestSolution = new Solution(numCities);
            bestSolution = new Solution[numThreads];
            findTime = new LocalTime[numThreads];
            iterations = new int[numThreads];

            // Create and start threads
            Thread[] threads = new Thread[numThreads];
            for (int i = 0; i < numThreads; i++) {
                threads[i] = new Thread(() -> ajEvolutivo(distanceMatrix, numCities));
                threads[i].start();
            }

            waitMaxExecutionTime(maxExecutionTime,Double.parseDouble(args[5]),threads);

            try {
                for (Thread thread : threads) {
                    thread.interrupt();
                    thread.join();
                }
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            LocalTime endTime = LocalTime.now();
            Duration endTimeDuration = Duration.between(startTime,endTime);
            for (Solution best : bestPath(distanceMatrix, bestSolution, numCities)) {
                int bestSolutionIndex = bestPathIndex(best);
                Duration findTimeDuration = Duration.between(startTime,findTime[bestSolutionIndex]);
                // Print the best solution
                System.out.print("Best solution found: { ");
                for (int i = 0; i < numCities; i++) {
                    System.out.print(best.path[i] + 1 + " "); // Adding 1 to convert from 0-based to 1-based index
                }
                System.out.println("} with distance " + best.distance);
                System.out.println("Iterations nº: " + iterations[bestSolutionIndex]);
                System.out.println("Time to Find: " + findTimeDuration.getSeconds() + "," + findTimeDuration.getNano() / 1000000 +" Seconds");
                System.out.println("Execution Total Time: " + endTimeDuration.getSeconds() + "," + endTimeDuration.getNano() / 1000000 + " Seconds");
                break;
            }
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        }
    }
    public static Solution[] bestPath(int [][] distanceMatrix, Solution[] solutions, int numCities){

        Solution[] bestPaths = new Solution[2];
        bestPaths[0] = new Solution(numCities);
        bestPaths[1] = new Solution(numCities);

        for (Solution solution : solutions) {
            if (solution.distance < bestPaths[0].distance) {
                bestPaths[1] = bestPaths[0];
                bestPaths[0] = solution;
            } else if (solution.distance < bestPaths[1].distance && !Arrays.equals(solution.path, bestPaths[0].path)) {
                bestPaths[1] = solution;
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

        int count = 0;
        for (Solution solution: solutions) {
            if (solution.distance > badPaths[0].distance){
                badPaths[1] = badPaths[0];
                index[1] = index[0];
                badPaths[0] = solution;
                index[0] = count;
            } else if (solution.distance > badPaths[1].distance) {
                badPaths[1] = solution;
                index[1] = count;
            }
            count++;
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
    private static int bestPathIndex(Solution solution){
        int index = 0;
        for (Solution best:bestSolution) {
            if(best.distance == solution.distance){
                return index;
            }
            index++;
        }
        return -1;
    }
    private static void waitMaxExecutionTime(int maxExecutionTime, double percentage,Thread[] threads){
        long totalTimeMilliseconds = maxExecutionTime * 1000;
        int execNum = (int) (100 / percentage);
        long waitTime = (long) (totalTimeMilliseconds * (1 * percentage / 100.0));

        for (int i = 1; i <= execNum; i++) {
            try {
                Thread.sleep(waitTime);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }

            if (i <= execNum - 1) {
                //System.out.println("Ação iniciada!");
                newPopulation = new ArrayList<Solution>();
                newPopulationEvent = true;

                while (true){
                    ThreadMXBean threadMXBean = ManagementFactory.getThreadMXBean();

                    long[] threadIds = threadMXBean.getAllThreadIds();
                    int waitingThreadCount = 0;

                    for (long threadId : threadIds) {
                        ThreadInfo threadInfo = threadMXBean.getThreadInfo(threadId);
                        if (threadInfo != null && threadInfo.getThreadState() == Thread.State.WAITING && !Objects.equals(threadInfo.getThreadName(), "main")) {
                            waitingThreadCount++;
                        }
                    }

                    if(waitingThreadCount > 4 && waitThreadNumber > 3){
                        newPopulation.sort(Comparator.comparingInt(o -> o.distance));
                        newPopulationEvent = false;
                        for (Thread thread: threads) {
                            waitForAllThreads.release();
                        }
                        waitThreadNumber = 0;
                        break;
                    }
                }

            }
        }
    }
    private static Solution[] updateCurrentSolution(int numCities){
        Solution[] newCurrentSolution = new Solution[maxPopulation];
        for(int i = 0; i<newCurrentSolution.length;i++){
            newCurrentSolution[i] = new Solution(numCities);
            newCurrentSolution[i].path = newPopulation.get(i).path;
            newCurrentSolution[i].distance = newPopulation.get(i).distance;
        }
        return newCurrentSolution;
    }
}
