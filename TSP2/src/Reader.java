import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;

public class Reader {
    private int numCities;
    private int[][] distanceMatrix;

    public Reader(String path) throws FileNotFoundException {
        Scanner scanner = new Scanner(new File(path));
        numCities = scanner.nextInt();
        distanceMatrix = new int[numCities][numCities];

        for (int i = 0; i < numCities; i++) {
            for (int j = 0; j < numCities; j++) {
                distanceMatrix[i][j] = scanner.nextInt();
            }
        }

        scanner.close();
    }

    public int getNumCities(){
        return numCities;
    }

    public int[][] getDistanceMatrix(){
        return distanceMatrix;
    }

}
