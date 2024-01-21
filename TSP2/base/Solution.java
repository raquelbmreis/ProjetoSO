public class Solution {
    int[] path;
    int distance;

    public Solution(int numCities) {
        path = new int[numCities];
        for (int i = 0; i < numCities; i++) {
            path[i] = i;
        }
        distance = Integer.MAX_VALUE;
    }

    public int getDistance(){
        return distance;
    }
}
